package com.example.ordersystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ordersystem.entity.SchedulingCompany;
import com.example.ordersystem.mapper.SchedulingCompanyMapper;
import com.example.ordersystem.service.CompanyService;
import com.example.ordersystem.service.SchedulingService;
import com.example.ordersystem.vo.CompanyBusinessSummaryVO;
import com.example.ordersystem.vo.CompanyVO;
import com.example.ordersystem.vo.SchedulingRecordVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 排单计划表服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SchedulingServiceImpl implements SchedulingService {

    private final SchedulingCompanyMapper schedulingCompanyMapper;
    private final CompanyService companyService;

    // 预定义的服务器列表
    private static final List<ServerInfo> SERVERS = Arrays.asList(
            new ServerInfo("server01", "服务器01"),
            new ServerInfo("server02", "服务器02")
    );

    // 预定义的链条列表（可根据实际情况扩展）
    private static final Map<String, List<ChainInfo>> CHAINS_BY_SERVER = new HashMap<>();
    
    static {
        // 服务器01的链条
        CHAINS_BY_SERVER.put("server01", Arrays.asList(
                new ChainInfo("chain_a", "链条A"),
                new ChainInfo("chain_b", "链条B")
                // 可以继续添加更多链条
        ));
        
        // 服务器02的链条
        CHAINS_BY_SERVER.put("server02", Arrays.asList(
                new ChainInfo("chain_a", "链条A"),
                new ChainInfo("chain_b", "链条B")
                // 可以继续添加更多链条
        ));
    }

    @Override
    public List<ServerInfo> getServers() {
        // 从数据库动态获取服务器列表
        try {
            List<String> serverNames = schedulingCompanyMapper.selectList(
                    new LambdaQueryWrapper<SchedulingCompany>()
                            .select(SchedulingCompany::getServerName)
                            .groupBy(SchedulingCompany::getServerName)
                            .orderByAsc(SchedulingCompany::getServerName)
            ).stream()
                    .map(SchedulingCompany::getServerName)
                    .filter(Objects::nonNull)
                    .filter(name -> !name.isEmpty())
                    .distinct()
                    .sorted()
                    .collect(Collectors.toList());
            
            // 合并预设的服务器和数据库中的服务器
            Set<String> serverNameSet = new HashSet<>();
            List<ServerInfo> result = new ArrayList<>();
            
            // 添加预设的服务器
            for (ServerInfo server : SERVERS) {
                if (!serverNameSet.contains(server.getName())) {
                    result.add(server);
                    serverNameSet.add(server.getName());
                }
            }
            
            // 添加数据库中的服务器（排除已存在的）
            for (String serverName : serverNames) {
                if (!serverNameSet.contains(serverName)) {
                    // 将服务器名称转换为代码（用于路由）
                    String code = convertServerNameToCode(serverName);
                    result.add(new ServerInfo(code, serverName));
                    serverNameSet.add(serverName);
                }
            }
            
            return result;
        } catch (Exception e) {
            log.error("获取服务器列表失败，使用默认值", e);
            return new ArrayList<>(SERVERS);
        }
    }

    @Override
    public List<ChainInfo> getChains(String serverCode) {
        // 将 serverCode 转换为服务器名称
        String serverName = convertServerCodeToName(serverCode);
        
        try {
            // 从数据库动态获取该服务器下的链条列表
            List<String> chainNames = schedulingCompanyMapper.selectList(
                    new LambdaQueryWrapper<SchedulingCompany>()
                            .eq(SchedulingCompany::getServerName, serverName)
                            .select(SchedulingCompany::getChainName)
                            .groupBy(SchedulingCompany::getChainName)
                            .orderByAsc(SchedulingCompany::getChainName)
            ).stream()
                    .map(SchedulingCompany::getChainName)
                    .filter(Objects::nonNull)
                    .filter(name -> !name.isEmpty())
                    .distinct()
                    .sorted()
                    .collect(Collectors.toList());
            
            // 合并预设的链条和数据库中的链条
            Set<String> chainNameSet = new HashSet<>();
            List<ChainInfo> result = new ArrayList<>();
            
            // 添加预设的链条
            List<ChainInfo> presetChains = CHAINS_BY_SERVER.getOrDefault(serverCode, Collections.emptyList());
            for (ChainInfo chain : presetChains) {
                if (!chainNameSet.contains(chain.getName())) {
                    result.add(chain);
                    chainNameSet.add(chain.getName());
                }
            }
            
            // 添加数据库中的链条（排除已存在的）
            for (String chainName : chainNames) {
                if (!chainNameSet.contains(chainName)) {
                    // 将链条名称转换为代码
                    String code = convertChainNameToCode(chainName);
                    result.add(new ChainInfo(code, chainName));
                    chainNameSet.add(chainName);
                }
            }
            
            return result;
        } catch (Exception e) {
            log.error("获取链条列表失败，使用默认值", e);
            return CHAINS_BY_SERVER.getOrDefault(serverCode, Collections.emptyList());
        }
    }
    
    /**
     * 将服务器名称转换为代码（用于路由）
     */
    private String convertServerNameToCode(String serverName) {
        if ("服务器01".equals(serverName)) {
            return "server01";
        } else if ("服务器02".equals(serverName)) {
            return "server02";
        }
        // 自定义服务器：使用名称的简化版本作为代码
        return "server_" + serverName.replaceAll("[^a-zA-Z0-9\\u4e00-\\u9fa5]", "_").toLowerCase();
    }

    @Override
    public Page<SchedulingRecordVO> getChainRecords(
            String serverCode,
            String chainCode,
            Long page,
            Long pageSize,
            String mainCompany,
            String partnerCompany,
            String category,
            String productName
    ) {
        // 将 serverCode 转换为服务器名称（server01 -> 服务器01）
        String serverName = convertServerCodeToName(serverCode);
        // 将 chainCode 转换为链条名称（chain_a -> 链条A）
        String chainName = convertChainCodeToName(chainCode);
        
        log.debug("查询排单计划表数据: serverName={}, chainName={}, page={}, pageSize={}", 
                serverName, chainName, page, pageSize);
        
        // 构建查询条件
        LambdaQueryWrapper<SchedulingCompany> queryWrapper = new LambdaQueryWrapper<>();
        
        // 服务器和链条筛选
        queryWrapper.eq(SchedulingCompany::getServerName, serverName);
        queryWrapper.eq(SchedulingCompany::getChainName, chainName);
        
        // 上游筛选
        if (StringUtils.hasText(mainCompany)) {
            queryWrapper.like(SchedulingCompany::getMainCompany, mainCompany);
        }
        
        // 下游筛选
        if (StringUtils.hasText(partnerCompany)) {
            queryWrapper.like(SchedulingCompany::getPartnerCompany, partnerCompany);
        }
        
        // 类目筛选
        if (StringUtils.hasText(category)) {
            queryWrapper.eq(SchedulingCompany::getCategory, category);
        }
        
        // 品名筛选
        if (StringUtils.hasText(productName)) {
            queryWrapper.eq(SchedulingCompany::getProductName, productName);
        }
        
        // 按创建时间倒序
        queryWrapper.orderByDesc(SchedulingCompany::getCreatedAt);
        
        // 分页查询
        Page<SchedulingCompany> pageParam = new Page<>(page, pageSize);
        Page<SchedulingCompany> pageResult = schedulingCompanyMapper.selectPage(pageParam, queryWrapper);
        
        // 转换为VO
        List<SchedulingRecordVO> voList = pageResult.getRecords().stream()
                .map(this::companyToVO)
                .collect(Collectors.toList());
        
        Page<SchedulingRecordVO> voPage = new Page<>(page, pageSize, pageResult.getTotal());
        voPage.setRecords(voList);
        
        return voPage;
    }
    
    /**
     * 将服务器代码转换为服务器名称
     */
    private String convertServerCodeToName(String serverCode) {
        if ("server01".equals(serverCode)) {
            return "服务器01";
        } else if ("server02".equals(serverCode)) {
            return "服务器02";
        }
        return serverCode;
    }
    
    /**
     * 将链条代码转换为链条名称
     * 支持动态链条：chain_a -> 链条A, chain_b -> 链条B, chain_c -> 链条C, ...
     */
    private String convertChainCodeToName(String chainCode) {
        if (chainCode == null || chainCode.isEmpty()) {
            return chainCode;
        }
        
        // 处理标准格式：chain_a, chain_b, chain_c, ...
        if (chainCode.startsWith("chain_") && chainCode.length() > 6) {
            String letter = chainCode.substring(6).toUpperCase();
            if (letter.length() == 1 && letter.charAt(0) >= 'A' && letter.charAt(0) <= 'Z') {
                return "链条" + letter;
            }
        }
        
        // 处理链条名称格式：链条A, 链条B, 链条C, ...
        if (chainCode.startsWith("链条") && chainCode.length() > 2) {
            return chainCode; // 已经是名称格式，直接返回
        }
        
        // 兼容旧格式
        if ("chain_a".equals(chainCode)) {
            return "链条A";
        } else if ("chain_b".equals(chainCode)) {
            return "链条B";
        }
        
        return chainCode;
    }
    
    /**
     * 将链条名称转换为链条代码
     * 支持动态链条：链条A -> chain_a, 链条B -> chain_b, 链条C -> chain_c, ...
     */
    private String convertChainNameToCode(String chainName) {
        if (chainName == null || chainName.isEmpty()) {
            return chainName;
        }
        
        // 处理标准格式：链条A, 链条B, 链条C, ...
        if (chainName.startsWith("链条") && chainName.length() > 2) {
            String letter = chainName.substring(2);
            if (letter.length() == 1 && letter.charAt(0) >= 'A' && letter.charAt(0) <= 'Z') {
                return "chain_" + letter.toLowerCase();
            }
        }
        
        // 处理链条代码格式：chain_a, chain_b, chain_c, ...
        if (chainName.startsWith("chain_") && chainName.length() > 6) {
            return chainName; // 已经是代码格式，直接返回
        }
        
        // 兼容旧格式
        if ("链条A".equals(chainName)) {
            return "chain_a";
        } else if ("链条B".equals(chainName)) {
            return "chain_b";
        }
        
        return chainName;
    }
    
    /**
     * SchedulingCompany 转 SchedulingRecordVO
     */
    private SchedulingRecordVO companyToVO(SchedulingCompany company) {
        SchedulingRecordVO vo = new SchedulingRecordVO();
        BeanUtils.copyProperties(company, vo);
        // remainingAmount 已经在保存时计算并存储，直接使用
        return vo;
    }

    @Override
    public CompanyBusinessSummaryVO searchCompany(String serverCode, String chainCode, String keyword) {
        // 将 serverCode 转换为服务器名称
        String serverName = convertServerCodeToName(serverCode);
        // 将 chainCode 转换为链条名称
        String chainName = convertChainCodeToName(chainCode);
        
        log.debug("搜索公司业务: serverName={}, chainName={}, keyword={}", serverName, chainName, keyword);
        
        // 构建查询条件
        LambdaQueryWrapper<SchedulingCompany> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SchedulingCompany::getServerName, serverName);
        queryWrapper.eq(SchedulingCompany::getChainName, chainName);
        queryWrapper.and(wrapper -> wrapper
                .like(SchedulingCompany::getMainCompany, keyword)
                .or()
                .like(SchedulingCompany::getPartnerCompany, keyword)
        );
        queryWrapper.orderByDesc(SchedulingCompany::getCreatedAt);
        
        // 查询数据
        List<SchedulingCompany> records = schedulingCompanyMapper.selectList(queryWrapper);
        
        if (records.isEmpty()) {
            return createEmptySummary(keyword);
        }
        
        // 构建汇总信息
        CompanyBusinessSummaryVO.BasicInfo basicInfo = new CompanyBusinessSummaryVO.BasicInfo();
        basicInfo.setCompanyName(keyword);
        basicInfo.setTotalQuantity(records.stream()
                .mapToInt(record -> record.getQuantity() != null ? record.getQuantity() : 0)
                .sum());
        basicInfo.setTotalProfit(records.stream()
                .map(SchedulingCompany::getProfit)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        basicInfo.setTotalAmount(records.stream()
                .map(SchedulingCompany::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        basicInfo.setRecordCount(records.size());
        basicInfo.setServerCount(1);
        basicInfo.setChainCount(1);
        
        // 构建业务记录列表
        List<CompanyBusinessSummaryVO.BusinessRecord> businessRecords = records.stream()
                .map(record -> {
                    CompanyBusinessSummaryVO.BusinessRecord br = new CompanyBusinessSummaryVO.BusinessRecord();
                    br.setId(record.getId());
                    br.setServerName(record.getServerName());
                    br.setChainName(record.getChainName());
                    
                    // 判断角色
                    if (record.getMainCompany() != null && record.getMainCompany().contains(keyword)) {
                        br.setRole("上游");
                    } else {
                        br.setRole("下游");
                    }
                    
                    br.setMainCompany(record.getMainCompany());
                    br.setPartnerCompany(record.getPartnerCompany());
                    br.setQuantity(record.getQuantity());
                    br.setUnitPrice(record.getUnitPrice());
                    br.setTotalPrice(record.getTotalPrice());
                    br.setAmount(record.getAmount());
                    br.setProfit(record.getProfit());
                    br.setCategory(record.getCategory());
                    br.setProductName(record.getProductName());  // 设置品名
                    br.setProductModel(record.getProductModel());  // 设置产品型号
                    br.setRemark(record.getRemark());
                    br.setBizDate(record.getBizDate() != null ? record.getBizDate().toString() : null);
                    
                    return br;
                })
                .collect(Collectors.toList());
        
        CompanyBusinessSummaryVO summary = new CompanyBusinessSummaryVO();
        summary.setBasicInfo(basicInfo);
        summary.setRecords(businessRecords);
        
        return summary;
    }

    @Override
    public List<String> getCategories(String serverCode, String chainCode) {
        // 将 serverCode 转换为服务器名称
        String serverName = convertServerCodeToName(serverCode);
        // 将 chainCode 转换为链条名称
        String chainName = convertChainCodeToName(chainCode);
        
        // 构建查询条件
        LambdaQueryWrapper<SchedulingCompany> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SchedulingCompany::getServerName, serverName);
        queryWrapper.eq(SchedulingCompany::getChainName, chainName);
        queryWrapper.select(SchedulingCompany::getCategory);
        queryWrapper.isNotNull(SchedulingCompany::getCategory);
        queryWrapper.ne(SchedulingCompany::getCategory, "");
        queryWrapper.groupBy(SchedulingCompany::getCategory);
        queryWrapper.orderByAsc(SchedulingCompany::getCategory);
        
        // 查询并去重
        List<SchedulingCompany> records = schedulingCompanyMapper.selectList(queryWrapper);
        return records.stream()
                .map(SchedulingCompany::getCategory)
                .filter(Objects::nonNull)
                .filter(cat -> !cat.isEmpty())
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    @Override
    public List<SchedulingRecordVO> getMainCompanyAllRecords(String mainCompany) {
        log.debug("查询上游所有业务记录: mainCompany={}", mainCompany);
        
        // 构建查询条件 - 查询该上游的所有记录（跨服务器和链条）
        LambdaQueryWrapper<SchedulingCompany> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SchedulingCompany::getMainCompany, mainCompany);
        queryWrapper.orderByDesc(SchedulingCompany::getCreatedAt);
        
        // 查询所有数据
        List<SchedulingCompany> records = schedulingCompanyMapper.selectList(queryWrapper);
        
        // 转换为VO
        return records.stream()
                .map(this::companyToVO)
                .collect(Collectors.toList());
    }

    @Override
    public List<SchedulingRecordVO> getPartnerCompanyAllRecords(String partnerCompany) {
        log.debug("查询下游所有业务记录: partnerCompany={}", partnerCompany);
        
        // 构建查询条件 - 查询该下游作为下游方的所有记录（跨服务器和链条）
        LambdaQueryWrapper<SchedulingCompany> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SchedulingCompany::getPartnerCompany, partnerCompany);
        queryWrapper.orderByDesc(SchedulingCompany::getCreatedAt);
        
        // 查询所有数据
        List<SchedulingCompany> records = schedulingCompanyMapper.selectList(queryWrapper);
        
        // 转换为VO
        return records.stream()
                .map(this::companyToVO)
                .collect(Collectors.toList());
    }

    @Override
    public List<SchedulingRecordVO> getCompanyAllRecords(String companyName) {
        log.debug("查询公司所有业务记录: companyName={}", companyName);
        
        // 构建查询条件 - 查询该公司作为上游或下游的所有记录（跨服务器和链条）
        LambdaQueryWrapper<SchedulingCompany> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.and(wrapper -> wrapper
                .eq(SchedulingCompany::getMainCompany, companyName)
                .or()
                .eq(SchedulingCompany::getPartnerCompany, companyName)
        );
        queryWrapper.orderByDesc(SchedulingCompany::getCreatedAt);
        
        // 查询所有数据
        List<SchedulingCompany> records = schedulingCompanyMapper.selectList(queryWrapper);
        
        // 转换为VO
        return records.stream()
                .map(this::companyToVO)
                .collect(Collectors.toList());
    }

    /**
     * 创建空的汇总信息
     */
    private CompanyBusinessSummaryVO createEmptySummary(String companyName) {
        CompanyBusinessSummaryVO.BasicInfo basicInfo = new CompanyBusinessSummaryVO.BasicInfo();
        basicInfo.setCompanyName(companyName);
        basicInfo.setTotalQuantity(0);
        basicInfo.setTotalProfit(BigDecimal.ZERO);
        basicInfo.setTotalAmount(BigDecimal.ZERO);
        basicInfo.setRecordCount(0);
        basicInfo.setServerCount(0);
        basicInfo.setChainCount(0);
        
        CompanyBusinessSummaryVO summary = new CompanyBusinessSummaryVO();
        summary.setBasicInfo(basicInfo);
        summary.setRecords(Collections.emptyList());
        
        return summary;
    }

    @Override
    public SchedulingRecordVO createChainRecord(String serverCode, String chainCode, SchedulingRecordVO record) {
        String serverName = convertServerCodeToName(serverCode);
        String chainName = convertChainCodeToName(chainCode);
        
        SchedulingCompany company = new SchedulingCompany();
        company.setServerName(serverName);
        company.setChainName(chainName);
        company.setMainCompany(record.getMainCompany());
        company.setPartnerCompany(record.getPartnerCompany());
        company.setQuantity(record.getQuantity() != null ? record.getQuantity() : 1);
        company.setUnitPrice(record.getUnitPrice());
        company.setTotalPrice(record.getTotalPrice());
        company.setAmount(record.getAmount());
        company.setProfit(record.getProfit() != null ? record.getProfit() : BigDecimal.ZERO);
        company.setCategory(record.getCategory());
        company.setProductName(record.getProductName());  // 设置品名
        company.setProductModel(record.getProductModel());  // 设置产品型号
        company.setRemark(record.getRemark());
        company.setBizDate(record.getBizDate());
        
        // 计算剩余开票量（上游给下游的金额 - 下游继续往下排的金额总和）
        BigDecimal amount = record.getAmount() != null ? record.getAmount() : 
                           (record.getTotalPrice() != null ? record.getTotalPrice() : BigDecimal.ZERO);
        BigDecimal remainingAmount = calculateRemainingAmount(record.getMainCompany(), record.getPartnerCompany(), amount);
        company.setRemainingAmount(remainingAmount);
        
        company.setCreatedAt(java.time.LocalDateTime.now());
        company.setUpdatedAt(java.time.LocalDateTime.now());
        
        schedulingCompanyMapper.insert(company);
        
        // 插入新记录后，需要更新所有以该下游公司为上游的记录，重新计算它们的剩余票数
        updateRelatedRemainingAmounts(record.getPartnerCompany());
        
        return companyToVO(company);
    }

    @Override
    public SchedulingRecordVO updateChainRecord(String serverCode, String chainCode, Long recordId, SchedulingRecordVO record) {
        String serverName = convertServerCodeToName(serverCode);
        String chainName = convertChainCodeToName(chainCode);
        
        SchedulingCompany existing = schedulingCompanyMapper.selectById(recordId);
        if (existing == null) {
            throw new RuntimeException("业务记录不存在");
        }
        
        // 验证服务器和链条是否匹配
        if (!serverName.equals(existing.getServerName()) || !chainName.equals(existing.getChainName())) {
            throw new RuntimeException("服务器或链条不匹配");
        }
        
        existing.setMainCompany(record.getMainCompany());
        existing.setPartnerCompany(record.getPartnerCompany());
        existing.setQuantity(record.getQuantity() != null ? record.getQuantity() : existing.getQuantity());
        existing.setUnitPrice(record.getUnitPrice());
        existing.setTotalPrice(record.getTotalPrice());
        existing.setAmount(record.getAmount());
        if (record.getProfit() != null) {
            existing.setProfit(record.getProfit());
        }
        existing.setCategory(record.getCategory());
        existing.setProductName(record.getProductName());  // 设置品名
        existing.setProductModel(record.getProductModel());  // 设置产品型号
        existing.setRemark(record.getRemark());
        if (record.getBizDate() != null) {
            existing.setBizDate(record.getBizDate());
        }
        
        // 计算剩余开票量（上游给下游的金额 - 下游继续往下排的金额总和）
        BigDecimal amount = record.getAmount() != null ? record.getAmount() : 
                           (record.getTotalPrice() != null ? record.getTotalPrice() : 
                           (existing.getAmount() != null ? existing.getAmount() : BigDecimal.ZERO));
        BigDecimal remainingAmount = calculateRemainingAmount(record.getMainCompany(), record.getPartnerCompany(), amount);
        existing.setRemainingAmount(remainingAmount);
        
        existing.setUpdatedAt(java.time.LocalDateTime.now());
        
        schedulingCompanyMapper.updateById(existing);
        
        // 更新记录后，需要更新所有以该下游公司为上游的记录，重新计算它们的剩余票数
        updateRelatedRemainingAmounts(record.getPartnerCompany());
        
        return companyToVO(existing);
    }
    
    /**
     * 更新相关记录的剩余票数
     * 当某个公司作为下游收到票数后，需要更新所有以该公司为上游的记录的剩余票数
     * 
     * @param companyName 公司名称（作为下游收到票数的公司）
     */
    private void updateRelatedRemainingAmounts(String companyName) {
        if (companyName == null || companyName.trim().isEmpty()) {
            return;
        }
        
        try {
            // 查询所有以该公司为上游的记录（即该公司作为上游给其他公司的记录）
            LambdaQueryWrapper<SchedulingCompany> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(SchedulingCompany::getMainCompany, companyName);
            
            List<SchedulingCompany> upstreamRecords = schedulingCompanyMapper.selectList(queryWrapper);
            
            // 查询该公司作为上游时，给其他公司的总金额
            BigDecimal totalGivenAmount = BigDecimal.ZERO;
            for (SchedulingCompany record : upstreamRecords) {
                if (record.getAmount() != null) {
                    totalGivenAmount = totalGivenAmount.add(record.getAmount());
                } else if (record.getTotalPrice() != null) {
                    totalGivenAmount = totalGivenAmount.add(record.getTotalPrice());
                }
            }
            
            // 查询所有以该公司为下游的记录（即其他公司给该公司的记录）
            LambdaQueryWrapper<SchedulingCompany> downstreamQueryWrapper = new LambdaQueryWrapper<>();
            downstreamQueryWrapper.eq(SchedulingCompany::getPartnerCompany, companyName);
            
            List<SchedulingCompany> downstreamRecords = schedulingCompanyMapper.selectList(downstreamQueryWrapper);
            
            // 更新所有以该公司为下游的记录的剩余票数
            for (SchedulingCompany record : downstreamRecords) {
                BigDecimal givenAmount = record.getAmount() != null ? record.getAmount() : 
                                        (record.getTotalPrice() != null ? record.getTotalPrice() : BigDecimal.ZERO);
                
                // 计算剩余票数 = 上游给该公司的金额 - 该公司作为上游时给其他公司的总金额
                BigDecimal remainingAmount = givenAmount.subtract(totalGivenAmount);
                if (remainingAmount.compareTo(BigDecimal.ZERO) < 0) {
                    remainingAmount = BigDecimal.ZERO;
                }
                
                record.setRemainingAmount(remainingAmount);
                record.setUpdatedAt(java.time.LocalDateTime.now());
                schedulingCompanyMapper.updateById(record);
            }
        } catch (Exception e) {
            log.warn("更新相关记录的剩余票数失败: companyName={}, error={}", companyName, e.getMessage());
        }
    }
    
    /**
     * 计算剩余开票量
     * 逻辑：剩余票数 = 上游公司给下游公司的金额 - 下游公司作为上游时给其他公司的金额总和
     * 例如：A给B 360票，B作为上游给其他公司总共200票，则这条记录的剩余票数 = 360 - 200 = 160
     * 
     * @param mainCompany 上游公司名称
     * @param partnerCompany 下游公司名称
     * @param amount 上游公司给下游公司的金额
     * @return 剩余开票量
     */
    private BigDecimal calculateRemainingAmount(String mainCompany, String partnerCompany, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        
        try {
            // 查询下游公司作为上游时，给其他公司的金额总和
            LambdaQueryWrapper<SchedulingCompany> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(SchedulingCompany::getMainCompany, partnerCompany)
                       .select(SchedulingCompany::getAmount);
            
            List<SchedulingCompany> downstreamRecords = schedulingCompanyMapper.selectList(queryWrapper);
            
            // 计算下游公司作为上游时给出的总金额
            BigDecimal totalGivenAmount = BigDecimal.ZERO;
            for (SchedulingCompany record : downstreamRecords) {
                if (record.getAmount() != null) {
                    totalGivenAmount = totalGivenAmount.add(record.getAmount());
                }
            }
            
            // 剩余票数 = 上游给下游的金额 - 下游继续往下排的金额总和
            BigDecimal remaining = amount.subtract(totalGivenAmount);
            
            // 确保不为负数（如果为负数，返回0）
            if (remaining.compareTo(BigDecimal.ZERO) < 0) {
                return BigDecimal.ZERO;
            }
            
            return remaining;
        } catch (Exception e) {
            log.warn("计算剩余开票量失败: mainCompany={}, partnerCompany={}, amount={}, error={}", 
                    mainCompany, partnerCompany, amount, e.getMessage());
            // 如果计算失败，返回上游给下游的金额（假设下游还没有往下排）
            return amount;
        }
    }

    @Override
    public void deleteChainRecord(String serverCode, String chainCode, Long recordId) {
        String serverName = convertServerCodeToName(serverCode);
        String chainName = convertChainCodeToName(chainCode);
        
        SchedulingCompany existing = schedulingCompanyMapper.selectById(recordId);
        if (existing == null) {
            throw new RuntimeException("业务记录不存在");
        }
        
        // 验证服务器和链条是否匹配
        if (!serverName.equals(existing.getServerName()) || !chainName.equals(existing.getChainName())) {
            throw new RuntimeException("服务器或链条不匹配");
        }
        
        schedulingCompanyMapper.deleteById(recordId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateProductModelByProductName(String productName, String productModel) {
        log.info("批量更新产品型号: productName={}, productModel={}", productName, productModel);
        
        // 构建更新条件：所有品名匹配的记录
        LambdaQueryWrapper<SchedulingCompany> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SchedulingCompany::getProductName, productName);
        
        // 查询符合条件的记录数
        Long count = schedulingCompanyMapper.selectCount(queryWrapper);
        log.info("找到 {} 条品名为 {} 的记录", count, productName);
        
        if (count == 0) {
            log.warn("未找到品名为 {} 的记录", productName);
            return 0;
        }
        
        // 批量更新
        SchedulingCompany updateEntity = new SchedulingCompany();
        updateEntity.setProductModel(productModel);
        updateEntity.setUpdatedAt(java.time.LocalDateTime.now());
        
        int updateCount = schedulingCompanyMapper.update(updateEntity, queryWrapper);
        log.info("成功更新 {} 条记录的产品型号为: {}", updateCount, productModel);
        
        return updateCount;
    }
}
