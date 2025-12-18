package com.example.ordersystem.service;

import com.example.ordersystem.dao.CompanyInvoiceDataDao;
import com.example.ordersystem.dto.AutoAssignModels.AutoAssignRequest;
import com.example.ordersystem.dto.AutoAssignModels.AutoAssignResponse;
import com.example.ordersystem.dto.AutoAssignModels.ChainResult;
import com.example.ordersystem.dto.AutoAssignModels.EdgeResult;
import com.example.ordersystem.dto.AutoAssignModels.NodeResult;
import com.example.ordersystem.entity.CompanyInvoiceData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 自动排单核心服务
 */
@Service
public class AutoAssignService {

    private static final BigDecimal DEFAULT_PROFIT_THRESHOLD = new BigDecimal("0.2");
    private static final int MAX_EQUAL_ROUNDS = 3;
    private static final int MAX_SPLIT_ROUNDS = 5;

    @Autowired
    private CompanyInvoiceDataDao companyInvoiceDataDao;

    public AutoAssignResponse autoAssign(AutoAssignRequest request) {
        validateRequest(request);

        List<CompanyInvoiceData> allCompanies = companyInvoiceDataDao.findAll();
        Map<String, CompanyInvoiceData> companyMap = buildCompanyMap(allCompanies);
        validateCompaniesExist(request, companyMap);

        Set<Integer> excludedIds = collectExcludedIds(request, companyMap);
        Set<String> excludedNames = collectExcludedNames(request);
        List<CompanyInvoiceData> candidatePoolAll = buildCandidatePool(allCompanies, excludedIds, excludedNames);
        Set<Integer> globalUsed = new HashSet<>();

        AutoAssignResponse response = new AutoAssignResponse();

        int remainingQuota = defaultInt(request.getStartInvoiceQuantity());
        int idx = 0;
        while (remainingQuota > 0 && idx < candidatePoolAll.size()) {
            CompanyInvoiceData first = candidatePoolAll.get(idx++);
            if (first.getId() == null || globalUsed.contains(first.getId())) {
                continue;
            }
            int firstQty = Math.min(remainingQuota, defaultInt(first.getInvoiceQuantity()));
            if (firstQty <= 0) {
                continue;
            }
            ChainBuildResult result = buildChain(request, companyMap, candidatePoolAll, globalUsed, first, firstQty);
            response.getChains().add(result.chain);
            globalUsed.addAll(result.usedCandidateIds);
            remainingQuota -= firstQty;
        }

        // 若候选公司耗尽但仍有剩余额度，直接送防火墙链路
        if (remainingQuota > 0) {
            ChainResult tailChain = new ChainResult();
            int nodeIdSeq = 1;
            NodeResult dummyStart = buildNode(nodeIdSeq++, new CompanyInvoiceData(), "START", "START", remainingQuota, BigDecimal.ZERO);
            tailChain.getNodes().add(dummyStart);
            FirewallAppendResult fw = appendFirewallPathWithQty(request, companyMap, tailChain, dummyStart, nodeIdSeq, remainingQuota);
            tailChain.setTerminationReason("NO_COMPANY");
            tailChain.setCumulativeProfitRetention(fw.addedProfit.setScale(3, RoundingMode.HALF_UP));
            response.getChains().add(tailChain);
        }

        return response;
    }


    public void performAutoMatch(){



    }

    private ChainBuildResult buildChain(AutoAssignRequest request,
                                        Map<String, CompanyInvoiceData> companyMap,
                                        List<CompanyInvoiceData> candidatePool,
                                        Set<Integer> globalUsed,
                                        CompanyInvoiceData firstCompany,
                                        int firstQuantity) {

        Random random = request.getSeed() == null ? new Random() : new Random(request.getSeed());
        BigDecimal profitThreshold = request.getProfitThreshold() != null
                ? request.getProfitThreshold()
                : DEFAULT_PROFIT_THRESHOLD;

        ChainResult chain = new ChainResult();
        int nodeIdSeq = 1;

        NodeResult firstNode = buildNode(nodeIdSeq++, firstCompany, "NORMAL", "START", firstQuantity, safeProfit(firstCompany.getProfitRetention()));
        chain.getNodes().add(firstNode);

        Set<Integer> usedCompanyIds = new HashSet<>(globalUsed);
        usedCompanyIds.add(firstCompany.getId());
        Set<Integer> usedCandidateThisChain = new HashSet<>();
        usedCandidateThisChain.add(firstCompany.getId());

        Deque<PendingNode> queue = new ArrayDeque<>();
        queue.add(new PendingNode(firstNode, firstNode.getInvoiceQuantity()));

        int equalRoundsUsed = 0;
        int splitRoundsUsed = 0;
        BigDecimal cumulativeProfit = safeProfit(firstNode.getProfitRetention());
        chain.getLogs().add("链条开始，首节点：" + firstCompany.getCompanyName() + "，开票量：" + firstNode.getInvoiceQuantity());

        NodeResult lastNode = firstNode;

        while (!queue.isEmpty()) {
            PendingNode current = queue.poll();
            lastNode = current.node;

            if (cumulativeProfit.compareTo(profitThreshold) >= 0) {
                chain.getLogs().add("累计利润留存达到阈值，终止链条");
                chain.setTerminationReason("PROFIT_LIMIT");
                break;
            }

            MatchOutcome equalOutcome = equalRoundsUsed < MAX_EQUAL_ROUNDS
                    ? pickEqualMatch(candidatePool, usedCompanyIds, current.invoiceQuantity, random)
                    : null;

            if (equalOutcome != null) {
                equalRoundsUsed++;
                for (CompanyInvoiceData data : equalOutcome.companies) {
                    NodeResult nextNode = buildNode(nodeIdSeq++, data, "NORMAL", "EQUAL", data.getInvoiceQuantity(), null);
                    usedCompanyIds.add(data.getId());
                    usedCandidateThisChain.add(data.getId());
                    cumulativeProfit = cumulativeProfit.add(safeProfit(data.getProfitRetention()));
                    chain.getNodes().add(nextNode);
                    chain.getEdges().add(buildEdge(current.node.getNodeId(), nextNode.getNodeId(), "EQUAL"));
                    queue.add(new PendingNode(nextNode, nextNode.getInvoiceQuantity()));
                    chain.getLogs().add("等额匹配：" + data.getCompanyName() + "，开票量=" + data.getInvoiceQuantity());
                }
                continue;
            }

            MatchOutcome splitOutcome = splitRoundsUsed < MAX_SPLIT_ROUNDS
                    ? pickSplitMatch(candidatePool, usedCompanyIds, current.invoiceQuantity, random)
                    : null;

            if (splitOutcome != null) {
                splitRoundsUsed++;
                for (CompanyInvoiceData data : splitOutcome.companies) {
                    NodeResult nextNode = buildNode(nodeIdSeq++, data, "NORMAL", "SPLIT", data.getInvoiceQuantity(), null);
                    usedCompanyIds.add(data.getId());
                    usedCandidateThisChain.add(data.getId());
                    cumulativeProfit = cumulativeProfit.add(safeProfit(data.getProfitRetention()));
                    chain.getNodes().add(nextNode);
                    chain.getEdges().add(buildEdge(current.node.getNodeId(), nextNode.getNodeId(), "SPLIT"));
                    queue.add(new PendingNode(nextNode, nextNode.getInvoiceQuantity()));
                }
                chain.getLogs().add("拆分匹配：" + splitOutcome.describe());
                continue;
            }

            // 無匹配：將當前票量送防火牆鏈路並終止本鏈
            FirewallAppendResult fwResult = appendFirewallPathWithQty(request, companyMap, chain, current.node, nodeIdSeq, current.invoiceQuantity);
            cumulativeProfit = cumulativeProfit.add(fwResult.addedProfit);
            nodeIdSeq = fwResult.nextNodeIdSeq;
            chain.getLogs().add("无匹配，直接送防火墙链路");
            chain.setTerminationReason("NO_MATCH");
            break;
        }

        if ("PROFIT_LIMIT".equals(chain.getTerminationReason())) {
            FirewallAppendResult appendResult = appendFirewallPath(request, companyMap, chain, lastNode, nodeIdSeq);
            cumulativeProfit = cumulativeProfit.add(appendResult.addedProfit);
            nodeIdSeq = appendResult.nextNodeIdSeq;
        }

        if (chain.getTerminationReason() == null) {
            chain.setTerminationReason("COMPLETED");
        }

        chain.setEqualRoundsUsed(equalRoundsUsed);
        chain.setSplitRoundsUsed(splitRoundsUsed);
        chain.setCumulativeProfitRetention(cumulativeProfit.setScale(3, RoundingMode.HALF_UP));

        ChainBuildResult result = new ChainBuildResult();
        result.chain = chain;
        result.usedCandidateIds = usedCandidateThisChain;
        return result;
    }

    private void validateRequest(AutoAssignRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("请求体不能为空");
        }
        if (!StringUtils.hasText(request.getStartCompany()) || !StringUtils.hasText(request.getEndCompany())) {
            throw new IllegalArgumentException("起始公司与结尾公司必填");
        }
    }

    private Map<String, CompanyInvoiceData> buildCompanyMap(List<CompanyInvoiceData> list) {
        return list.stream()
                .filter(item -> StringUtils.hasText(item.getCompanyName()))
                .collect(Collectors.toMap(CompanyInvoiceData::getCompanyName, item -> item, (a, b) -> a));
    }

    private void validateCompaniesExist(AutoAssignRequest request, Map<String, CompanyInvoiceData> companyMap) {
        List<String> names = List.of(request.getStartCompany(), request.getEndCompany(),
                request.getFirewallCompany1(), request.getFirewallCompany2());
        for (String name : names) {
            if (StringUtils.hasText(name) && !companyMap.containsKey(name)) {
                throw new IllegalArgumentException("公司不存在：" + name);
            }
        }
    }

    private Set<Integer> collectExcludedIds(AutoAssignRequest request, Map<String, CompanyInvoiceData> companyMap) {
        Set<Integer> excluded = new HashSet<>();
        addIfPresent(excluded, companyMap.get(request.getStartCompany()));
        addIfPresent(excluded, companyMap.get(request.getEndCompany()));
        addIfPresent(excluded, companyMap.get(request.getFirewallCompany1()));
        addIfPresent(excluded, companyMap.get(request.getFirewallCompany2()));
        return excluded;
    }

    private Set<String> collectExcludedNames(AutoAssignRequest request) {
        Set<String> names = new HashSet<>();
        if (StringUtils.hasText(request.getStartCompany())) {
            names.add(request.getStartCompany());
        }
        if (StringUtils.hasText(request.getEndCompany())) {
            names.add(request.getEndCompany());
        }
        if (StringUtils.hasText(request.getFirewallCompany1())) {
            names.add(request.getFirewallCompany1());
        }
        if (StringUtils.hasText(request.getFirewallCompany2())) {
            names.add(request.getFirewallCompany2());
        }
        return names;
    }

    private void addIfPresent(Set<Integer> set, CompanyInvoiceData data) {
        if (data != null && data.getId() != null) {
            set.add(data.getId());
        }
    }

    private List<CompanyInvoiceData> buildCandidatePool(List<CompanyInvoiceData> all, Set<Integer> excludedIds, Set<String> excludedNames) {
        return all.stream()
                .filter(item -> {
                    boolean idExcluded = item.getId() != null && excludedIds.contains(item.getId());
                    boolean nameExcluded = StringUtils.hasText(item.getCompanyName()) && excludedNames.contains(item.getCompanyName());
                    return !idExcluded && !nameExcluded;
                })
                .sorted(Comparator.comparing(CompanyInvoiceData::getInvoiceQuantity, Comparator.nullsLast(Integer::compareTo)))
                .collect(Collectors.toList());
    }

    private NodeResult buildStartNode(int nodeId, AutoAssignRequest request, CompanyInvoiceData data) {
        Integer quantity = request.getStartInvoiceQuantity() != null
                ? request.getStartInvoiceQuantity()
                : defaultInt(data.getInvoiceQuantity());
        Integer unitPrice = request.getStartUnitPrice() != null ? request.getStartUnitPrice() : defaultInt(data.getUnitPrice());
        Integer itemCount = request.getStartItemCount() != null ? request.getStartItemCount() : defaultInt(data.getItemCount());
        BigDecimal profit = request.getStartProfitRetention() != null
                ? request.getStartProfitRetention()
                : safeProfit(data.getProfitRetention());
        NodeResult node = buildNode(nodeId, data, "START", "START", quantity, profit);
        node.setUnitPrice(unitPrice);
        node.setItemCount(itemCount);
        node.setTotalAmount(calcTotalAmount(unitPrice, itemCount, profit));
        return node;
    }

    private NodeResult buildNode(int nodeId, CompanyInvoiceData data, String role, String matchType, Integer invoiceQuantity,
                                 BigDecimal overrideProfitRetention) {
        NodeResult node = new NodeResult();
        node.setNodeId(nodeId);
        node.setCompanyId(data.getId());
        node.setCompanyName(data.getCompanyName());
        node.setRole(role);
        node.setMatchType(matchType);
        node.setInvoiceQuantity(defaultInt(invoiceQuantity));
        node.setProfitRetention(overrideProfitRetention != null ? overrideProfitRetention : safeProfit(data.getProfitRetention()));
        node.setUnitPrice(defaultInt(data.getUnitPrice()));
        node.setItemCount(defaultInt(data.getItemCount()));
        node.setTotalAmount(calcTotalAmount(node.getUnitPrice(), node.getItemCount(), node.getProfitRetention()));
        return node;
    }

    private EdgeResult buildEdge(int fromId, int toId, String matchType) {
        EdgeResult edge = new EdgeResult();
        edge.setFromNodeId(fromId);
        edge.setToNodeId(toId);
        edge.setMatchType(matchType);
        return edge;
    }

    private MatchOutcome pickEqualMatch(List<CompanyInvoiceData> pool, Set<Integer> usedIds, Integer targetQuantity, Random random) {
        if (targetQuantity == null) {
            return null;
        }
        List<CompanyInvoiceData> candidates = pool.stream()
                .filter(item -> !usedIds.contains(item.getId()))
                .filter(item -> targetQuantity.equals(item.getInvoiceQuantity()))
                .collect(Collectors.toList());
        if (candidates.isEmpty()) {
            return null;
        }
        CompanyInvoiceData chosen = candidates.get(random.nextInt(candidates.size()));
        return new MatchOutcome(List.of(chosen));
    }

    private MatchOutcome pickSplitMatch(List<CompanyInvoiceData> pool, Set<Integer> usedIds, Integer targetQuantity, Random random) {
        if (targetQuantity == null || targetQuantity <= 0) {
            return null;
        }
        List<List<CompanyInvoiceData>> combos = findSplitCombos(pool, usedIds, targetQuantity);
        if (combos.isEmpty()) {
            return null;
        }
        List<CompanyInvoiceData> chosen = combos.get(random.nextInt(combos.size()));
        return new MatchOutcome(chosen);
    }

    private List<List<CompanyInvoiceData>> findSplitCombos(List<CompanyInvoiceData> pool, Set<Integer> usedIds, int target) {
        List<CompanyInvoiceData> available = pool.stream()
                .filter(item -> !usedIds.contains(item.getId()))
                .collect(Collectors.toList());
        List<List<CompanyInvoiceData>> combos = new ArrayList<>();
        int size = available.size();
        for (int i = 0; i < size; i++) {
            CompanyInvoiceData a = available.get(i);
            if (a.getInvoiceQuantity() == null) {
                continue;
            }
            for (int j = i + 1; j < size; j++) {
                CompanyInvoiceData b = available.get(j);
                if (b.getInvoiceQuantity() == null) {
                    continue;
                }
                int sumTwo = a.getInvoiceQuantity() + b.getInvoiceQuantity();
                if (sumTwo == target) {
                    combos.add(List.of(a, b));
                }
                if (sumTwo >= target) {
                    continue;
                }
                for (int k = j + 1; k < size; k++) {
                    CompanyInvoiceData c = available.get(k);
                    if (c.getInvoiceQuantity() == null) {
                        continue;
                    }
                    int sumThree = sumTwo + c.getInvoiceQuantity();
                    if (sumThree == target) {
                        combos.add(List.of(a, b, c));
                    }
                }
            }
        }
        return combos;
    }

    public BigDecimal calcTotalAmount(Integer unitPrice, Integer itemCount, BigDecimal profitRetention) {
        BigDecimal price = BigDecimal.valueOf(defaultInt(unitPrice));
        BigDecimal count = BigDecimal.valueOf(defaultInt(itemCount));
        BigDecimal base = price.multiply(count);
        return base.multiply(profitRetention).add(base).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal safeProfit(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private Integer defaultInt(Integer value) {
        return value != null ? value : 0;
    }

    private CompanyInvoiceData getCompany(Map<String, CompanyInvoiceData> map, String name) {
        return map.getOrDefault(name, new CompanyInvoiceData());
    }

    private static class PendingNode {
        private final NodeResult node;
        private final Integer invoiceQuantity;

        private PendingNode(NodeResult node, Integer invoiceQuantity) {
            this.node = node;
            this.invoiceQuantity = invoiceQuantity;
        }
    }

    private static class MatchOutcome {
        private final List<CompanyInvoiceData> companies;

        private MatchOutcome(List<CompanyInvoiceData> companies) {
            this.companies = companies;
        }

        private String describe() {
            return companies.stream()
                    .map(c -> c.getCompanyName() + "(" + c.getInvoiceQuantity() + ")")
                    .collect(Collectors.joining(" + "));
        }
    }

    private static class ChainBuildResult {
        private ChainResult chain;
        private Set<Integer> usedCandidateIds;
    }

    private FirewallAppendResult appendFirewallPath(AutoAssignRequest request,
                                                    Map<String, CompanyInvoiceData> companyMap,
                                                    ChainResult chain,
                                                    NodeResult lastNode,
                                                    int nodeIdSeqStart) {
        return appendFirewallPathWithQty(request, companyMap, chain, lastNode, nodeIdSeqStart,
                lastNode != null ? lastNode.getInvoiceQuantity() : null);
    }

    private FirewallAppendResult appendFirewallPathWithQty(AutoAssignRequest request,
                                                           Map<String, CompanyInvoiceData> companyMap,
                                                           ChainResult chain,
                                                           NodeResult lastNode,
                                                           int nodeIdSeqStart,
                                                           Integer quantity) {
        BigDecimal addedProfit = BigDecimal.ZERO;
        int nodeIdSeq = nodeIdSeqStart;
        NodeResult prev = lastNode;
        Integer qty = quantity;

        // 防火墙1
        if (StringUtils.hasText(request.getFirewallCompany1()) && companyMap.containsKey(request.getFirewallCompany1())) {
            CompanyInvoiceData fw1Data = companyMap.get(request.getFirewallCompany1());
            NodeResult fw1 = buildNode(nodeIdSeq++, fw1Data, "FIREWALL", "FIREWALL", qty, null);
            chain.getNodes().add(fw1);
            if (prev != null) {
                chain.getEdges().add(buildEdge(prev.getNodeId(), fw1.getNodeId(), "FIREWALL"));
            }
            addedProfit = addedProfit.add(safeProfit(fw1Data.getProfitRetention()));
            prev = fw1;
        }

        // 防火墙2
        if (StringUtils.hasText(request.getFirewallCompany2()) && companyMap.containsKey(request.getFirewallCompany2())) {
            CompanyInvoiceData fw2Data = companyMap.get(request.getFirewallCompany2());
            NodeResult fw2 = buildNode(nodeIdSeq++, fw2Data, "FIREWALL", "FIREWALL", qty, null);
            chain.getNodes().add(fw2);
            if (prev != null) {
                chain.getEdges().add(buildEdge(prev.getNodeId(), fw2.getNodeId(), "FIREWALL"));
            }
            addedProfit = addedProfit.add(safeProfit(fw2Data.getProfitRetention()));
            prev = fw2;
        }

        // 結尾公司
        if (StringUtils.hasText(request.getEndCompany()) && companyMap.containsKey(request.getEndCompany())) {
            CompanyInvoiceData endData = companyMap.get(request.getEndCompany());
            NodeResult endNode = buildNode(nodeIdSeq++, endData, "END", "END", qty, null);
            chain.getNodes().add(endNode);
            if (prev != null) {
                chain.getEdges().add(buildEdge(prev.getNodeId(), endNode.getNodeId(), "END"));
            }
            addedProfit = addedProfit.add(safeProfit(endData.getProfitRetention()));
        }

        FirewallAppendResult result = new FirewallAppendResult();
        result.addedProfit = addedProfit;
        result.nextNodeIdSeq = nodeIdSeq;
        return result;
    }

    private static class FirewallAppendResult {
        private BigDecimal addedProfit;
        private int nextNodeIdSeq;
    }
}

