package com.example.ordersystem.service;

import com.example.ordersystem.dao.CompanyInvoiceDataDao;
import com.example.ordersystem.dto.ChainMatchModels.*;
import com.example.ordersystem.entity.CompanyInvoiceData;
import com.example.ordersystem.entity.SchedulingCompany;
import com.example.ordersystem.mapper.SchedulingCompanyMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 链条匹配服务
 * 实现自动排公司功能：等额匹配、拆分匹配、分支合并
 */
@Service
public class ChainMatchService {

    @Autowired
    private CompanyInvoiceDataDao companyInvoiceDataDao;

    @Autowired
    private SchedulingCompanyMapper schedulingCompanyMapper;

    /**
     * 执行链条匹配
     */
    public ChainMatchResponse performChainMatch(ChainMatchRequest request) {
        // 1. 验证请求
        validateRequest(request);

        // 2. 获取所有公司数据
        List<CompanyInvoiceData> allCompanies = companyInvoiceDataDao.findAll();
        Map<String, CompanyInvoiceData> companyMap = buildCompanyMap(allCompanies);

        // 3. 验证特殊公司是否存在
        validateSpecialCompanies(request, companyMap);

        // 4. 构建候选池（排除特殊公司和已使用的公司）
        Set<String> excludedNames = getExcludedCompanyNames(request);
        List<CompanyInvoiceData> candidatePool = buildCandidatePoolWithExcludedIds(
                allCompanies, excludedNames, request.getExcludedCompanyIds());

        // 5. 执行匹配，生成单条链条（使用用户指定的初始公司）
        ChainMatchResponse response = new ChainMatchResponse();
        Set<Integer> usedCompanyIds = new HashSet<>();
        
        // 使用用户指定的初始公司
        CompanyInvoiceData startCompany = companyMap.get(request.getInitialCompany());
        if (startCompany == null) {
            throw new IllegalArgumentException("初始公司不存在：" + request.getInitialCompany());
        }

        // 构建一条链条
        Chain chain = buildChain(startCompany, candidatePool, usedCompanyIds, 
                request.getProfitThreshold(), companyMap, request);
        
        response.getChains().add(chain);

        // 6. 统计信息
        response.setTotalCompaniesUsed(usedCompanyIds.size());
        BigDecimal totalProfit = response.getChains().stream()
                .map(Chain::getCumulativeProfitRetention)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        response.setTotalProfit(totalProfit);

        return response;
    }

    /**
     * 构建单条链条 - 循环逻辑
     * 
     * 流程：
     * 1. 初始节点先拆分（允许部分拆分，剩余显示出来）
     * 2. 拆分出来的节点先进行随机1-3次等额匹配
     * 3. 等额匹配完的节点再尝试拆分
     * 4. 如果拆分和等额都没有，留着等合并
     * 5. 合并完之后继续循环（合并后的节点继续拆分）
     * 6. 唯一终止条件：利润达到阈值
     * 7. 起始公司的票必须分完，没分出的显示出来
     */
    private Chain buildChain(CompanyInvoiceData startCompany, 
                            List<CompanyInvoiceData> candidatePool,
                            Set<Integer> usedCompanyIds,
                            BigDecimal profitThreshold,
                            Map<String, CompanyInvoiceData> companyMap,
                            ChainMatchRequest request) {
        
        Chain chain = new Chain();
        int[] nodeIdSeq = {1};
        BigDecimal[] profitHolder = {BigDecimal.ZERO};
        Random random = new Random();
        
        Integer initialInvoiceQuantity = startCompany.getInvoiceQuantity();

        // 创建初始节点
        ChainNode startNode = createNode(nodeIdSeq[0]++, startCompany, "START", "START", null);
        chain.getNodes().add(startNode);
        usedCompanyIds.add(startCompany.getId());
        profitHolder[0] = profitHolder[0].add(safeProfit(startCompany.getProfitRetention()));
        chain.getLogs().add("链条开始：" + startCompany.getCompanyName() + 
                "，开票量=" + initialInvoiceQuantity +
                "，利润留存=" + startCompany.getProfitRetention() +
                "，目标阈值=" + profitThreshold);

        // 当前待处理节点（需要拆分的）
        List<ChainNode> toSplitNodes = new ArrayList<>();
        toSplitNodes.add(startNode);
        
        // 等待合并的节点（无法拆分也无法等额的）
        List<ChainNode> waitingForMerge = new ArrayList<>();
        
        // 剩余未分配的票额节点
        List<ChainNode> unallocatedNodes = new ArrayList<>();
        
        int cycleNumber = 1;
        int maxCycles = 100;
        int noProgressCount = 0; // 连续无进展计数

        // ========== 主循环 ==========
        while (cycleNumber <= maxCycles && !toSplitNodes.isEmpty()) {
            // 唯一终止条件：利润达到阈值
            if (profitHolder[0].compareTo(profitThreshold) >= 0) {
                chain.getLogs().add("✓ 累计利润 " + profitHolder[0] + " 达到阈值 " + profitThreshold + "，链条完成！");
                waitingForMerge.addAll(toSplitNodes);
                break;
            }
            
            chain.getLogs().add("========== 第 " + cycleNumber + " 轮 ==========");
            chain.getLogs().add("当前利润=" + profitHolder[0] + "，目标=" + profitThreshold + "，待处理=" + toSplitNodes.size());
            
            List<ChainNode> nextRoundNodes = new ArrayList<>();
            
            for (ChainNode parentNode : toSplitNodes) {
                if (profitHolder[0].compareTo(profitThreshold) >= 0) {
                    waitingForMerge.add(parentNode);
                    continue;
                }
                
                Integer targetQuantity = parentNode.getInvoiceQuantity();
                if (targetQuantity == null || targetQuantity <= 0) continue;
                
                // ========== 处理节点：初始节点必须拆分，其他节点先等额再拆分 ==========
                boolean isStartNode = "START".equals(parentNode.getRole());
                boolean processed = false;
                
                // 初始节点必须先拆分：优先精准拆分，没有才部分拆分
                if (isStartNode) {
                    // 先尝试精准拆分
                    List<List<CompanyInvoiceData>> splitCombos = findSplitCombos2or3(candidatePool, usedCompanyIds, targetQuantity, false);
                    boolean isPartialSplit = false;
                    
                    // 精准拆分不行，尝试部分拆分
                    if (splitCombos.isEmpty()) {
                        splitCombos = findSplitCombos2or3(candidatePool, usedCompanyIds, targetQuantity, true);
                        isPartialSplit = true;
                    }
                    
                    if (!splitCombos.isEmpty()) {
                        processed = true;
                        List<CompanyInvoiceData> splitCompanies = splitCombos.get(0);
                        int splitSum = splitCompanies.stream().mapToInt(CompanyInvoiceData::getInvoiceQuantity).sum();
                        
                        String splitType = isPartialSplit ? "【初始部分拆分】" : "【初始精准拆分】";
                        chain.getLogs().add(splitType + parentNode.getCompanyName() + "(" + targetQuantity + ") → " + 
                                splitCompanies.stream().map(c -> c.getCompanyName() + "(" + c.getInvoiceQuantity() + ")").collect(Collectors.joining(" + ")));
                        
                        for (CompanyInvoiceData splitCompany : splitCompanies) {
                            ChainNode splitNode = createNode(nodeIdSeq[0]++, splitCompany, "NORMAL", "SPLIT", parentNode);
                            chain.getNodes().add(splitNode);
                            chain.getEdges().add(createEdge(parentNode.getNodeId(), splitNode.getNodeId(), "SPLIT"));
                            usedCompanyIds.add(splitCompany.getId());
                            profitHolder[0] = profitHolder[0].add(safeProfit(splitCompany.getProfitRetention()));
                            nextRoundNodes.add(splitNode);
                        }
                        
                        // 剩余票额（只有部分拆分才会有剩余）
                        int remaining = targetQuantity - splitSum;
                        if (remaining > 0) {
                            chain.getLogs().add("  ⚠ 剩余票额: " + remaining + "（过渡给过渡公司）");
                            ChainNode remainingNode = new ChainNode();
                            remainingNode.setNodeId(nodeIdSeq[0]++);
                            remainingNode.setCompanyName("剩余" + remaining);
                            remainingNode.setRole("NORMAL");
                            remainingNode.setMatchType("REMAINING");
                            remainingNode.setInvoiceQuantity(remaining);
                            remainingNode.setItemCount(0);
                            remainingNode.setProfitRetention(BigDecimal.ZERO);
                            remainingNode.setUnitPrice(BigDecimal.ZERO);
                            remainingNode.setTotalAmount(BigDecimal.ZERO);
                            chain.getNodes().add(remainingNode);
                            chain.getEdges().add(createEdge(parentNode.getNodeId(), remainingNode.getNodeId(), "REMAINING"));
                            unallocatedNodes.add(remainingNode);
                        }
                    }
                }
                
                // 非初始节点：先等额匹配1-3次
                if (!processed) {
                    List<CompanyInvoiceData> equalMatches = findEqualMatches(candidatePool, usedCompanyIds, targetQuantity);
                    if (!equalMatches.isEmpty()) {
                        int maxEqualMatch = 1 + random.nextInt(3);
                        ChainNode currentNode = parentNode;
                        int equalCount = 0;
                        
                        for (int i = 0; i < maxEqualMatch; i++) {
                            if (profitHolder[0].compareTo(profitThreshold) >= 0) break;
                            
                            Integer qty = currentNode.getInvoiceQuantity();
                            List<CompanyInvoiceData> matches = findEqualMatches(candidatePool, usedCompanyIds, qty);
                            
                            if (!matches.isEmpty()) {
                                CompanyInvoiceData matchCompany = matches.get(0);
                                chain.getLogs().add("【等额" + (i+1) + "/" + maxEqualMatch + "】" + currentNode.getCompanyName() + 
                                    "(开票量:" + qty + ") → " + matchCompany.getCompanyName() + "(开票量:" + matchCompany.getInvoiceQuantity() + ")");
                                
                                ChainNode matchNode = createNode(nodeIdSeq[0]++, matchCompany, "NORMAL", "EQUAL", currentNode);
                                chain.getNodes().add(matchNode);
                                chain.getEdges().add(createEdge(currentNode.getNodeId(), matchNode.getNodeId(), "EQUAL"));
                                usedCompanyIds.add(matchCompany.getId());
                                profitHolder[0] = profitHolder[0].add(safeProfit(matchCompany.getProfitRetention()));
                                currentNode = matchNode;
                                equalCount++;
                            } else {
                                break;
                            }
                        }
                        
                        // 等额匹配后，立即尝试拆分当前节点
                        if (profitHolder[0].compareTo(profitThreshold) < 0) {
                            Integer qty = currentNode.getInvoiceQuantity();
                            List<List<CompanyInvoiceData>> splitCombos = findSplitCombos2or3(candidatePool, usedCompanyIds, qty);
                            if (!splitCombos.isEmpty()) {
                                processed = true;
                                List<CompanyInvoiceData> splitCompanies = splitCombos.get(0);
                                int splitSum = splitCompanies.stream().mapToInt(CompanyInvoiceData::getInvoiceQuantity).sum();
                                
                                chain.getLogs().add("【等额后拆分】" + currentNode.getCompanyName() + "(" + qty + ") → " + 
                                        splitCompanies.stream().map(c -> c.getCompanyName() + "(" + c.getInvoiceQuantity() + ")").collect(Collectors.joining(" + ")));
                                
                                for (CompanyInvoiceData splitCompany : splitCompanies) {
                                    ChainNode splitNode = createNode(nodeIdSeq[0]++, splitCompany, "NORMAL", "SPLIT", currentNode);
                                    chain.getNodes().add(splitNode);
                                    chain.getEdges().add(createEdge(currentNode.getNodeId(), splitNode.getNodeId(), "SPLIT"));
                                    usedCompanyIds.add(splitCompany.getId());
                                    profitHolder[0] = profitHolder[0].add(safeProfit(splitCompany.getProfitRetention()));
                                    nextRoundNodes.add(splitNode);
                                }
                                
                                // 剩余票额
                                int remaining = qty - splitSum;
                                if (remaining > 0) {
                                    chain.getLogs().add("  ⚠ 剩余票额: " + remaining);
                                    ChainNode remainingNode = new ChainNode();
                                    remainingNode.setNodeId(nodeIdSeq[0]++);
                                    remainingNode.setCompanyName("剩余" + remaining);
                                    remainingNode.setRole("NORMAL");
                                    remainingNode.setMatchType("REMAINING");
                                    remainingNode.setInvoiceQuantity(remaining);
                                    remainingNode.setItemCount(0);
                                    remainingNode.setProfitRetention(BigDecimal.ZERO);
                                    remainingNode.setUnitPrice(BigDecimal.ZERO);
                                    remainingNode.setTotalAmount(BigDecimal.ZERO);
                                    chain.getNodes().add(remainingNode);
                                    chain.getEdges().add(createEdge(currentNode.getNodeId(), remainingNode.getNodeId(), "REMAINING"));
                                    unallocatedNodes.add(remainingNode);
                                }
                            } else {
                                // 拆分不了，节点进入下一轮继续尝试
                                processed = true;
                                nextRoundNodes.add(currentNode);
                            }
                        } else {
                            processed = true;
                            nextRoundNodes.add(currentNode);
                        }
                    }
                }
                
                // 等额匹配不行，直接尝试拆分
                if (!processed) {
                    List<List<CompanyInvoiceData>> splitCombos = findSplitCombos2or3(candidatePool, usedCompanyIds, targetQuantity);
                    if (!splitCombos.isEmpty()) {
                        processed = true;
                        List<CompanyInvoiceData> splitCompanies = splitCombos.get(0);
                        int splitSum = splitCompanies.stream().mapToInt(CompanyInvoiceData::getInvoiceQuantity).sum();
                        
                        chain.getLogs().add("【拆分】" + parentNode.getCompanyName() + "(" + targetQuantity + ") → " + 
                                splitCompanies.stream().map(c -> c.getCompanyName() + "(" + c.getInvoiceQuantity() + ")").collect(Collectors.joining(" + ")));
                        
                        for (CompanyInvoiceData splitCompany : splitCompanies) {
                            ChainNode splitNode = createNode(nodeIdSeq[0]++, splitCompany, "NORMAL", "SPLIT", parentNode);
                            chain.getNodes().add(splitNode);
                            chain.getEdges().add(createEdge(parentNode.getNodeId(), splitNode.getNodeId(), "SPLIT"));
                            usedCompanyIds.add(splitCompany.getId());
                            profitHolder[0] = profitHolder[0].add(safeProfit(splitCompany.getProfitRetention()));
                            nextRoundNodes.add(splitNode);
                        }
                        
                        // 剩余票额
                        int remaining = targetQuantity - splitSum;
                        if (remaining > 0) {
                            chain.getLogs().add("  ⚠ 剩余票额: " + remaining);
                            ChainNode remainingNode = new ChainNode();
                            remainingNode.setNodeId(nodeIdSeq[0]++);
                            remainingNode.setCompanyName("剩余" + remaining);
                            remainingNode.setRole("NORMAL");
                            remainingNode.setMatchType("REMAINING");
                            remainingNode.setInvoiceQuantity(remaining);
                            remainingNode.setItemCount(0);
                            remainingNode.setProfitRetention(BigDecimal.ZERO);
                            remainingNode.setUnitPrice(BigDecimal.ZERO);
                            remainingNode.setTotalAmount(BigDecimal.ZERO);
                            chain.getNodes().add(remainingNode);
                            chain.getEdges().add(createEdge(parentNode.getNodeId(), remainingNode.getNodeId(), "REMAINING"));
                            unallocatedNodes.add(remainingNode);
                        }
                    }
                }
                
                // 等额和拆分都不行，等待合并
                if (!processed) {
                    chain.getLogs().add("【等待合并】" + parentNode.getCompanyName() + "(" + targetQuantity + ")");
                    waitingForMerge.add(parentNode);
                }
            }
            
            // 把无法处理的节点也加入等待合并
            if (nextRoundNodes.isEmpty()) {
                // 没有新节点，所有待处理节点都加入等待合并
            }
            
            // ========== 合并阶段：尝试各种组合找到可用的合并 ==========
            if ((nextRoundNodes.isEmpty() || waitingForMerge.size() >= 2) && !waitingForMerge.isEmpty()) {
                chain.getLogs().add("【合并阶段】待合并节点: " + waitingForMerge.size());
                
                List<ChainNode> mergeResults = new ArrayList<>();
                List<ChainNode> toMerge = new ArrayList<>(waitingForMerge);
                waitingForMerge.clear();
                int mergeGroupIndex = 1;
                int noMatchCount = 0;
                
                while (!toMerge.isEmpty() && noMatchCount < 15) {
                    if (profitHolder[0].compareTo(profitThreshold) >= 0) {
                        mergeResults.addAll(toMerge);
                        break;
                    }
                    
                    // 尝试不同的组合大小找到匹配
                    boolean foundMatch = false;
                    
                    // 尝试2-6个节点的组合（扩大范围）
                    int maxSize = Math.min(6, toMerge.size());
                    for (int trySize = 2; trySize <= maxSize && !foundMatch; trySize++) {
                        // 尝试所有可能的组合
                        List<List<Integer>> combinations = getCombinations(toMerge.size(), trySize);
                        
                        for (List<Integer> combo : combinations) {
                            int comboQuantity = combo.stream().mapToInt(i -> toMerge.get(i).getInvoiceQuantity()).sum();
                            List<CompanyInvoiceData> mergeMatches = findEqualMatches(candidatePool, usedCompanyIds, comboQuantity);
                            
                            if (!mergeMatches.isEmpty()) {
                                CompanyInvoiceData mergeCompany = mergeMatches.get(0);
                                List<ChainNode> groupToMerge = new ArrayList<>();
                                
                                // 按索引倒序移除，避免索引变化
                                List<Integer> sortedCombo = new ArrayList<>(combo);
                                sortedCombo.sort(Collections.reverseOrder());
                                for (int idx : sortedCombo) {
                                    groupToMerge.add(0, toMerge.remove(idx));
                                }
                                
                                ChainNode mergeNode = createNode(nodeIdSeq[0]++, mergeCompany, "NORMAL", "MERGE", groupToMerge.get(0));
                                chain.getNodes().add(mergeNode);
                                usedCompanyIds.add(mergeCompany.getId());
                                profitHolder[0] = profitHolder[0].add(safeProfit(mergeCompany.getProfitRetention()));
                                
                                for (ChainNode leaf : groupToMerge) {
                                    chain.getEdges().add(createEdge(leaf.getNodeId(), mergeNode.getNodeId(), "MERGE"));
                                }
                                
                                chain.getLogs().add("【合并" + mergeGroupIndex + "】" + groupToMerge.stream()
                                        .map(n -> n.getCompanyName() + "(" + n.getInvoiceQuantity() + ")")
                                        .collect(Collectors.joining(" + ")) + " = " + comboQuantity + " → " + mergeCompany.getCompanyName());
                                
                                mergeResults.add(mergeNode);
                                foundMatch = true;
                                noMatchCount = 0;
                                mergeGroupIndex++;
                                break;
                            }
                        }
                    }
                    
                    // 如果组合都找不到，尝试单个节点等额匹配（允许复用）
                    if (!foundMatch && !toMerge.isEmpty()) {
                        ChainNode singleNode = toMerge.get(0);
                        Integer nodeQty = singleNode.getInvoiceQuantity();
                        
                        // 优先从未使用的公司中找
                        List<CompanyInvoiceData> singleMatch = findEqualMatches(candidatePool, usedCompanyIds, nodeQty);
                        
                        if (!singleMatch.isEmpty()) {
                            toMerge.remove(0);
                            CompanyInvoiceData matchCompany = singleMatch.get(0);
                            ChainNode matchNode = createNode(nodeIdSeq[0]++, matchCompany, "NORMAL", "EQUAL", singleNode);
                            chain.getNodes().add(matchNode);
                            chain.getEdges().add(createEdge(singleNode.getNodeId(), matchNode.getNodeId(), "EQUAL"));
                            usedCompanyIds.add(matchCompany.getId());
                            profitHolder[0] = profitHolder[0].add(safeProfit(matchCompany.getProfitRetention()));
                            
                            chain.getLogs().add("【单节点等额】" + singleNode.getCompanyName() + 
                                "(开票量:" + nodeQty + ") → " + matchCompany.getCompanyName() + 
                                "(开票量:" + matchCompany.getInvoiceQuantity() + ")");
                            mergeResults.add(matchNode);
                            foundMatch = true;
                            noMatchCount = 0;
                        } else {
                            // 从已使用的公司中找等额匹配（复用），但不能是自己
                            List<CompanyInvoiceData> reusableMatch = candidatePool.stream()
                                    .filter(c -> c.getInvoiceQuantity() != null)
                                    .filter(c -> nodeQty.equals(c.getInvoiceQuantity()))
                                    .filter(c -> !c.getCompanyName().equals(singleNode.getCompanyName()))  // 不能是自己
                                    .collect(Collectors.toList());
                            
                            if (!reusableMatch.isEmpty()) {
                                toMerge.remove(0);
                                CompanyInvoiceData matchCompany = reusableMatch.get(0);
                                ChainNode matchNode = createNode(nodeIdSeq[0]++, matchCompany, "NORMAL", "EQUAL", singleNode);
                                chain.getNodes().add(matchNode);
                                chain.getEdges().add(createEdge(singleNode.getNodeId(), matchNode.getNodeId(), "EQUAL"));
                                // 不添加到usedCompanyIds，因为是复用
                                profitHolder[0] = profitHolder[0].add(safeProfit(matchCompany.getProfitRetention()));
                                
                                chain.getLogs().add("【单节点等额-复用】" + singleNode.getCompanyName() + 
                                    "(开票量:" + nodeQty + ") → " + matchCompany.getCompanyName() + 
                                    "(开票量:" + matchCompany.getInvoiceQuantity() + ") - 复用公司");
                                mergeResults.add(matchNode);
                                foundMatch = true;
                                noMatchCount = 0;
                            }
                        }
                    }
                    
                    // 移除了不合理的"扩展匹配"逻辑：小票量公司不应该匹配到大票量公司
                    // 如果找不到合适的匹配，让节点继续等待合并
                    
                    if (!foundMatch) {
                        // 这个节点暂时无法处理，放回等待列表末尾
                        if (!toMerge.isEmpty()) {
                            ChainNode node = toMerge.remove(0);
                            toMerge.add(node);
                            noMatchCount++;
                        }
                    }
                }
                
                // 剩余无法合并的节点
                waitingForMerge.addAll(toMerge);
                
                // 合并结果继续下一轮拆分
                nextRoundNodes.addAll(mergeResults);
            }
            
            // 检查是否还能继续
            if (nextRoundNodes.isEmpty()) {
                // 如果还有等待合并的节点，强制进行合并
                if (!waitingForMerge.isEmpty()) {
                    chain.getLogs().add("【强制合并】没有新节点，尝试合并 " + waitingForMerge.size() + " 个等待节点");
                    
                    List<ChainNode> forceMergeResults = new ArrayList<>();
                    List<ChainNode> toForceMerge = new ArrayList<>(waitingForMerge);
                    waitingForMerge.clear();
                    
                    // 尝试所有可能的组合
                    int maxTries = 100;
                    int tries = 0;
                    
                    while (!toForceMerge.isEmpty() && tries < maxTries) {
                        if (profitHolder[0].compareTo(profitThreshold) >= 0) {
                            forceMergeResults.addAll(toForceMerge);
                            break;
                        }
                        
                        boolean found = false;
                        
                        // 尝试2-8个节点的各种组合（扩大范围）
                        int maxSize = Math.min(8, toForceMerge.size());
                        for (int size = 2; size <= maxSize && !found; size++) {
                            List<List<Integer>> combos = getCombinations(toForceMerge.size(), size);
                            
                            for (List<Integer> combo : combos) {
                                int qty = combo.stream().mapToInt(i -> toForceMerge.get(i).getInvoiceQuantity()).sum();
                                List<CompanyInvoiceData> matches = findEqualMatches(candidatePool, usedCompanyIds, qty);
                                
                                if (!matches.isEmpty()) {
                                    CompanyInvoiceData mergeCompany = matches.get(0);
                                    List<ChainNode> group = new ArrayList<>();
                                    
                                    List<Integer> sorted = new ArrayList<>(combo);
                                    sorted.sort(Collections.reverseOrder());
                                    for (int idx : sorted) {
                                        group.add(0, toForceMerge.remove(idx));
                                    }
                                    
                                    ChainNode mergeNode = createNode(nodeIdSeq[0]++, mergeCompany, "NORMAL", "MERGE", group.get(0));
                                    chain.getNodes().add(mergeNode);
                                    usedCompanyIds.add(mergeCompany.getId());
                                    profitHolder[0] = profitHolder[0].add(safeProfit(mergeCompany.getProfitRetention()));
                                    
                                    for (ChainNode leaf : group) {
                                        chain.getEdges().add(createEdge(leaf.getNodeId(), mergeNode.getNodeId(), "MERGE"));
                                    }
                                    
                                    chain.getLogs().add("【强制合并】" + group.stream()
                                            .map(n -> n.getCompanyName() + "(" + n.getInvoiceQuantity() + ")")
                                            .collect(Collectors.joining(" + ")) + " = " + qty + " → " + mergeCompany.getCompanyName());
                                    
                                    forceMergeResults.add(mergeNode);
                                    found = true;
                                    break;
                                }
                            }
                        }
                        
                        // 如果组合找不到，尝试找等额公司（允许复用已使用的公司）
                        if (!found && !toForceMerge.isEmpty()) {
                            ChainNode singleNode = toForceMerge.get(0);
                            Integer nodeQty = singleNode.getInvoiceQuantity();
                            
                            // 第一步：优先从未使用的公司中找等额匹配
                            List<CompanyInvoiceData> equalCompanies = findEqualMatches(candidatePool, usedCompanyIds, nodeQty);
                            
                            if (!equalCompanies.isEmpty()) {
                                // 找到未使用的等额公司
                                toForceMerge.remove(0);
                                CompanyInvoiceData equalCompany = equalCompanies.get(0);
                                ChainNode equalNode = createNode(nodeIdSeq[0]++, equalCompany, "NORMAL", "EQUAL", singleNode);
                                chain.getNodes().add(equalNode);
                                chain.getEdges().add(createEdge(singleNode.getNodeId(), equalNode.getNodeId(), "EQUAL"));
                                usedCompanyIds.add(equalCompany.getId());
                                profitHolder[0] = profitHolder[0].add(safeProfit(equalCompany.getProfitRetention()));
                                
                                chain.getLogs().add("【等额匹配】" + singleNode.getCompanyName() + "(" + nodeQty + ") → " + 
                                        equalCompany.getCompanyName() + "(" + equalCompany.getInvoiceQuantity() + ")");
                                forceMergeResults.add(equalNode);
                                found = true;
                            } else {
                                // 第二步：从已使用的公司中找等额匹配（复用公司），但不能是自己
                                List<CompanyInvoiceData> reusableCompanies = candidatePool.stream()
                                        .filter(c -> c.getInvoiceQuantity() != null)
                                        .filter(c -> nodeQty.equals(c.getInvoiceQuantity()))
                                        .filter(c -> !c.getCompanyName().equals(singleNode.getCompanyName()))  // 不能是自己
                                        .collect(Collectors.toList());
                                
                                if (!reusableCompanies.isEmpty()) {
                                    // 找到可复用的等额公司
                                    toForceMerge.remove(0);
                                    CompanyInvoiceData reusableCompany = reusableCompanies.get(0);
                                    ChainNode reusableNode = createNode(nodeIdSeq[0]++, reusableCompany, "NORMAL", "EQUAL", singleNode);
                                    chain.getNodes().add(reusableNode);
                                    chain.getEdges().add(createEdge(singleNode.getNodeId(), reusableNode.getNodeId(), "EQUAL"));
                                    // 注意：不添加到usedCompanyIds，因为是复用
                                    profitHolder[0] = profitHolder[0].add(safeProfit(reusableCompany.getProfitRetention()));
                                    
                                    chain.getLogs().add("【等额匹配-复用】" + singleNode.getCompanyName() + "(" + nodeQty + ") → " + 
                                            reusableCompany.getCompanyName() + "(" + reusableCompany.getInvoiceQuantity() + ") - 复用公司");
                                    forceMergeResults.add(reusableNode);
                                    found = true;
                                } else {
                                    // 第三步：实在找不到等额的，才使用兜底匹配（开票量不等）
                                    // 这种情况应该很少发生
                                    List<CompanyInvoiceData> anyCompanies = candidatePool.stream()
                                            .filter(c -> !usedCompanyIds.contains(c.getId()))
                                            .filter(c -> c.getInvoiceQuantity() != null && c.getInvoiceQuantity() > 0)
                                            .limit(1)
                                            .collect(Collectors.toList());
                                    
                                    if (!anyCompanies.isEmpty()) {
                                        toForceMerge.remove(0);
                                        CompanyInvoiceData anyCompany = anyCompanies.get(0);
                                        
                                        ChainNode fallbackNode = createNode(nodeIdSeq[0]++, anyCompany, "NORMAL", "FALLBACK", singleNode);
                                        chain.getNodes().add(fallbackNode);
                                        chain.getEdges().add(createEdge(singleNode.getNodeId(), fallbackNode.getNodeId(), "FALLBACK"));
                                        usedCompanyIds.add(anyCompany.getId());
                                        profitHolder[0] = profitHolder[0].add(safeProfit(anyCompany.getProfitRetention()));
                                        
                                        chain.getLogs().add("【⚠️ 兜底匹配】" + singleNode.getCompanyName() + "(" + nodeQty + ") → " + 
                                                anyCompany.getCompanyName() + "(" + anyCompany.getInvoiceQuantity() + ") - 开票量不匹配！");
                                        forceMergeResults.add(fallbackNode);
                                        found = true;
                                    }
                                }
                            }
                        }
                        
                        if (!found) {
                            // 无法合并，移到末尾重试
                            if (!toForceMerge.isEmpty()) {
                                toForceMerge.add(toForceMerge.remove(0));
                            }
                            tries++;
                        } else {
                            tries = 0;
                        }
                    }
                    
                    // 剩余无法合并的放回
                    waitingForMerge.addAll(toForceMerge);
                    nextRoundNodes.addAll(forceMergeResults);
                }
                
                // 如果还是没有节点可处理
                if (nextRoundNodes.isEmpty()) {
                    // 获取可用公司列表
                    List<CompanyInvoiceData> availableCompanies = candidatePool.stream()
                            .filter(c -> !usedCompanyIds.contains(c.getId()))
                            .filter(c -> c.getInvoiceQuantity() != null && c.getInvoiceQuantity() > 0)
                            .collect(Collectors.toList());
                    
                    if (availableCompanies.isEmpty() && waitingForMerge.isEmpty()) {
                        chain.getLogs().add("⚠ 没有更多可用公司且无法合并，利润 " + profitHolder[0] + " 未达阈值 " + profitThreshold);
                        break;
                    } else if (!waitingForMerge.isEmpty()) {
                        // 还有等待合并的节点但无法合并
                        // 尝试用任意可用公司继续链条（部分拆分策略）
                        if (!availableCompanies.isEmpty() && profitHolder[0].compareTo(profitThreshold) < 0) {
                            chain.getLogs().add("【部分拆分策略】尝试用可用公司继续链条");
                            
                            for (ChainNode waitNode : new ArrayList<>(waitingForMerge)) {
                                if (profitHolder[0].compareTo(profitThreshold) >= 0) break;
                                if (availableCompanies.isEmpty()) break;
                                
                                Integer waitQty = waitNode.getInvoiceQuantity();
                                // 找所有小于等于该节点开票量的公司
                                List<CompanyInvoiceData> smallerCompanies = availableCompanies.stream()
                                        .filter(c -> c.getInvoiceQuantity() <= waitQty)
                                        .sorted(Comparator.comparing(CompanyInvoiceData::getInvoiceQuantity).reversed())
                                        .collect(Collectors.toList());
                                
                                if (!smallerCompanies.isEmpty()) {
                                    // 尽可能多地使用公司来拆分
                                    List<CompanyInvoiceData> toUse = new ArrayList<>();
                                    int usedSum = 0;
                                    for (CompanyInvoiceData c : smallerCompanies) {
                                        if (usedSum + c.getInvoiceQuantity() <= waitQty) {
                                            toUse.add(c);
                                            usedSum += c.getInvoiceQuantity();
                                        }
                                        if (toUse.size() >= 3) break; // 最多拆分成3个
                                    }
                                    
                                    if (!toUse.isEmpty()) {
                                        waitingForMerge.remove(waitNode);
                                        chain.getLogs().add("【部分拆分】" + waitNode.getCompanyName() + "(" + waitQty + ") → " +
                                                toUse.stream().map(c -> c.getCompanyName() + "(" + c.getInvoiceQuantity() + ")").collect(Collectors.joining(" + ")));
                                        
                                        for (CompanyInvoiceData useCompany : toUse) {
                                            ChainNode useNode = createNode(nodeIdSeq[0]++, useCompany, "NORMAL", "SPLIT", waitNode);
                                            chain.getNodes().add(useNode);
                                            chain.getEdges().add(createEdge(waitNode.getNodeId(), useNode.getNodeId(), "SPLIT"));
                                            usedCompanyIds.add(useCompany.getId());
                                            availableCompanies.remove(useCompany);
                                            profitHolder[0] = profitHolder[0].add(safeProfit(useCompany.getProfitRetention()));
                                            nextRoundNodes.add(useNode);
                                        }
                                        
                                        // 剩余票额
                                        int remaining = waitQty - usedSum;
                                        if (remaining > 0) {
                                            chain.getLogs().add("  ⚠ 剩余票额: " + remaining);
                                            ChainNode remainingNode = new ChainNode();
                                            remainingNode.setNodeId(nodeIdSeq[0]++);
                                            remainingNode.setCompanyName("剩余" + remaining);
                                            remainingNode.setRole("NORMAL");
                                            remainingNode.setMatchType("REMAINING");
                                            remainingNode.setInvoiceQuantity(remaining);
                                            remainingNode.setItemCount(0);
                                            remainingNode.setProfitRetention(BigDecimal.ZERO);
                                            remainingNode.setUnitPrice(BigDecimal.ZERO);
                                            remainingNode.setTotalAmount(BigDecimal.ZERO);
                                            chain.getNodes().add(remainingNode);
                                            chain.getEdges().add(createEdge(waitNode.getNodeId(), remainingNode.getNodeId(), "REMAINING"));
                                            unallocatedNodes.add(remainingNode);
                                        }
                                        noProgressCount = 0;
                                    }
                                }
                            }
                        }
                        
                        // 如果还有等待节点且没有进展
                        if (nextRoundNodes.isEmpty() && !waitingForMerge.isEmpty()) {
                            noProgressCount++;
                            if (noProgressCount >= 5) {
                                chain.getLogs().add("⚠ 连续" + noProgressCount + "轮无进展，利润 " + profitHolder[0] + " 未达阈值 " + profitThreshold);
                                break;
                            }
                            chain.getLogs().add("还有 " + waitingForMerge.size() + " 个节点无法处理，继续尝试...(无进展计数:" + noProgressCount + ")");
                            nextRoundNodes.addAll(waitingForMerge);
                            waitingForMerge.clear();
                        }
                    } else if (!availableCompanies.isEmpty()) {
                        // 没有等待合并的节点，但还有可用公司，随机选一个继续
                        noProgressCount++;
                        if (noProgressCount >= 5) {
                            chain.getLogs().add("⚠ 连续" + noProgressCount + "轮无进展，利润 " + profitHolder[0] + " 未达阈值 " + profitThreshold);
                            break;
                        }
                    }
                } else {
                    noProgressCount = 0; // 有进展，重置计数
                }
            }
            
            toSplitNodes = nextRoundNodes;
            cycleNumber++;
        }

        // 连接到过渡公司和结尾公司
        List<ChainNode> finalNodes = new ArrayList<>();
        finalNodes.addAll(toSplitNodes);
        finalNodes.addAll(waitingForMerge);
        finalNodes.addAll(unallocatedNodes);
        
        if (!finalNodes.isEmpty()) {
            connectToTransitionAndEnd(chain, finalNodes, nodeIdSeq[0], companyMap, request);
        }

        if (profitHolder[0].compareTo(profitThreshold) >= 0) {
            chain.setTerminationReason("PROFIT_LIMIT");
        } else {
            chain.setTerminationReason("NO_MORE_COMPANIES");
        }

        chain.setCumulativeProfitRetention(profitHolder[0].setScale(3, RoundingMode.HALF_UP));
        return chain;
    }

    /**
     * 合并阶段：找2-3个公司开票量之和等于下游公司（旧版本，保留兼容）
     */
    private List<ChainNode> performMergePhase(Chain chain, List<ChainNode> leafNodes,
                                              List<CompanyInvoiceData> candidatePool,
                                              Set<Integer> usedCompanyIds,
                                              int[] nodeIdSeq, BigDecimal[] profitHolder,
                                              BigDecimal profitThreshold) {
        return performMergePhaseV2(chain, leafNodes, candidatePool, usedCompanyIds, 
                nodeIdSeq, profitHolder, 0);
    }
    
    /**
     * 合并阶段V2：1-3个叶子节点合并成一个合并节点
     * 所有合并节点的开票量之和 = 初始公司的开票量
     */
    private List<ChainNode> performMergePhaseV2(Chain chain, List<ChainNode> leafNodes,
                                               List<CompanyInvoiceData> candidatePool,
                                               Set<Integer> usedCompanyIds,
                                               int[] nodeIdSeq, BigDecimal[] profitHolder,
                                               Integer initialInvoiceQuantity) {
        List<ChainNode> mergeNodes = new ArrayList<>();
        List<ChainNode> remainingLeaves = new ArrayList<>(leafNodes);
        Random random = new Random();
        
        // 计算所有叶子节点的总开票量
        int totalLeafQuantity = leafNodes.stream().mapToInt(ChainNode::getInvoiceQuantity).sum();
        chain.getLogs().add("叶子节点总开票量: " + totalLeafQuantity + "，目标合并总量: " + initialInvoiceQuantity);
        
        int mergedQuantity = 0;
        int mergeGroupIndex = 1;
        
        while (!remainingLeaves.isEmpty()) {
            // 随机选择1-3个叶子节点进行合并
            int groupSize = Math.min(1 + random.nextInt(3), remainingLeaves.size());
            List<ChainNode> groupToMerge = new ArrayList<>();
            
            for (int i = 0; i < groupSize; i++) {
                groupToMerge.add(remainingLeaves.remove(0));
            }
            
            // 计算这组叶子节点的总开票量
            int groupQuantity = groupToMerge.stream().mapToInt(ChainNode::getInvoiceQuantity).sum();
            
            // 尝试找一个开票量等于这组总量的公司作为合并节点
            List<CompanyInvoiceData> mergeMatches = findEqualMatches(candidatePool, usedCompanyIds, groupQuantity);
            
            if (!mergeMatches.isEmpty()) {
                CompanyInvoiceData mergeCompany = mergeMatches.get(0);
                ChainNode mergeNode = createNode(nodeIdSeq[0]++, mergeCompany, "NORMAL", "MERGE", groupToMerge.get(0));
                chain.getNodes().add(mergeNode);
                usedCompanyIds.add(mergeCompany.getId());
                profitHolder[0] = profitHolder[0].add(safeProfit(mergeCompany.getProfitRetention()));
                
                // 这组叶子节点连接到合并节点
                for (ChainNode leaf : groupToMerge) {
                    chain.getEdges().add(createEdge(leaf.getNodeId(), mergeNode.getNodeId(), "MERGE"));
                }
                
                chain.getLogs().add("合并组" + mergeGroupIndex + ": " + groupToMerge.stream()
                        .map(n -> n.getCompanyName() + "(" + n.getInvoiceQuantity() + ")")
                        .collect(Collectors.joining(" + ")) + " = " + groupQuantity + 
                        " → " + mergeCompany.getCompanyName());
                
                mergeNodes.add(mergeNode);
                mergedQuantity += groupQuantity;
            } else {
                // 无法找到合并公司，这些叶子节点直接作为合并节点
                chain.getLogs().add("合并组" + mergeGroupIndex + ": 无法找到开票量=" + groupQuantity + "的合并公司，" +
                        groupToMerge.size() + "个叶子节点直接转到过渡公司");
                mergeNodes.addAll(groupToMerge);
                mergedQuantity += groupQuantity;
            }
            
            mergeGroupIndex++;
        }
        
        chain.getLogs().add("合并完成: 共" + mergeNodes.size() + "个合并节点，总开票量=" + mergedQuantity);
        
        // 验证合并后的总开票量是否等于初始公司开票量
        if (initialInvoiceQuantity != null && initialInvoiceQuantity > 0) {
            if (mergedQuantity == initialInvoiceQuantity) {
                chain.getLogs().add("✓ 合并节点总开票量(" + mergedQuantity + ") = 初始公司开票量(" + initialInvoiceQuantity + ")");
            } else {
                chain.getLogs().add("⚠ 合并节点总开票量(" + mergedQuantity + ") ≠ 初始公司开票量(" + initialInvoiceQuantity + ")");
            }
        }
        
        return mergeNodes;
    }

    /**
     * 查找拆分组合（只找2-3个公司）- 默认只找精确匹配
     */
    private List<List<CompanyInvoiceData>> findSplitCombos2or3(List<CompanyInvoiceData> pool,
                                                               Set<Integer> usedIds,
                                                               Integer target) {
        return findSplitCombos2or3(pool, usedIds, target, false);
    }
    
    /**
     * 查找拆分组合（只找2-3个公司）
     * @param allowPartial 是否允许部分匹配（初始拆分允许，其他拆分不允许）
     */
    private List<List<CompanyInvoiceData>> findSplitCombos2or3(List<CompanyInvoiceData> pool,
                                                               Set<Integer> usedIds,
                                                               Integer target,
                                                               boolean allowPartial) {
        if (target == null || target <= 0) {
            return Collections.emptyList();
        }

        List<CompanyInvoiceData> available = pool.stream()
                .filter(c -> !usedIds.contains(c.getId()))
                .filter(c -> c.getInvoiceQuantity() != null && c.getInvoiceQuantity() > 0)
                .filter(c -> c.getInvoiceQuantity() < target) // 排除开票量>=目标的公司
                .sorted(Comparator.comparing(CompanyInvoiceData::getInvoiceQuantity).reversed()) // 按开票量降序
                .collect(Collectors.toList());
        
        // 调试日志
        System.out.println("=== findSplitCombos2or3 (allowPartial=" + allowPartial + ") ===");
        System.out.println("目标开票量: " + target);
        System.out.println("可用公司数量: " + available.size());

        List<List<CompanyInvoiceData>> combos = new ArrayList<>();
        int size = available.size();

        // 查找2个公司的精确组合
        for (int i = 0; i < size; i++) {
            CompanyInvoiceData a = available.get(i);
            for (int j = i + 1; j < size; j++) {
                CompanyInvoiceData b = available.get(j);
                if (a.getInvoiceQuantity() + b.getInvoiceQuantity() == target) {
                    combos.add(Arrays.asList(a, b));
                    if (combos.size() >= 5) break;
                }
            }
            if (combos.size() >= 5) break;
        }

        // 查找3个公司的精确组合
        if (combos.isEmpty()) {
            for (int i = 0; i < size; i++) {
                CompanyInvoiceData a = available.get(i);
                for (int j = i + 1; j < size; j++) {
                    CompanyInvoiceData b = available.get(j);
                    int sumTwo = a.getInvoiceQuantity() + b.getInvoiceQuantity();
                    if (sumTwo >= target) continue;
                    
                    for (int k = j + 1; k < size; k++) {
                        CompanyInvoiceData c = available.get(k);
                        if (sumTwo + c.getInvoiceQuantity() == target) {
                            combos.add(Arrays.asList(a, b, c));
                            if (combos.size() >= 5) break;
                        }
                    }
                    if (combos.size() >= 5) break;
                }
                if (combos.size() >= 5) break;
            }
        }
        
        // 只有初始拆分允许部分匹配
        if (combos.isEmpty() && allowPartial && size >= 2) {
            List<CompanyInvoiceData> bestCombo = null;
            int bestSum = 0;
            
            // 尝试2个公司的部分匹配
            for (int i = 0; i < size && i < 20; i++) {
                CompanyInvoiceData a = available.get(i);
                for (int j = i + 1; j < size && j < 20; j++) {
                    CompanyInvoiceData b = available.get(j);
                    int sum = a.getInvoiceQuantity() + b.getInvoiceQuantity();
                    if (sum <= target && sum > bestSum) {
                        bestSum = sum;
                        bestCombo = Arrays.asList(a, b);
                    }
                }
            }
            
            // 尝试3个公司的部分匹配
            for (int i = 0; i < size && i < 15; i++) {
                CompanyInvoiceData a = available.get(i);
                for (int j = i + 1; j < size && j < 15; j++) {
                    CompanyInvoiceData b = available.get(j);
                    int sumTwo = a.getInvoiceQuantity() + b.getInvoiceQuantity();
                    if (sumTwo >= target) continue;
                    
                    for (int k = j + 1; k < size && k < 15; k++) {
                        CompanyInvoiceData c = available.get(k);
                        int sum = sumTwo + c.getInvoiceQuantity();
                        if (sum <= target && sum > bestSum) {
                            bestSum = sum;
                            bestCombo = Arrays.asList(a, b, c);
                        }
                    }
                }
            }
            
            // 只有当部分匹配覆盖了至少50%的目标时才使用
            if (bestCombo != null && bestSum >= target * 0.5) {
                combos.add(bestCombo);
                System.out.println("使用部分匹配: " + bestSum + "/" + target + " (" + (bestSum * 100 / target) + "%)");
            }
        }
        
        System.out.println("找到组合数量: " + combos.size());
        if (!combos.isEmpty()) {
            System.out.println("第一个组合: " + combos.get(0).stream()
                    .map(c -> c.getCompanyName() + "(" + c.getInvoiceQuantity() + ")")
                    .collect(Collectors.joining(" + ")));
        }

        return combos;
    }

    /**
     * 连接到过渡公司和结尾公司
     * 所有无法继续拆分的叶子节点都会汇聚到过渡公司
     */
    private void connectToTransitionAndEnd(Chain chain, List<ChainNode> leafNodes, int nodeIdSeq,
                                          Map<String, CompanyInvoiceData> companyMap,
                                          ChainMatchRequest request) {
        chain.getLogs().add("【汇聚阶段】共 " + leafNodes.size() + " 个叶子节点需要汇聚");
        
        // 过渡公司1
        if (StringUtils.hasText(request.getTransitionCompany1()) && 
                companyMap.containsKey(request.getTransitionCompany1())) {
            CompanyInvoiceData trans1 = companyMap.get(request.getTransitionCompany1());
            ChainNode upstreamNode = leafNodes.isEmpty() ? null : leafNodes.get(0);
            ChainNode trans1Node = createNode(nodeIdSeq++, trans1, "FIREWALL", "FIREWALL", upstreamNode);
            chain.getNodes().add(trans1Node);
            
            // 所有叶子节点连接到过渡公司1
            for (ChainNode leaf : leafNodes) {
                chain.getEdges().add(createEdge(leaf.getNodeId(), trans1Node.getNodeId(), "FIREWALL"));
            }
            
            chain.getLogs().add("所有叶子节点 → 过渡公司1: " + trans1.getCompanyName());
            leafNodes.clear();
            leafNodes.add(trans1Node);
        }

        // 过渡公司2
        if (StringUtils.hasText(request.getTransitionCompany2()) && 
                companyMap.containsKey(request.getTransitionCompany2())) {
            CompanyInvoiceData trans2 = companyMap.get(request.getTransitionCompany2());
            ChainNode upstreamNode = leafNodes.isEmpty() ? null : leafNodes.get(0);
            ChainNode trans2Node = createNode(nodeIdSeq++, trans2, "FIREWALL", "FIREWALL", upstreamNode);
            chain.getNodes().add(trans2Node);
            
            for (ChainNode leaf : leafNodes) {
                chain.getEdges().add(createEdge(leaf.getNodeId(), trans2Node.getNodeId(), "FIREWALL"));
            }
            
            chain.getLogs().add("过渡公司1 → 过渡公司2: " + trans2.getCompanyName());
            leafNodes.clear();
            leafNodes.add(trans2Node);
        }

        // 结尾公司
        if (StringUtils.hasText(request.getEndCompany()) && 
                companyMap.containsKey(request.getEndCompany())) {
            CompanyInvoiceData endCompany = companyMap.get(request.getEndCompany());
            ChainNode upstreamNode = leafNodes.isEmpty() ? null : leafNodes.get(0);
            ChainNode endNode = createNode(nodeIdSeq++, endCompany, "END", "END", upstreamNode);
            chain.getNodes().add(endNode);
            
            for (ChainNode leaf : leafNodes) {
                chain.getEdges().add(createEdge(leaf.getNodeId(), endNode.getNodeId(), "END"));
            }
            
            chain.getLogs().add("最终 → 结尾公司: " + endCompany.getCompanyName());
        }
    }

    /**
     * 创建节点并计算单价和总金额
     */
    private ChainNode createNode(int nodeId, CompanyInvoiceData company, String role, 
                                String matchType, ChainNode upstreamNode) {
        ChainNode node = new ChainNode();
        node.setNodeId(nodeId);
        node.setCompanyId(company.getId());
        node.setCompanyName(company.getCompanyName());
        node.setRole(role);
        node.setMatchType(matchType);
        node.setInvoiceQuantity(defaultInt(company.getInvoiceQuantity()));
        node.setItemCount(defaultInt(company.getItemCount()));
        node.setProfitRetention(safeProfit(company.getProfitRetention()));

        // 计算单价和总金额
        if (upstreamNode == null || "START".equals(role)) {
            // 初始节点：使用数据库中的单价
            node.setUnitPrice(BigDecimal.valueOf(defaultInt(company.getUnitPrice())));
            node.setTotalAmount(calculateTotalAmount(
                    node.getUnitPrice(), 
                    BigDecimal.valueOf(node.getItemCount()), 
                    node.getProfitRetention()));
        } else {
            // 下游节点：根据上游计算
            // 下游总金额 = 上游单价 × 上游件数 × (上游利润留存 + 1)
            BigDecimal downstreamTotalAmount = calculateTotalAmount(
                    upstreamNode.getUnitPrice(),
                    BigDecimal.valueOf(upstreamNode.getItemCount()),
                    upstreamNode.getProfitRetention());
            node.setTotalAmount(downstreamTotalAmount);

            // 下游单价 = 下游总金额 / 下游件数
            BigDecimal downstreamUnitPrice = calculateUnitPrice(
                    downstreamTotalAmount, 
                    BigDecimal.valueOf(node.getItemCount()));
            node.setUnitPrice(downstreamUnitPrice);
        }

        return node;
    }

    /**
     * 计算总金额
     * 公式：总金额 = 单价 × 件数 × (利润留存 + 1)
     * 结果四舍五入为整数
     */
    private BigDecimal calculateTotalAmount(BigDecimal unitPrice, BigDecimal itemCount, BigDecimal profitRetention) {
        BigDecimal base = unitPrice.multiply(itemCount);
        BigDecimal multiplier = profitRetention.add(BigDecimal.ONE);
        return base.multiply(multiplier).setScale(0, RoundingMode.HALF_UP);
    }

    /**
     * 计算单价
     * 公式：单价 = 总金额 / 件数
     * 结果四舍五入为整数
     */
    private BigDecimal calculateUnitPrice(BigDecimal totalAmount, BigDecimal itemCount) {
        if (itemCount.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return totalAmount.divide(itemCount, 0, RoundingMode.HALF_UP);
    }

    /**
     * 创建边
     */
    private ChainEdge createEdge(int fromNodeId, int toNodeId, String matchType) {
        ChainEdge edge = new ChainEdge();
        edge.setFromNodeId(fromNodeId);
        edge.setToNodeId(toNodeId);
        edge.setMatchType(matchType);
        return edge;
    }

    /**
     * 生成组合（从n个元素中选k个的所有组合）
     */
    private List<List<Integer>> getCombinations(int n, int k) {
        List<List<Integer>> result = new ArrayList<>();
        if (k > n || k <= 0) return result;
        
        int[] combo = new int[k];
        for (int i = 0; i < k; i++) {
            combo[i] = i;
        }
        
        while (combo[k - 1] < n) {
            result.add(Arrays.stream(combo).boxed().collect(Collectors.toList()));
            
            int t = k - 1;
            while (t != 0 && combo[t] == n - k + t) {
                t--;
            }
            combo[t]++;
            for (int i = t + 1; i < k; i++) {
                combo[i] = combo[i - 1] + 1;
            }
        }
        
        return result;
    }

    /**
     * 查找等额匹配的公司
     */
    private List<CompanyInvoiceData> findEqualMatches(List<CompanyInvoiceData> pool, 
                                                     Set<Integer> usedIds, 
                                                     Integer targetQuantity) {
        if (targetQuantity == null) {
            return Collections.emptyList();
        }
        
        return pool.stream()
                .filter(c -> !usedIds.contains(c.getId()))
                .filter(c -> targetQuantity.equals(c.getInvoiceQuantity()))
                .collect(Collectors.toList());
    }

    /**
     * 查找拆分匹配的组合
     */
    private List<List<CompanyInvoiceData>> findSplitCombos(List<CompanyInvoiceData> pool,
                                                          Set<Integer> usedIds,
                                                          Integer target) {
        if (target == null || target <= 0) {
            return Collections.emptyList();
        }

        List<CompanyInvoiceData> available = pool.stream()
                .filter(c -> !usedIds.contains(c.getId()))
                .filter(c -> c.getInvoiceQuantity() != null && c.getInvoiceQuantity() > 0)
                .collect(Collectors.toList());

        List<List<CompanyInvoiceData>> combos = new ArrayList<>();
        int size = available.size();

        // 查找1个公司的匹配（等额匹配）
        for (CompanyInvoiceData a : available) {
            if (a.getInvoiceQuantity().equals(target)) {
                combos.add(Collections.singletonList(a));
            }
        }

        // 查找2个公司的组合
        for (int i = 0; i < size; i++) {
            CompanyInvoiceData a = available.get(i);
            for (int j = i + 1; j < size; j++) {
                CompanyInvoiceData b = available.get(j);
                if (a.getInvoiceQuantity() + b.getInvoiceQuantity() == target) {
                    combos.add(Arrays.asList(a, b));
                }
            }
        }

        // 查找3个公司的组合
        for (int i = 0; i < size; i++) {
            CompanyInvoiceData a = available.get(i);
            for (int j = i + 1; j < size; j++) {
                CompanyInvoiceData b = available.get(j);
                int sumTwo = a.getInvoiceQuantity() + b.getInvoiceQuantity();
                if (sumTwo >= target) continue;
                
                for (int k = j + 1; k < size; k++) {
                    CompanyInvoiceData c = available.get(k);
                    if (sumTwo + c.getInvoiceQuantity() == target) {
                        combos.add(Arrays.asList(a, b, c));
                    }
                }
            }
        }

        return combos;
    }

    /**
     * 查找下一个起始公司
     */
    private CompanyInvoiceData findNextStartCompany(List<CompanyInvoiceData> pool, Set<Integer> usedIds) {
        return pool.stream()
                .filter(c -> !usedIds.contains(c.getId()))
                .filter(c -> c.getInvoiceQuantity() != null && c.getInvoiceQuantity() > 0)
                .findFirst()
                .orElse(null);
    }

    /**
     * 获取所有公司
     */
    public List<CompanyInvoiceData> getAllCompanies() {
        return companyInvoiceDataDao.findAll();
    }

    // ========== 辅助方法 ==========

    private void validateRequest(ChainMatchRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("请求不能为空");
        }
        if (!StringUtils.hasText(request.getInitialCompany())) {
            throw new IllegalArgumentException("初始公司不能为空");
        }
        if (!StringUtils.hasText(request.getEndCompany())) {
            throw new IllegalArgumentException("结尾公司不能为空");
        }
    }

    private Map<String, CompanyInvoiceData> buildCompanyMap(List<CompanyInvoiceData> companies) {
        return companies.stream()
                .filter(c -> StringUtils.hasText(c.getCompanyName()))
                .collect(Collectors.toMap(
                        CompanyInvoiceData::getCompanyName,
                        c -> c,
                        (a, b) -> a
                ));
    }

    private void validateSpecialCompanies(ChainMatchRequest request, Map<String, CompanyInvoiceData> companyMap) {
        if (!companyMap.containsKey(request.getInitialCompany())) {
            throw new IllegalArgumentException("初始公司不存在：" + request.getInitialCompany());
        }
        if (!companyMap.containsKey(request.getEndCompany())) {
            throw new IllegalArgumentException("结尾公司不存在：" + request.getEndCompany());
        }
    }

    private Set<String> getExcludedCompanyNames(ChainMatchRequest request) {
        Set<String> excluded = new HashSet<>();
        excluded.add(request.getInitialCompany());
        excluded.add(request.getEndCompany());
        if (StringUtils.hasText(request.getTransitionCompany1())) {
            excluded.add(request.getTransitionCompany1());
        }
        if (StringUtils.hasText(request.getTransitionCompany2())) {
            excluded.add(request.getTransitionCompany2());
        }
        return excluded;
    }

    private List<CompanyInvoiceData> buildCandidatePool(List<CompanyInvoiceData> all, Set<String> excludedNames) {
        return all.stream()
                .filter(c -> !excludedNames.contains(c.getCompanyName()))
                .filter(c -> c.getInvoiceQuantity() != null && c.getInvoiceQuantity() > 0)
                .sorted(Comparator.comparing(CompanyInvoiceData::getInvoiceQuantity).reversed())
                .collect(Collectors.toList());
    }

    /**
     * 构建候选池（排除特殊公司和已使用的公司ID）
     */
    private List<CompanyInvoiceData> buildCandidatePoolWithExcludedIds(
            List<CompanyInvoiceData> all, 
            Set<String> excludedNames,
            List<Integer> excludedIds) {
        Set<Integer> excludedIdSet = new HashSet<>(excludedIds);
        return all.stream()
                .filter(c -> !excludedNames.contains(c.getCompanyName()))
                .filter(c -> !excludedIdSet.contains(c.getId()))
                .filter(c -> c.getInvoiceQuantity() != null && c.getInvoiceQuantity() > 0)
                .sorted(Comparator.comparing(CompanyInvoiceData::getInvoiceQuantity).reversed())
                .collect(Collectors.toList());
    }

    private BigDecimal safeProfit(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private Integer defaultInt(Integer value) {
        return value != null ? value : 0;
    }

    /**
     * 待处理节点
     */
    private static class PendingNode {
        final ChainNode node;
        final Integer invoiceQuantity;
        final ChainNode upstreamNode;

        PendingNode(ChainNode node, Integer invoiceQuantity, ChainNode upstreamNode) {
            this.node = node;
            this.invoiceQuantity = invoiceQuantity;
            this.upstreamNode = upstreamNode;
        }
    }

    /**
     * 导入链条数据到排单计划表
     */
    @Transactional
    public int importChainsToSchedulingPlan(List<Chain> chains) {
        if (chains == null || chains.isEmpty()) {
            return 0;
        }

        int importedCount = 0;
        int chainIndex = 0;

        for (Chain chain : chains) {
            String chainName = "链条" + (char) ('A' + chainIndex);
            chainIndex++;

            List<ChainNode> nodes = chain.getNodes();
            List<ChainEdge> edges = chain.getEdges();

            if (nodes == null || nodes.isEmpty() || edges == null || edges.isEmpty()) {
                continue;
            }

            // 构建节点映射
            Map<Integer, ChainNode> nodeMap = new HashMap<>();
            for (ChainNode node : nodes) {
                nodeMap.put(node.getNodeId(), node);
            }

            // 根据边关系创建排单记录
            for (ChainEdge edge : edges) {
                ChainNode fromNode = nodeMap.get(edge.getFromNodeId());
                ChainNode toNode = nodeMap.get(edge.getToNodeId());

                if (fromNode == null || toNode == null) {
                    continue;
                }

                SchedulingCompany record = new SchedulingCompany();
                record.setServerName("服务器01");
                record.setChainName(chainName);
                record.setMainCompany(fromNode.getCompanyName());
                record.setPartnerCompany(toNode.getCompanyName());
                record.setQuantity(toNode.getItemCount() != null ? toNode.getItemCount() : 0);
                record.setUnitPrice(toNode.getUnitPrice() != null ? toNode.getUnitPrice() : BigDecimal.ZERO);
                record.setTotalPrice(toNode.getTotalAmount() != null ? toNode.getTotalAmount() : BigDecimal.ZERO);
                record.setAmount(toNode.getTotalAmount() != null ? toNode.getTotalAmount() : BigDecimal.ZERO);
                record.setProfit(toNode.getProfitRetention() != null ? toNode.getProfitRetention() : BigDecimal.ZERO);
                record.setBizDate(LocalDate.now());
                record.setCreatedAt(LocalDateTime.now());
                record.setUpdatedAt(LocalDateTime.now());

                schedulingCompanyMapper.insert(record);
                importedCount++;
            }
        }

        return importedCount;
    }
}
