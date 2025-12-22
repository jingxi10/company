package com.example.ordersystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ordersystem.entity.Company;
import com.example.ordersystem.entity.SchedulingCompany;
import com.example.ordersystem.mapper.CompanyMapper;
import com.example.ordersystem.mapper.SchedulingCompanyMapper;
import com.example.ordersystem.service.AutoMatchService;
import com.example.ordersystem.vo.AutoMatchRequest;
import com.example.ordersystem.vo.AutoMatchVO;
import com.example.ordersystem.vo.CompanyVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.LinkedList;
import java.util.Queue;
import java.util.stream.Collectors;

/**
 * 自动排公司服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AutoMatchServiceImpl implements AutoMatchService {

    private final CompanyMapper companyMapper;
    private final SchedulingCompanyMapper schedulingCompanyMapper;

    // 常量定义
    private static final BigDecimal PROFIT_THRESHOLD = BigDecimal.valueOf(0.2);
    private static final int MAX_EQUAL_MATCH_COUNT = 1;  // 相等开票量只匹配1次（用于旧方法）
    private static final int MAX_SPLIT_ROUNDS = 3;
    private static final Random random = new Random();
    private static final String TRANSITION_COMPANY_1 = "过渡公司1";
    private static final String TRANSITION_COMPANY_2 = "过渡公司2";
    private static final String END_COMPANY = "结尾公司";
    private static final String START_COMPANY = "初始公司";
    
    // 匹配容差：等额匹配必须完全相等，不允许误差
    private static final BigDecimal MATCH_TOLERANCE = BigDecimal.ZERO; // 0%容差，必须完全相等
    
    @Override
    @Transactional
    public List<AutoMatchVO> autoMatchCompanies(AutoMatchRequest request) {
        log.info("====== 开始自动匹配（多链条模式：每条链条循环拆分直到利润阈值0.2或无公司） ======");

        // 1. 获取所有公司数据
        LambdaQueryWrapper<Company> wrapper = new LambdaQueryWrapper<>();
        List<Company> allCompanies = companyMapper.selectList(wrapper);

        if (allCompanies.isEmpty()) {
            log.warn("没有找到公司数据");
            return Collections.emptyList();
        }

        // 2. 获取特殊公司
        Long transitionCompany1Id = request.getTransitionCompany1();
        Long transitionCompany2Id = request.getTransitionCompany2();
        Long endCompanyId = request.getEndCompany();
        Company transitionCompany1 = transitionCompany1Id != null ? companyMapper.selectById(transitionCompany1Id) : null;

        // 3. 构建可用公司列表（排除特殊公司）
        Map<Long, Company> companyMap = new HashMap<>();
        List<Company> availableCompanies = new ArrayList<>();
        
        for (Company company : allCompanies) {
            companyMap.put(company.getId(), company);
            BigDecimal invoiceAmount = getInvoiceAmount(company);
            if (invoiceAmount != null && invoiceAmount.compareTo(BigDecimal.ZERO) > 0) {
                if (!isSpecialCompany(company.getId(), transitionCompany1Id, transitionCompany2Id, endCompanyId)) {
                    availableCompanies.add(company);
                }
            }
        }

        availableCompanies.sort((a, b) -> getInvoiceAmount(b).compareTo(getInvoiceAmount(a)));
        log.info("可用公司数量：{}", availableCompanies.size());

        // 4. 全局变量
        Set<Long> usedCompanies = new HashSet<>();
        List<AutoMatchVO> allMatchResults = new ArrayList<>();
        int chainIndex = 1;
        int mergeNodeCounter = 0;

        // 5. 多链条循环
        while (true) {
            // 找下一个未使用的最大票数公司
            Company startCompany = null;
            for (Company c : availableCompanies) {
                if (!usedCompanies.contains(c.getId())) {
                    startCompany = c;
                    break;
                }
            }
            
            if (startCompany == null) {
                log.info("所有公司已处理完毕");
                break;
            }
            
            log.info("====== 第 {} 条链条开始，起始：{}，票额：{} ======", 
                chainIndex, startCompany.getCompanyName(), getInvoiceAmount(startCompany));
            
            // 本链条的利润留存（每条链条从0开始）
            BigDecimal chainProfit = getProfitRetention(startCompany);
            boolean chainProfitReached = chainProfit.compareTo(PROFIT_THRESHOLD) >= 0;
            
            Queue<NodeInfo> toProcess = new LinkedList<>();
            toProcess.offer(new NodeInfo(startCompany, getUnitPrice(startCompany), 1, false, null, true, 0)); // isStartCompany=true
            
            // 本链条的连续等额匹配限制（1-3次随机）
            int maxConsecutiveEqualMatch = random.nextInt(3) + 1; // 1-3随机
            log.info("起始公司利润留存：{}，阈值：{}，本链条连续等额匹配上限：{}", chainProfit, PROFIT_THRESHOLD, maxConsecutiveEqualMatch);
            
            // 本链条内循环处理
            while (!toProcess.isEmpty()) {
                NodeInfo current = toProcess.poll();
                Company currentCompany = current.company;
                BigDecimal currentUnitPrice = current.unitPrice;
                int currentLevel = current.level;
                
                if (currentCompany != null && usedCompanies.contains(currentCompany.getId())) {
                    continue;
                }
                
                BigDecimal currentAmount = current.isMergeNode ? current.mergeAmount : getInvoiceAmount(currentCompany);
                if (currentAmount.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                
                String currentName = current.isMergeNode ? current.mergeName : currentCompany.getCompanyName();
                log.info("第{}层处理：{}，票额：{}，链条利润：{}", currentLevel, currentName, currentAmount, chainProfit);
                
                // 如果利润阈值已达到，流向过渡公司，结束本链条
                if (chainProfitReached && transitionCompany1 != null) {
                    AutoMatchVO toTransition = new AutoMatchVO();
                    if (current.isMergeNode) {
                        toTransition.setMainCompanyId(null);
                        toTransition.setMainCompanyName(current.mergeName);
                    } else {
                        toTransition.setMainCompanyId(currentCompany.getId());
                        toTransition.setMainCompanyName(currentCompany.getCompanyName());
                    }
                    toTransition.setMainCompanyInvoiceAmount(currentAmount);
                    toTransition.setPartnerCompanyId(transitionCompany1.getId());
                    toTransition.setPartnerCompanyName(transitionCompany1.getCompanyName());
                    toTransition.setPartnerCompanyInvoiceAmount(currentAmount);
                    toTransition.setMatchType("TO_TRANSITION");
                    toTransition.setMatchDescription(String.format("链条%d利润达阈值（%.2f），流向过渡公司", chainIndex, chainProfit));
                    toTransition.setChain(currentName + " -> " + transitionCompany1.getCompanyName() + "（过渡）");
                    allMatchResults.add(toTransition);
                    if (currentCompany != null) usedCompanies.add(currentCompany.getId());
                    log.info("利润阈值已达，{} -> 过渡公司", currentName);
                    continue;
                }
                
                // 查找可分配的下游公司
                // 规则：1.优先容差匹配（±5%）  2.连续等额匹配不能超过1-3次（随机），超过后必须拆分  3.拆分必须完全消化（±5%）
                List<Company> equalCompanies = new ArrayList<>();  // 容差范围内的公司（±5%）
                List<Company> smallerCompanies = new ArrayList<>(); // 小于且不在容差范围内的公司
                
                // 判断是否可以进行等额匹配（移除初始公司限制）
                boolean canEqualMatch = current.consecutiveEqualMatchCount < maxConsecutiveEqualMatch;
                
                for (Company company : availableCompanies) {
                    if (!usedCompanies.contains(company.getId())) {
                        if (currentCompany == null || !company.getId().equals(currentCompany.getId())) {
                            BigDecimal companyAmount = getInvoiceAmount(company);
                            if (companyAmount.compareTo(BigDecimal.ZERO) > 0) {
                                // 使用容差匹配：允许±5%范围内的公司都视为"等额"
                                boolean withinTolerance = isWithinTolerance(companyAmount, currentAmount);
                                if (canEqualMatch && withinTolerance) {
                                    log.info("【等额候选】上游：{}（{}），候选下游：{}（{}），在±5%容差范围内", 
                                        currentName, currentAmount, company.getCompanyName(), companyAmount);
                                    equalCompanies.add(company); // 容差范围内视为等额
                                } else if (companyAmount.compareTo(currentAmount) < 0 && !withinTolerance) {
                                    smallerCompanies.add(company); // 小于且不在容差范围内
                                }
                            }
                        }
                    }
                }
                
                // 按票数降序排序
                smallerCompanies.sort((a, b) -> getInvoiceAmount(b).compareTo(getInvoiceAmount(a)));
                
                BigDecimal remainingAmount = currentAmount;
                List<Company> assignedDownstreams = new ArrayList<>();
                int newConsecutiveEqualMatchCount = current.consecutiveEqualMatchCount; // 继承连续等额匹配次数
                
                if (current.consecutiveEqualMatchCount >= maxConsecutiveEqualMatch) {
                    log.info("连续等额匹配已达上限({})，{} 必须拆分", maxConsecutiveEqualMatch, currentName);
                }
                
                // 优先等额匹配（只匹配1个，形成单链条 A→B→C→D）
                if (!equalCompanies.isEmpty() && canEqualMatch) {
                    Company equalDownstream = equalCompanies.get(0);
                    BigDecimal downstreamAmount = getInvoiceAmount(equalDownstream);
                    
                    // 【关键校验】再次确认下游开票量在上游的±5%范围内，防止错误匹配
                    if (!isWithinTolerance(downstreamAmount, currentAmount)) {
                        log.error("【BUG检测】等额匹配校验失败！上游：{}（{}），下游：{}（{}），差异过大，跳过此匹配", 
                            currentName, currentAmount, equalDownstream.getCompanyName(), downstreamAmount);
                        equalCompanies.remove(0); // 移除不合格的公司
                        // 继续尝试下一个，如果还有的话
                        if (!equalCompanies.isEmpty()) {
                            equalDownstream = equalCompanies.get(0);
                            downstreamAmount = getInvoiceAmount(equalDownstream);
                        } else {
                            equalDownstream = null;
                        }
                    }
                    
                    // 只有通过校验才执行匹配
                    if (equalDownstream != null && isWithinTolerance(downstreamAmount, currentAmount)) {
                        BigDecimal downstreamProfitRetention = getProfitRetention(equalDownstream);
                        BigDecimal newChainProfit = chainProfit.add(downstreamProfitRetention);
                    
                    AutoMatchVO match = new AutoMatchVO();
                    if (current.isMergeNode) {
                        match.setMainCompanyId(null);
                        match.setMainCompanyName(current.mergeName);
                        match.setMainCompanyInvoiceAmount(current.mergeAmount);
                    } else {
                        match.setMainCompanyId(currentCompany.getId());
                        match.setMainCompanyName(currentCompany.getCompanyName());
                        match.setMainCompanyInvoiceAmount(getInvoiceAmount(currentCompany));
                    }
                    match.setPartnerCompanyId(equalDownstream.getId());
                    match.setPartnerCompanyName(equalDownstream.getCompanyName());
                    match.setPartnerCompanyInvoiceAmount(downstreamAmount);
                    match.setMatchType("EQUAL_MATCH"); // 等额匹配（含容差）
                    
                    // 计算差异百分比
                    BigDecimal diff = currentAmount.subtract(downstreamAmount);
                    BigDecimal diffPercent = BigDecimal.ZERO;
                    if (currentAmount.compareTo(BigDecimal.ZERO) > 0) {
                        diffPercent = diff.abs().divide(currentAmount, 4, BigDecimal.ROUND_HALF_UP).multiply(BigDecimal.valueOf(100));
                    }
                    
                    match.setMatchDescription(String.format("链条%d-容差匹配（上游：%s，下游：%s，差异：%.2f%%，链条利润：%.3f）", 
                        chainIndex, currentAmount, downstreamAmount, diffPercent, newChainProfit));
                    match.setChain(currentName + " -> " + equalDownstream.getCompanyName());
                    match.setUpstreamUnitPrice(currentUnitPrice);
                    match.setDownstreamProfitRetention(downstreamProfitRetention);
                    
                    // 计算下游单价和总金额（修复：等额匹配时也需要计算）
                    Integer downstreamItemCount = getItemCount(equalDownstream);
                    if (currentUnitPrice != null && downstreamItemCount != null && downstreamItemCount > 0) {
                        BigDecimal itemCountDecimal = new BigDecimal(downstreamItemCount);
                        // 下游总金额 = (件数 × 上游单价 × 利润留存) + (件数 × 上游单价)
                        BigDecimal part1 = itemCountDecimal.multiply(currentUnitPrice).multiply(downstreamProfitRetention);
                        BigDecimal part2 = itemCountDecimal.multiply(currentUnitPrice);
                        BigDecimal downstreamTotalAmount = part1.add(part2);
                        // 下游单价 = 下游总金额 ÷ 件数
                        BigDecimal downstreamUnitPrice = downstreamTotalAmount.divide(itemCountDecimal, 4, BigDecimal.ROUND_HALF_UP);
                        
                        match.setDownstreamItemCount(downstreamItemCount);
                        match.setDownstreamTotalAmount(downstreamTotalAmount);
                        match.setDownstreamUnitPrice(downstreamUnitPrice);
                        
                        log.info("等额匹配计算 - 上游单价：{}，下游件数：{}，下游利润留存：{}，下游总金额：{}，下游单价：{}", 
                            currentUnitPrice, downstreamItemCount, downstreamProfitRetention, downstreamTotalAmount, downstreamUnitPrice);
                    }
                    
                    allMatchResults.add(match);
                    usedCompanies.add(equalDownstream.getId());
                    assignedDownstreams.add(equalDownstream);
                    remainingAmount = BigDecimal.ZERO;
                    chainProfit = newChainProfit;
                    newConsecutiveEqualMatchCount = current.consecutiveEqualMatchCount + 1; // 等额匹配计数+1
                    
                    log.info("容差匹配：{} -> {}，上游票额：{}，下游票额：{}，差异：{}%，链条利润：{}，连续等额次数：{}/{}", 
                        currentName, equalDownstream.getCompanyName(), currentAmount, downstreamAmount, diffPercent, chainProfit, 
                        newConsecutiveEqualMatchCount, maxConsecutiveEqualMatch);
                    
                    if (chainProfit.compareTo(PROFIT_THRESHOLD) >= 0) {
                        chainProfitReached = true;
                        log.info("====== 链条{}利润达阈值 {} ======", chainIndex, PROFIT_THRESHOLD);
                    }
                    } // 结束 if (equalDownstream != null && isWithinTolerance)
                }
                
                // 如果没有等额匹配，尝试拆分匹配（必须完全消化）
                if (remainingAmount.compareTo(BigDecimal.ZERO) > 0) {
                    // 步骤1：预判能否通过多个小公司完全消化
                    BigDecimal totalSmallAmount = BigDecimal.ZERO;
                    List<Company> validDownstreams = new ArrayList<>();
                    
                    for (Company downstream : smallerCompanies) {
                        if (!usedCompanies.contains(downstream.getId())) {
                            BigDecimal downstreamAmount = getInvoiceAmount(downstream);
                            if (totalSmallAmount.add(downstreamAmount).compareTo(remainingAmount) <= 0) {
                                validDownstreams.add(downstream);
                                totalSmallAmount = totalSmallAmount.add(downstreamAmount);
                                
                                // 在容差范围内（±5%），停止搜索
                                if (isWithinTolerance(totalSmallAmount, remainingAmount)) {
                                    break;
                                }
                            }
                        }
                    }
                    
                    // 步骤2：只有能完全消化时（允许±5%容差）才执行拆分
                    if (isWithinTolerance(totalSmallAmount, remainingAmount)) {
                        BigDecimal diff = totalSmallAmount.subtract(remainingAmount);
                        BigDecimal diffPercent = diff.abs().divide(remainingAmount, 4, BigDecimal.ROUND_HALF_UP).multiply(BigDecimal.valueOf(100));
                        log.info("找到拆分方案：{} 可由 {} 个公司消化（总和：{}，差额：{}，百分比：{}%）", 
                            remainingAmount, validDownstreams.size(), totalSmallAmount, diff, diffPercent);
                        
                        // 执行拆分匹配
                        for (Company downstream : validDownstreams) {
                            BigDecimal downstreamProfitRetention = getProfitRetention(downstream);
                            BigDecimal newChainProfit = chainProfit.add(downstreamProfitRetention);
                            BigDecimal downstreamAmount = getInvoiceAmount(downstream);
                            
                            // 创建匹配记录
                            AutoMatchVO match = new AutoMatchVO();
                            if (current.isMergeNode) {
                                match.setMainCompanyId(null);
                                match.setMainCompanyName(current.mergeName);
                                match.setMainCompanyInvoiceAmount(current.mergeAmount);
                            } else {
                                match.setMainCompanyId(currentCompany.getId());
                                match.setMainCompanyName(currentCompany.getCompanyName());
                                match.setMainCompanyInvoiceAmount(getInvoiceAmount(currentCompany));
                            }
                            match.setPartnerCompanyId(downstream.getId());
                            match.setPartnerCompanyName(downstream.getCompanyName());
                            match.setPartnerCompanyInvoiceAmount(downstreamAmount);
                            match.setMatchType("SPLIT_MATCH");
                            match.setMatchDescription(String.format("链条%d-第%d层-完全拆分（分配：%s，链条利润：%.3f）", 
                                chainIndex, currentLevel, downstreamAmount, newChainProfit));
                            match.setChain(currentName + " -> " + downstream.getCompanyName());
                            match.setUpstreamUnitPrice(currentUnitPrice);
                            match.setDownstreamProfitRetention(downstreamProfitRetention);
                            
                            // 计算下游单价和总金额（修复：拆分匹配时也需要计算）
                            Integer downstreamItemCount = getItemCount(downstream);
                            if (currentUnitPrice != null && downstreamItemCount != null && downstreamItemCount > 0) {
                                BigDecimal itemCountDecimal = new BigDecimal(downstreamItemCount);
                                // 下游总金额 = (件数 × 上游单价 × 利润留存) + (件数 × 上游单价)
                                BigDecimal part1 = itemCountDecimal.multiply(currentUnitPrice).multiply(downstreamProfitRetention);
                                BigDecimal part2 = itemCountDecimal.multiply(currentUnitPrice);
                                BigDecimal downstreamTotalAmount = part1.add(part2);
                                // 下游单价 = 下游总金额 ÷ 件数
                                BigDecimal downstreamUnitPrice = downstreamTotalAmount.divide(itemCountDecimal, 4, BigDecimal.ROUND_HALF_UP);
                                
                                match.setDownstreamItemCount(downstreamItemCount);
                                match.setDownstreamTotalAmount(downstreamTotalAmount);
                                match.setDownstreamUnitPrice(downstreamUnitPrice);
                            }
                            
                            allMatchResults.add(match);
                            usedCompanies.add(downstream.getId());
                            assignedDownstreams.add(downstream);
                            remainingAmount = remainingAmount.subtract(downstreamAmount);
                            
                            // 累加本链条利润留存
                            chainProfit = newChainProfit;
                            newConsecutiveEqualMatchCount = 0; // 拆分匹配后重置连续等额匹配计数
                            
                            log.info("拆分匹配：{} -> {}，票额：{}，链条利润：{}（连续等额计数重置）", 
                                currentName, downstream.getCompanyName(), downstreamAmount, chainProfit);
                            
                            // 检查是否达到阈值
                            if (chainProfit.compareTo(PROFIT_THRESHOLD) >= 0) {
                                chainProfitReached = true;
                                log.info("====== 链条{}利润达阈值 {} ======", chainIndex, PROFIT_THRESHOLD);
                            }
                        }
                        
                        // 完全消化，剩余归零
                        remainingAmount = BigDecimal.ZERO;
                        
                    } else {
                        // 无法完全消化，但不终止链条，继续尝试部分匹配
                        log.info("公司 {} 无法完全拆分（需要：{}，可分配：{}），尝试部分匹配", 
                            currentName, remainingAmount, totalSmallAmount);
                        
                        // 即使不能完全消化，也执行部分匹配（有多少匹配多少）
                        if (!validDownstreams.isEmpty()) {
                            for (Company downstream : validDownstreams) {
                                BigDecimal downstreamProfitRetention = getProfitRetention(downstream);
                                BigDecimal newChainProfit = chainProfit.add(downstreamProfitRetention);
                                BigDecimal downstreamAmount = getInvoiceAmount(downstream);
                                
                                AutoMatchVO match = new AutoMatchVO();
                                if (current.isMergeNode) {
                                    match.setMainCompanyId(null);
                                    match.setMainCompanyName(current.mergeName);
                                    match.setMainCompanyInvoiceAmount(current.mergeAmount);
                                } else {
                                    match.setMainCompanyId(currentCompany.getId());
                                    match.setMainCompanyName(currentCompany.getCompanyName());
                                    match.setMainCompanyInvoiceAmount(getInvoiceAmount(currentCompany));
                                }
                                match.setPartnerCompanyId(downstream.getId());
                                match.setPartnerCompanyName(downstream.getCompanyName());
                                match.setPartnerCompanyInvoiceAmount(downstreamAmount);
                                match.setMatchType("PARTIAL_MATCH");
                                match.setMatchDescription(String.format("链条%d-第%d层-部分匹配（分配：%s，链条利润：%.3f）", 
                                    chainIndex, currentLevel, downstreamAmount, newChainProfit));
                                match.setChain(currentName + " -> " + downstream.getCompanyName());
                                match.setUpstreamUnitPrice(currentUnitPrice);
                                match.setDownstreamProfitRetention(downstreamProfitRetention);
                                
                                Integer downstreamItemCount = getItemCount(downstream);
                                if (currentUnitPrice != null && downstreamItemCount != null && downstreamItemCount > 0) {
                                    BigDecimal itemCountDecimal = new BigDecimal(downstreamItemCount);
                                    BigDecimal part1 = itemCountDecimal.multiply(currentUnitPrice).multiply(downstreamProfitRetention);
                                    BigDecimal part2 = itemCountDecimal.multiply(currentUnitPrice);
                                    BigDecimal downstreamTotalAmount = part1.add(part2);
                                    BigDecimal downstreamUnitPrice = downstreamTotalAmount.divide(itemCountDecimal, 4, BigDecimal.ROUND_HALF_UP);
                                    match.setDownstreamItemCount(downstreamItemCount);
                                    match.setDownstreamTotalAmount(downstreamTotalAmount);
                                    match.setDownstreamUnitPrice(downstreamUnitPrice);
                                }
                                
                                allMatchResults.add(match);
                                usedCompanies.add(downstream.getId());
                                assignedDownstreams.add(downstream);
                                remainingAmount = remainingAmount.subtract(downstreamAmount);
                                chainProfit = newChainProfit;
                                newConsecutiveEqualMatchCount = 0;
                                
                                log.info("部分匹配：{} -> {}，票额：{}，链条利润：{}", 
                                    currentName, downstream.getCompanyName(), downstreamAmount, chainProfit);
                                
                                if (chainProfit.compareTo(PROFIT_THRESHOLD) >= 0) {
                                    chainProfitReached = true;
                                    log.info("====== 链条{}利润达阈值 {} ======", chainIndex, PROFIT_THRESHOLD);
                                    break;
                                }
                            }
                        }
                        // 不终止，继续处理剩余（如果有的话）
                    }
                }
                
                // 下游公司加入队列继续处理（如果利润阈值未达到）
                if (!chainProfitReached) {
                    for (Company downstream : assignedDownstreams) {
                        // 传递连续等额匹配计数，isStartCompany=false
                        toProcess.offer(new NodeInfo(downstream, currentUnitPrice, currentLevel + 1, false, null, false, newConsecutiveEqualMatchCount));
                    }
                } else {
                    // 利润阈值已达到，下游公司直接流向过渡公司
                    for (Company downstream : assignedDownstreams) {
                        if (transitionCompany1 != null) {
                            AutoMatchVO toTransition = new AutoMatchVO();
                            toTransition.setMainCompanyId(downstream.getId());
                            toTransition.setMainCompanyName(downstream.getCompanyName());
                            toTransition.setMainCompanyInvoiceAmount(getInvoiceAmount(downstream));
                            toTransition.setPartnerCompanyId(transitionCompany1.getId());
                            toTransition.setPartnerCompanyName(transitionCompany1.getCompanyName());
                            toTransition.setPartnerCompanyInvoiceAmount(getInvoiceAmount(downstream));
                            toTransition.setMatchType("TO_TRANSITION");
                            toTransition.setMatchDescription(String.format("链条%d利润达阈值，流向过渡公司", chainIndex));
                            toTransition.setChain(downstream.getCompanyName() + " -> " + transitionCompany1.getCompanyName() + "（过渡）");
                            allMatchResults.add(toTransition);
                        }
                    }
                }
                
                // 如果还有剩余，尝试合并多个小公司
                if (remainingAmount.compareTo(BigDecimal.ZERO) > 0 && !chainProfitReached) {
                    List<Company> unusedSmallCompanies = new ArrayList<>();
                    for (Company company : availableCompanies) {
                        if (!usedCompanies.contains(company.getId()) && 
                            (currentCompany == null || !company.getId().equals(currentCompany.getId()))) {
                            BigDecimal amount = getInvoiceAmount(company);
                            if (amount.compareTo(remainingAmount) < 0 && amount.compareTo(BigDecimal.ZERO) > 0) {
                                unusedSmallCompanies.add(company);
                            }
                        }
                    }
                    
                    List<Company> mergeGroup = findMergeGroup(unusedSmallCompanies, remainingAmount);
                    
                    if (mergeGroup != null && !mergeGroup.isEmpty()) {
                        mergeNodeCounter++;
                        BigDecimal mergeTotal = BigDecimal.ZERO;
                        StringBuilder mergeNames = new StringBuilder("【合并节点" + mergeNodeCounter + "】(");
                        
                        for (int i = 0; i < mergeGroup.size(); i++) {
                            Company c = mergeGroup.get(i);
                            mergeTotal = mergeTotal.add(getInvoiceAmount(c));
                            usedCompanies.add(c.getId());
                            
                            AutoMatchVO toMerge = new AutoMatchVO();
                            if (current.isMergeNode) {
                                toMerge.setMainCompanyId(null);
                                toMerge.setMainCompanyName(current.mergeName);
                            } else {
                                toMerge.setMainCompanyId(currentCompany.getId());
                                toMerge.setMainCompanyName(currentCompany.getCompanyName());
                            }
                            toMerge.setMainCompanyInvoiceAmount(remainingAmount);
                            toMerge.setPartnerCompanyId(c.getId());
                            toMerge.setPartnerCompanyName(c.getCompanyName());
                            toMerge.setPartnerCompanyInvoiceAmount(getInvoiceAmount(c));
                            toMerge.setMatchType("TO_MERGE");
                            toMerge.setMatchDescription("合并到节点" + mergeNodeCounter);
                            allMatchResults.add(toMerge);
                            
                            if (i > 0) mergeNames.append("+");
                            mergeNames.append(c.getCompanyName());
                        }
                        mergeNames.append(")=").append(mergeTotal);
                        
                        log.info("创建合并节点：{}，总票额：{}", mergeNames, mergeTotal);
                        
                        // 合并节点也重置连续等额匹配计数
                        NodeInfo mergeNode = new NodeInfo(null, currentUnitPrice, currentLevel + 1, true, null, false, 0);
                        mergeNode.mergeName = mergeNames.toString();
                        mergeNode.mergeAmount = mergeTotal;
                        mergeNode.mergeCompanies = mergeGroup;
                        toProcess.offer(mergeNode);
                        
                        remainingAmount = BigDecimal.ZERO;
                    } else {
                        // 无法合并，记录剩余金额
                        log.info("公司 {} 还有剩余票额：{}，无法找到合适的下游公司", currentName, remainingAmount);
                        
                        AutoMatchVO remainingMatch = new AutoMatchVO();
                        if (current.isMergeNode) {
                            remainingMatch.setMainCompanyId(null);
                            remainingMatch.setMainCompanyName(current.mergeName);
                        } else {
                            remainingMatch.setMainCompanyId(currentCompany.getId());
                            remainingMatch.setMainCompanyName(currentCompany.getCompanyName());
                        }
                        remainingMatch.setMainCompanyInvoiceAmount(currentAmount);
                        remainingMatch.setPartnerCompanyId(null);
                        remainingMatch.setPartnerCompanyName("【剩余未分配】");
                        remainingMatch.setPartnerCompanyInvoiceAmount(remainingAmount);
                        remainingMatch.setMatchType("REMAINING");
                        remainingMatch.setMatchDescription(String.format("链条%d-第%d层剩余：%s", chainIndex, currentLevel, remainingAmount));
                        allMatchResults.add(remainingMatch);
                    }
                }
            } // end while toProcess
            
            chainIndex++;
            log.info("====== 第 {} 条链条结束，利润：{} ======", chainIndex - 1, chainProfit);
        } // end while true (多链条循环)

        // 更新下游公司单价
        updateDownstreamUnitPrices(allMatchResults, companyMap);

        log.info("====== 自动匹配完成，共 {} 条链条，{} 组合作关系 ======", chainIndex - 1, allMatchResults.size());
        return allMatchResults;
    }
    
    /**
     * 查找可以合并的公司组合（2-3个公司求和等于目标值）
     */
    private List<Company> findMergeGroup(List<Company> candidates, BigDecimal targetAmount) {
        if (candidates.size() < 2) return null;
        
        // 尝试2个公司的组合
        for (int i = 0; i < candidates.size(); i++) {
            for (int j = i + 1; j < candidates.size(); j++) {
                BigDecimal sum = getInvoiceAmount(candidates.get(i)).add(getInvoiceAmount(candidates.get(j)));
                if (sum.compareTo(targetAmount) == 0) {
                    return Arrays.asList(candidates.get(i), candidates.get(j));
                }
            }
        }
        
        // 尝试3个公司的组合
        for (int i = 0; i < candidates.size(); i++) {
            for (int j = i + 1; j < candidates.size(); j++) {
                for (int k = j + 1; k < candidates.size(); k++) {
                    BigDecimal sum = getInvoiceAmount(candidates.get(i))
                        .add(getInvoiceAmount(candidates.get(j)))
                        .add(getInvoiceAmount(candidates.get(k)));
                    if (sum.compareTo(targetAmount) == 0) {
                        return Arrays.asList(candidates.get(i), candidates.get(j), candidates.get(k));
                    }
                }
            }
        }
        
        // 尝试找到最接近但不超过目标值的组合（贪心）
        List<Company> greedyGroup = new ArrayList<>();
        BigDecimal greedySum = BigDecimal.ZERO;
        List<Company> sortedCandidates = new ArrayList<>(candidates);
        sortedCandidates.sort((a, b) -> getInvoiceAmount(b).compareTo(getInvoiceAmount(a)));
        
        for (Company c : sortedCandidates) {
            BigDecimal amount = getInvoiceAmount(c);
            if (greedySum.add(amount).compareTo(targetAmount) <= 0) {
                greedyGroup.add(c);
                greedySum = greedySum.add(amount);
                if (greedySum.compareTo(targetAmount) == 0) {
                    return greedyGroup;
                }
            }
        }
        
        return greedyGroup.size() >= 2 ? greedyGroup : null;
    }
    
    /**
     * 内部类：节点信息（支持普通公司和合并节点）
     */
    private static class NodeInfo {
        Company company;
        BigDecimal unitPrice;
        int level;
        boolean isMergeNode;
        String mergeName;
        BigDecimal mergeAmount;
        List<Company> mergeCompanies;
        boolean isStartCompany;  // 是否是初始公司（初始公司不能等额匹配）
        int consecutiveEqualMatchCount;  // 连续等额匹配次数
        
        NodeInfo(Company company, BigDecimal unitPrice, int level, boolean isMergeNode, List<Company> mergeCompanies, boolean isStartCompany, int consecutiveEqualMatchCount) {
            this.company = company;
            this.unitPrice = unitPrice;
            this.level = level;
            this.isMergeNode = isMergeNode;
            this.mergeCompanies = mergeCompanies;
            this.isStartCompany = isStartCompany;
            this.consecutiveEqualMatchCount = consecutiveEqualMatchCount;
        }
    }
    
    /**
     * 按文档规则构建单条链条
     * 核心逻辑：
     * 1. 从起始公司开始，进行相等开票量匹配（只匹配1次，形成单链条A->B->C->D）
     * 2. 每个下游升级为新上游，继续匹配（链式传递）
     * 3. 无法匹配时触发支点（2-3个公司求和）
     * 4. 利润留存累加达0.2时终止链条
     * 5. 每个公司只能作为一次上游、一次下游（不可重复出现）
     */
    private List<AutoMatchVO> buildChainByDocument(
            Company startCompany,
            List<Company> availableCompanies,
            Set<Long> usedAsUpstream,
            Set<Long> usedAsDownstream,
            Map<Long, Company> companyMap) {
        
        List<AutoMatchVO> chainResults = new ArrayList<>();
        BigDecimal accumulatedProfitRetention = BigDecimal.ZERO;  // 累计利润留存
        
        // 使用队列处理待匹配的上游公司
        Queue<Company> upstreamQueue = new LinkedList<>();
        upstreamQueue.offer(startCompany);
        
        // 标记起始公司为已使用
        usedAsUpstream.add(startCompany.getId());
        
        // 累加起始公司的利润留存
        BigDecimal startProfitRetention = getProfitRetention(startCompany);
        accumulatedProfitRetention = accumulatedProfitRetention.add(startProfitRetention);
        log.info("起始公司 {} 利润留存：{}，累计利润留存：{}", 
            startCompany.getCompanyName(), startProfitRetention, accumulatedProfitRetention);
        
        // 当前上游的单价（初始为数据库中的单价）
        Map<Long, BigDecimal> upstreamUnitPrices = new HashMap<>();
        upstreamUnitPrices.put(startCompany.getId(), getUnitPrice(startCompany));
        
        while (!upstreamQueue.isEmpty()) {
            // 检查利润留存是否达到阈值
            if (accumulatedProfitRetention.compareTo(PROFIT_THRESHOLD) >= 0) {
                log.info("利润留存累计达到阈值 {}，终止当前链条", PROFIT_THRESHOLD);
                break;
            }
            
            Company currentUpstream = upstreamQueue.poll();
            BigDecimal currentInvoiceAmount = getInvoiceAmount(currentUpstream);
            BigDecimal currentUnitPrice = upstreamUnitPrices.get(currentUpstream.getId());
            
            log.info("处理上游公司：{}，开票量：{}，单价：{}", 
                currentUpstream.getCompanyName(), currentInvoiceAmount, currentUnitPrice);
            
            // 尝试进行相等开票量匹配（只匹配1个下游，形成单链条）
            List<Company> equalDownstreams = findEqualInvoiceAmountDownstreams(
                currentUpstream, currentInvoiceAmount, availableCompanies, usedAsDownstream, MAX_EQUAL_MATCH_COUNT
            );
            
            if (!equalDownstreams.isEmpty()) {
                // 成功进行相等开票量匹配（只有1个下游）
                Company downstream = equalDownstreams.get(0);
                
                // 创建匹配记录
                AutoMatchVO match = createMatchWithCalculation(
                    currentUpstream, downstream, currentUnitPrice, "EQUAL_MATCH", 
                    String.format("相等开票量匹配（开票量：%s）", currentInvoiceAmount)
                );
                chainResults.add(match);
                
                // 标记下游为已使用
                usedAsDownstream.add(downstream.getId());
                
                // 累加下游公司的利润留存
                BigDecimal downstreamProfitRetention = getProfitRetention(downstream);
                accumulatedProfitRetention = accumulatedProfitRetention.add(downstreamProfitRetention);
                
                // 保存下游的计算后单价
                upstreamUnitPrices.put(downstream.getId(), match.getDownstreamUnitPrice());
                
                log.info("相等匹配成功：{} -> {}，下游单价：{}，累计利润留存：{}", 
                    currentUpstream.getCompanyName(), downstream.getCompanyName(), 
                    match.getDownstreamUnitPrice(), accumulatedProfitRetention);
                
                // 检查利润留存
                if (accumulatedProfitRetention.compareTo(PROFIT_THRESHOLD) < 0) {
                    // 下游升级为新的上游，加入队列（形成链条A->B->C->D）
                    if (!usedAsUpstream.contains(downstream.getId())) {
                        upstreamQueue.offer(downstream);
                        usedAsUpstream.add(downstream.getId());
                    }
                } else {
                    log.info("利润留存累计达到阈值，停止匹配");
                }
            } else {
                // 无法找到相等开票量的公司，触发支点匹配
                log.info("无法找到相等开票量的公司，尝试支点匹配");
                
                List<List<Company>> pivotCombinations = findPivotCombinations(
                    currentUpstream, currentInvoiceAmount, availableCompanies, usedAsDownstream
                );
                
                if (!pivotCombinations.isEmpty()) {
                    // 使用第一个满足条件的组合
                    List<Company> pivotDownstreams = pivotCombinations.get(0);
                    
                    log.info("支点匹配成功，找到 {} 个下游公司", pivotDownstreams.size());
                    
                    boolean shouldBreak = false;
                    for (Company downstream : pivotDownstreams) {
                        // 创建支点匹配记录
                        AutoMatchVO match = createMatchWithCalculation(
                            currentUpstream, downstream, currentUnitPrice, "PIVOT_MATCH",
                            String.format("支点匹配（上游开票量：%s，下游开票量：%s）", 
                                currentInvoiceAmount, getInvoiceAmount(downstream))
                        );
                        chainResults.add(match);
                        
                        // 标记下游为已使用
                        usedAsDownstream.add(downstream.getId());
                        
                        // 累加下游公司的利润留存
                        BigDecimal downstreamProfitRetention = getProfitRetention(downstream);
                        accumulatedProfitRetention = accumulatedProfitRetention.add(downstreamProfitRetention);
                        
                        // 保存下游的计算后单价
                        upstreamUnitPrices.put(downstream.getId(), match.getDownstreamUnitPrice());
                        
                        log.info("支点匹配：{} -> {}，下游单价：{}，累计利润留存：{}", 
                            currentUpstream.getCompanyName(), downstream.getCompanyName(),
                            match.getDownstreamUnitPrice(), accumulatedProfitRetention);
                        
                        // 检查利润留存
                        if (accumulatedProfitRetention.compareTo(PROFIT_THRESHOLD) >= 0) {
                            log.info("利润留存累计达到阈值，停止匹配");
                            shouldBreak = true;
                            break;
                        }
                        
                        // 支点中的每个下游升级为新上游，继续迭代（形成分支链条）
                        if (!usedAsUpstream.contains(downstream.getId())) {
                            upstreamQueue.offer(downstream);
                            usedAsUpstream.add(downstream.getId());
                        }
                    }
                    
                    if (shouldBreak) {
                        break;
                    }
                } else {
                    // 无法找到支点组合，当前上游无法继续匹配
                    log.info("无法找到支点组合，上游公司 {} 匹配结束", currentUpstream.getCompanyName());
                }
            }
        }
        
        return chainResults;
    }
    
    
    /**
     * 检查是否为特殊公司（过渡公司1、过渡公司2、结尾公司）
     */
    private boolean isSpecialCompany(Long companyId, Long transitionCompany1Id, Long transitionCompany2Id, Long endCompanyId) {
        if (companyId == null) {
            return false;
        }
        return companyId.equals(transitionCompany1Id) || 
               companyId.equals(transitionCompany2Id) || 
               companyId.equals(endCompanyId);
    }
    
    /**
     * 判断两个开票量是否相等（等额匹配必须完全相等）
     * 
     * @param companyAmount 候选公司的开票量
     * @param targetAmount 目标开票量
     * @return true表示完全相等，可以等额匹配
     */
    private boolean isWithinTolerance(BigDecimal companyAmount, BigDecimal targetAmount) {
        if (companyAmount == null || targetAmount == null) {
            return false;
        }
        
        // 等额匹配：必须完全相等
        boolean isEqual = companyAmount.compareTo(targetAmount) == 0;
        
        if (isEqual) {
            log.debug("开票量 {} 与目标 {} 完全相等，可以等额匹配", companyAmount, targetAmount);
        }
        
        return isEqual;
    }
    
    /**
     * 获取公司开票量（处理String到BigDecimal的转换）
     */
    private BigDecimal getInvoiceAmount(Company company) {
        if (company == null || company.getInvoiceAmount() == null) {
            return BigDecimal.ZERO;
        }
        return company.getInvoiceAmount();
    }
    
    /**
     * 获取公司利润留存（处理String到BigDecimal的转换）
     */
    private BigDecimal getProfitRetention(Company company) {
        if (company == null || company.getProfitRetention() == null || company.getProfitRetention().trim().isEmpty()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(company.getProfitRetention().trim());
        } catch (NumberFormatException e) {
            log.warn("公司 {} 的利润留存格式错误：{}", company.getCompanyName(), company.getProfitRetention());
            return BigDecimal.ZERO;
        }
    }
    
    /**
     * 获取公司件数（处理String到Integer的转换）
     */
    private Integer getItemCount(Company company) {
        if (company == null || company.getItemCount() == null || company.getItemCount().trim().isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(company.getItemCount().trim());
        } catch (NumberFormatException e) {
            log.warn("公司 {} 的件数格式错误：{}", company.getCompanyName(), company.getItemCount());
            return 0;
        }
    }
    
    /**
     * 获取公司单价（处理String到BigDecimal的转换）
     */
    private BigDecimal getUnitPrice(Company company) {
        if (company == null || company.getUnit_price() == null || company.getUnit_price().trim().isEmpty()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(company.getUnit_price().trim());
        } catch (NumberFormatException e) {
            log.warn("公司 {} 的单价格式错误：{}", company.getCompanyName(), company.getUnit_price());
            return BigDecimal.ZERO;
        }
    }
    
    /**
     * 查找下一个可用的起始公司（未作为上游使用的公司）
     */
    private Company findNextStartCompany(List<Company> availableCompanies, Set<Long> usedAsUpstream) {
        for (Company company : availableCompanies) {
            if (!usedAsUpstream.contains(company.getId())) {
                return company;
            }
        }
        return null;
    }
    
    /**
     * 查找相等开票量的下游公司（只返回1个，形成单链条）
     * 规则：开票量与上游公司完全相等，且未作为下游使用过
     * 逻辑：相等开票量的公司只合作一次，形成链式结构 A -> B -> C -> D
     */
    private List<Company> findEqualInvoiceAmountDownstreams(
            Company upstream,
            BigDecimal targetAmount,
            List<Company> availableCompanies,
            Set<Long> usedAsDownstream,
            int maxCount) {
        
        List<Company> result = new ArrayList<>();
        
        for (Company company : availableCompanies) {
            // 排除上游自己（不能自己给自己开票）
            if (company.getId().equals(upstream.getId())) {
                continue;
            }
            
            // 检查是否已作为下游使用（每个公司只能作为一次下游）
            if (usedAsDownstream.contains(company.getId())) {
                continue;
            }
            
            // 检查开票量是否相等
            BigDecimal companyAmount = getInvoiceAmount(company);
            if (companyAmount.compareTo(targetAmount) == 0) {
                result.add(company);
                
                // 达到最大匹配数量（通常为1，形成单链条）
                if (result.size() >= maxCount) {
                    break;
                }
            }
        }
        
        return result;
    }
    
    /**
     * 查找支点组合（2-3个公司的开票量求和等于目标值）
     * 规则：穷举所有可能的2-3个公司组合，找到第一个满足的
     */
    private List<List<Company>> findPivotCombinations(
            Company upstream,
            BigDecimal targetAmount,
            List<Company> availableCompanies,
            Set<Long> usedAsDownstream) {
        
        List<List<Company>> result = new ArrayList<>();
        
        // 筛选可用公司（排除上游自己和已使用的）
        List<Company> candidates = new ArrayList<>();
        for (Company company : availableCompanies) {
            if (!company.getId().equals(upstream.getId()) && !usedAsDownstream.contains(company.getId())) {
                candidates.add(company);
            }
        }
        
        // 尝试2个公司的组合
        for (int i = 0; i < candidates.size(); i++) {
            for (int j = i + 1; j < candidates.size(); j++) {
                Company c1 = candidates.get(i);
                Company c2 = candidates.get(j);
                
                BigDecimal sum = getInvoiceAmount(c1).add(getInvoiceAmount(c2));
                if (sum.compareTo(targetAmount) == 0) {
                    List<Company> combination = Arrays.asList(c1, c2);
                    result.add(combination);
                    log.info("找到2个公司支点组合：{} + {} = {}", 
                        c1.getCompanyName(), c2.getCompanyName(), sum);
                    return result; // 找到第一个满足的组合就返回
                }
            }
        }
        
        // 尝试3个公司的组合
        for (int i = 0; i < candidates.size(); i++) {
            for (int j = i + 1; j < candidates.size(); j++) {
                for (int k = j + 1; k < candidates.size(); k++) {
                    Company c1 = candidates.get(i);
                    Company c2 = candidates.get(j);
                    Company c3 = candidates.get(k);
                    
                    BigDecimal sum = getInvoiceAmount(c1).add(getInvoiceAmount(c2)).add(getInvoiceAmount(c3));
                    if (sum.compareTo(targetAmount) == 0) {
                        List<Company> combination = Arrays.asList(c1, c2, c3);
                        result.add(combination);
                        log.info("找到3个公司支点组合：{} + {} + {} = {}", 
                            c1.getCompanyName(), c2.getCompanyName(), c3.getCompanyName(), sum);
                        return result; // 找到第一个满足的组合就返回
                    }
                }
            }
        }
        
        return result;
    }
    
    /**
     * 创建匹配记录并计算下游总金额和单价
     * 计算公式（文档3.1和3.2）：
     * 下游总金额 = (下游件数 × 上游单价 × 下游利润留存) + (下游件数 × 上游单价)
     * 下游单价 = 下游总金额 ÷ 下游件数
     */
    private AutoMatchVO createMatchWithCalculation(
            Company upstream,
            Company downstream,
            BigDecimal upstreamUnitPrice,
            String matchType,
            String description) {
        
        AutoMatchVO match = new AutoMatchVO();
        
        // 设置上游公司信息
        match.setMainCompanyId(upstream.getId());
        match.setMainCompanyName(upstream.getCompanyName());
        match.setMainCompanyInvoiceAmount(getInvoiceAmount(upstream));
        
        // 设置下游公司信息
        match.setPartnerCompanyId(downstream.getId());
        match.setPartnerCompanyName(downstream.getCompanyName());
        match.setPartnerCompanyInvoiceAmount(getInvoiceAmount(downstream));
        
        // 设置匹配类型和描述
        match.setMatchType(matchType);
        match.setMatchDescription(description);
        
        // 获取下游公司的件数和利润留存
        Integer downstreamItemCount = getItemCount(downstream);
        BigDecimal downstreamProfitRetention = getProfitRetention(downstream);
        
        // 计算下游总金额：(件数 × 上游单价 × 利润留存) + (件数 × 上游单价)
        BigDecimal itemCountDecimal = new BigDecimal(downstreamItemCount);
        BigDecimal part1 = itemCountDecimal.multiply(upstreamUnitPrice).multiply(downstreamProfitRetention);
        BigDecimal part2 = itemCountDecimal.multiply(upstreamUnitPrice);
        BigDecimal downstreamTotalAmount = part1.add(part2);
        
        // 计算下游单价：下游总金额 ÷ 件数
        BigDecimal downstreamUnitPrice = BigDecimal.ZERO;
        if (downstreamItemCount > 0) {
            downstreamUnitPrice = downstreamTotalAmount.divide(itemCountDecimal, 4, BigDecimal.ROUND_HALF_UP);
        }
        
        // 设置计算结果
        match.setDownstreamTotalAmount(downstreamTotalAmount);
        match.setDownstreamUnitPrice(downstreamUnitPrice);
        match.setDownstreamItemCount(downstreamItemCount);
        match.setDownstreamProfitRetention(downstreamProfitRetention);
        match.setUpstreamUnitPrice(upstreamUnitPrice);
        
        // 设置链条信息
        match.setChain(upstream.getCompanyName() + " -> " + downstream.getCompanyName());
        
        log.debug("计算结果 - 上游单价：{}，下游件数：{}，下游利润留存：{}，下游总金额：{}，下游单价：{}", 
            upstreamUnitPrice, downstreamItemCount, downstreamProfitRetention, 
            downstreamTotalAmount, downstreamUnitPrice);
        
        return match;
    }
    
    /**
     * 处理未完成合作的公司，与过渡公司1合作
     * 规则：所有未作为下游的公司，都与过渡公司1合作
     */
    private void handleUnmatchedCompanies(
            List<Company> availableCompanies,
            Set<Long> usedAsUpstream,
            Set<Long> usedAsDownstream,
            Company transitionCompany1,
            List<AutoMatchVO> matchResults) {
        
        log.info("====== 开始处理未完成合作的公司，与过渡公司1合作 ======");
        
        BigDecimal transitionUnitPrice = getUnitPrice(transitionCompany1);
        int unmatchedCount = 0;
        
        for (Company company : availableCompanies) {
            // 如果公司未作为下游使用过，则与过渡公司1合作
            if (!usedAsDownstream.contains(company.getId())) {
                AutoMatchVO match = createMatchWithCalculation(
                    company,
                    transitionCompany1,
                    getUnitPrice(company),
                    "TRANSITION_MATCH",
                    String.format("过渡公司1收尾合作（公司 %s 未完成合作）", company.getCompanyName())
                );
                matchResults.add(match);
                unmatchedCount++;
                
                log.info("过渡合作：{} -> 过渡公司1", company.getCompanyName());
            }
        }
        
        log.info("共处理 {} 个未完成合作的公司", unmatchedCount);
    }
    
    /**
     * 更新所有下游公司的单价到数据库
     * 规则：将计算出的下游单价更新回Company表的unit_price字段
     */
    private void updateDownstreamUnitPrices(List<AutoMatchVO> matchResults, Map<Long, Company> companyMap) {
        log.info("====== 开始更新下游公司单价到数据库 ======");
        
        int updateCount = 0;
        for (AutoMatchVO match : matchResults) {
            Long downstreamId = match.getPartnerCompanyId();
            BigDecimal downstreamUnitPrice = match.getDownstreamUnitPrice();
            
            Company downstream = companyMap.get(downstreamId);
            if (downstream != null && downstreamUnitPrice != null) {
                // 更新单价字段
                downstream.setUnit_price(downstreamUnitPrice.toString());
                companyMapper.updateById(downstream);
                updateCount++;
                
                log.debug("更新公司 {} 的单价：{}", downstream.getCompanyName(), downstreamUnitPrice);
            }
        }
        
        log.info("共更新 {} 个公司的单价", updateCount);
    }
    


    @Override
    public List<CompanyVO> getCompaniesFromOrderPlan() {
        log.info("从报单公司表中获取公司列表");

        // 获取所有报单公司（按开票量降序）
        LambdaQueryWrapper<Company> wrapper = new LambdaQueryWrapper<>();
//        wrapper.eq(Company::getCompanyType, "报单公司")
//                .orderByDesc(Company::getInvoiceAmount);
        List<Company> companies = companyMapper.selectList(wrapper);

        // 转换为VO
        List<CompanyVO> result = companies.stream()
                .map(company -> {
                    CompanyVO vo = new CompanyVO();
                    BeanUtils.copyProperties(company, vo);
                    return vo;
                })
                .collect(Collectors.toList());

        log.info("从报单公司表中获取到 {} 家公司", result.size());
        return result;
    }


    @Override
    @Transactional
    public int importToSchedulingPlan(List<AutoMatchVO> matchResults) {
        if (matchResults == null || matchResults.isEmpty()) {
            log.warn("没有匹配结果需要导入");
            return 0;
        }

        log.info("开始导入 {} 条匹配结果到排单计划表", matchResults.size());

        int importedCount = 0;
        final int CHAIN_DEFAULT_COMPANIES = 10; // 每个链条默认10家公司
        final int CHAIN_MAX_COMPANIES = 20; // 每个链条最多20家公司（可以手动增加到20家）
        
        // 链条名称列表：链条A, 链条B, 链条C, 链条D...
        List<String> chainNames = new ArrayList<>();
        chainNames.add("链条A");
        
        // 每个链条的唯一公司集合
        Map<String, Set<String>> chainCompanies = new HashMap<>();
        chainCompanies.put("链条A", new HashSet<>());
        
        // 每个链条的记录数统计
        Map<String, Integer> chainRecordCounts = new HashMap<>();
        chainRecordCounts.put("链条A", 0);
        
        // 当前使用的链条索引
        int currentChainIndex = 0;
        String currentChainName = chainNames.get(currentChainIndex);

        for (AutoMatchVO match : matchResults) {
            String mainCompany = match.getMainCompanyName();
            String partnerCompany = match.getPartnerCompanyName();
            
            // 获取当前链条的公司集合
            Set<String> currentChainCompanies = chainCompanies.get(currentChainName);
            
            // 检查添加这两个公司后是否会超过限制
            Set<String> tempSet = new HashSet<>(currentChainCompanies);
            tempSet.add(mainCompany);
            tempSet.add(partnerCompany);
            
            // 如果超过20家，创建新链条
            if (tempSet.size() > CHAIN_MAX_COMPANIES) {
                // 创建新链条
                currentChainIndex++;
                String newChainName = getChainNameByIndex(currentChainIndex);
                chainNames.add(newChainName);
                chainCompanies.put(newChainName, new HashSet<>());
                chainRecordCounts.put(newChainName, 0);
                currentChainName = newChainName;
                currentChainCompanies = chainCompanies.get(currentChainName);
                
                log.info("链条{}已满20家公司，自动创建新链条：{}", 
                        getChainNameByIndex(currentChainIndex - 1), newChainName);
            }
            
            // 添加公司到当前链条
            currentChainCompanies.add(mainCompany);
            currentChainCompanies.add(partnerCompany);
            
            // 统计记录数
            chainRecordCounts.put(currentChainName, chainRecordCounts.get(currentChainName) + 1);
            
            SchedulingCompany schedulingCompany = new SchedulingCompany();
            schedulingCompany.setServerName("服务器01");
            schedulingCompany.setChainName(currentChainName);
            schedulingCompany.setMainCompany(mainCompany);
            schedulingCompany.setPartnerCompany(partnerCompany);
            
            // 设置默认值
            schedulingCompany.setQuantity(1);
            schedulingCompany.setUnitPrice(BigDecimal.ZERO);
            schedulingCompany.setTotalPrice(BigDecimal.ZERO);
            schedulingCompany.setAmount(BigDecimal.ZERO);
            schedulingCompany.setProfit(BigDecimal.ZERO);
            schedulingCompany.setBizDate(LocalDate.now());
            schedulingCompany.setCreatedAt(LocalDateTime.now());
            schedulingCompany.setUpdatedAt(LocalDateTime.now());

            schedulingCompanyMapper.insert(schedulingCompany);
            importedCount++;
        }

        // 输出统计信息
        StringBuilder logMessage = new StringBuilder("成功导入 ").append(importedCount).append(" 条记录到排单计划表");
        for (String chainName : chainNames) {
            int companyCount = chainCompanies.get(chainName).size();
            int recordCount = chainRecordCounts.get(chainName);
            logMessage.append("（").append(chainName).append("：").append(companyCount)
                      .append("家公司，").append(recordCount).append("条记录）");
        }
        log.info(logMessage.toString());
        
        return importedCount;
    }
    
    /**
     * 根据索引获取链条名称
     * 0 -> 链条A, 1 -> 链条B, 2 -> 链条C, ...
     */
    private String getChainNameByIndex(int index) {
        if (index < 0) {
            return "链条A";
        }
        char chainLetter = (char) ('A' + index);
        return "链条" + chainLetter;
    }
}

