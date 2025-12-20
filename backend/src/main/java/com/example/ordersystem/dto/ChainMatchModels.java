package com.example.ordersystem.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 链条匹配相关数据模型
 */
public class ChainMatchModels {

    private ChainMatchModels() {
    }

    /**
     * 链条匹配请求
     */
    public static class ChainMatchRequest {
        private String initialCompany;      // 初始公司
        private String transitionCompany1;  // 过渡公司1
        private String transitionCompany2;  // 过渡公司2
        private String endCompany;          // 结尾公司
        private BigDecimal profitThreshold = new BigDecimal("0.2"); // 利润留存阈值
        private List<Integer> excludedCompanyIds = new ArrayList<>(); // 已使用的公司ID列表

        public String getInitialCompany() {
            return initialCompany;
        }

        public void setInitialCompany(String initialCompany) {
            this.initialCompany = initialCompany;
        }

        public String getTransitionCompany1() {
            return transitionCompany1;
        }

        public void setTransitionCompany1(String transitionCompany1) {
            this.transitionCompany1 = transitionCompany1;
        }

        public String getTransitionCompany2() {
            return transitionCompany2;
        }

        public void setTransitionCompany2(String transitionCompany2) {
            this.transitionCompany2 = transitionCompany2;
        }

        public String getEndCompany() {
            return endCompany;
        }

        public void setEndCompany(String endCompany) {
            this.endCompany = endCompany;
        }

        public BigDecimal getProfitThreshold() {
            return profitThreshold;
        }

        public void setProfitThreshold(BigDecimal profitThreshold) {
            this.profitThreshold = profitThreshold;
        }

        public List<Integer> getExcludedCompanyIds() {
            return excludedCompanyIds;
        }

        public void setExcludedCompanyIds(List<Integer> excludedCompanyIds) {
            this.excludedCompanyIds = excludedCompanyIds;
        }
    }

    /**
     * 链条匹配响应
     */
    public static class ChainMatchResponse {
        private List<Chain> chains = new ArrayList<>();
        private int totalCompaniesUsed;
        private BigDecimal totalProfit = BigDecimal.ZERO;

        public List<Chain> getChains() {
            return chains;
        }

        public void setChains(List<Chain> chains) {
            this.chains = chains;
        }

        public int getTotalCompaniesUsed() {
            return totalCompaniesUsed;
        }

        public void setTotalCompaniesUsed(int totalCompaniesUsed) {
            this.totalCompaniesUsed = totalCompaniesUsed;
        }

        public BigDecimal getTotalProfit() {
            return totalProfit;
        }

        public void setTotalProfit(BigDecimal totalProfit) {
            this.totalProfit = totalProfit;
        }
    }

    /**
     * 链条
     */
    public static class Chain {
        private List<ChainNode> nodes = new ArrayList<>();
        private List<ChainEdge> edges = new ArrayList<>();
        private String terminationReason;
        private BigDecimal cumulativeProfitRetention = BigDecimal.ZERO;
        private List<String> logs = new ArrayList<>();

        public List<ChainNode> getNodes() {
            return nodes;
        }

        public void setNodes(List<ChainNode> nodes) {
            this.nodes = nodes;
        }

        public List<ChainEdge> getEdges() {
            return edges;
        }

        public void setEdges(List<ChainEdge> edges) {
            this.edges = edges;
        }

        public String getTerminationReason() {
            return terminationReason;
        }

        public void setTerminationReason(String terminationReason) {
            this.terminationReason = terminationReason;
        }

        public BigDecimal getCumulativeProfitRetention() {
            return cumulativeProfitRetention;
        }

        public void setCumulativeProfitRetention(BigDecimal cumulativeProfitRetention) {
            this.cumulativeProfitRetention = cumulativeProfitRetention;
        }

        public List<String> getLogs() {
            return logs;
        }

        public void setLogs(List<String> logs) {
            this.logs = logs;
        }
    }

    /**
     * 链条节点
     */
    public static class ChainNode {
        private int nodeId;
        private Integer companyId;
        private String companyName;
        private String role;              // START, NORMAL, FIREWALL, END
        private String matchType;         // START, EQUAL, SPLIT, FIREWALL, END
        private Integer invoiceQuantity;  // 开票量
        private Integer itemCount;        // 件数（数据库固定）
        private BigDecimal profitRetention = BigDecimal.ZERO; // 利润留存（数据库固定）
        private BigDecimal unitPrice = BigDecimal.ZERO;       // 单价（计算得出）
        private BigDecimal totalAmount = BigDecimal.ZERO;     // 总金额（计算得出）
        private String productName;       // 品名
        private String productModel;      // 产品型号
        private Integer level;            // 层级（用于限制合并范围）

        public int getNodeId() {
            return nodeId;
        }

        public void setNodeId(int nodeId) {
            this.nodeId = nodeId;
        }

        public Integer getCompanyId() {
            return companyId;
        }

        public void setCompanyId(Integer companyId) {
            this.companyId = companyId;
        }

        public String getCompanyName() {
            return companyName;
        }

        public void setCompanyName(String companyName) {
            this.companyName = companyName;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }

        public String getMatchType() {
            return matchType;
        }

        public void setMatchType(String matchType) {
            this.matchType = matchType;
        }

        public Integer getInvoiceQuantity() {
            return invoiceQuantity;
        }

        public void setInvoiceQuantity(Integer invoiceQuantity) {
            this.invoiceQuantity = invoiceQuantity;
        }

        public Integer getItemCount() {
            return itemCount;
        }

        public void setItemCount(Integer itemCount) {
            this.itemCount = itemCount;
        }

        public BigDecimal getProfitRetention() {
            return profitRetention;
        }

        public void setProfitRetention(BigDecimal profitRetention) {
            this.profitRetention = profitRetention;
        }

        public BigDecimal getUnitPrice() {
            return unitPrice;
        }

        public void setUnitPrice(BigDecimal unitPrice) {
            this.unitPrice = unitPrice;
        }

        public BigDecimal getTotalAmount() {
            return totalAmount;
        }

        public void setTotalAmount(BigDecimal totalAmount) {
            this.totalAmount = totalAmount;
        }

        public String getProductName() {
            return productName;
        }

        public void setProductName(String productName) {
            this.productName = productName;
        }

        public String getProductModel() {
            return productModel;
        }

        public void setProductModel(String productModel) {
            this.productModel = productModel;
        }

        public Integer getLevel() {
            return level;
        }

        public void setLevel(Integer level) {
            this.level = level;
        }
    }

    /**
     * 链条边（节点间关系）
     */
    public static class ChainEdge {
        private int fromNodeId;
        private int toNodeId;
        private String matchType;

        public int getFromNodeId() {
            return fromNodeId;
        }

        public void setFromNodeId(int fromNodeId) {
            this.fromNodeId = fromNodeId;
        }

        public int getToNodeId() {
            return toNodeId;
        }

        public void setToNodeId(int toNodeId) {
            this.toNodeId = toNodeId;
        }

        public String getMatchType() {
            return matchType;
        }

        public void setMatchType(String matchType) {
            this.matchType = matchType;
        }
    }
}
