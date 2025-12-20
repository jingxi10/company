package com.example.ordersystem.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 自动排单相关请求与响应模型
 */
public class AutoAssignModels {

    private AutoAssignModels() {
    }

    public static class AutoAssignRequest {
        private String startCompany;
        private String endCompany;
        private String firewallCompany1;
        private String firewallCompany2;
        private Integer startInvoiceQuantity;
        private Integer startUnitPrice;
        private Integer startItemCount;
        private Long seed;
        private BigDecimal startProfitRetention;
        private BigDecimal profitThreshold;

        public String getStartCompany() {
            return startCompany;
        }

        public void setStartCompany(String startCompany) {
            this.startCompany = startCompany;
        }

        public String getEndCompany() {
            return endCompany;
        }

        public void setEndCompany(String endCompany) {
            this.endCompany = endCompany;
        }

        public String getFirewallCompany1() {
            return firewallCompany1;
        }

        public void setFirewallCompany1(String firewallCompany1) {
            this.firewallCompany1 = firewallCompany1;
        }

        public String getFirewallCompany2() {
            return firewallCompany2;
        }

        public void setFirewallCompany2(String firewallCompany2) {
            this.firewallCompany2 = firewallCompany2;
        }

        public Integer getStartInvoiceQuantity() {
            return startInvoiceQuantity;
        }

        public void setStartInvoiceQuantity(Integer startInvoiceQuantity) {
            this.startInvoiceQuantity = startInvoiceQuantity;
        }

        public Integer getStartUnitPrice() {
            return startUnitPrice;
        }

        public void setStartUnitPrice(Integer startUnitPrice) {
            this.startUnitPrice = startUnitPrice;
        }

        public Integer getStartItemCount() {
            return startItemCount;
        }

        public void setStartItemCount(Integer startItemCount) {
            this.startItemCount = startItemCount;
        }

        public Long getSeed() {
            return seed;
        }

        public void setSeed(Long seed) {
            this.seed = seed;
        }

        public BigDecimal getStartProfitRetention() {
            return startProfitRetention;
        }

        public void setStartProfitRetention(BigDecimal startProfitRetention) {
            this.startProfitRetention = startProfitRetention;
        }

        public BigDecimal getProfitThreshold() {
            return profitThreshold;
        }

        public void setProfitThreshold(BigDecimal profitThreshold) {
            this.profitThreshold = profitThreshold;
        }
    }

    public static class UpdateNodeRequest {
        private Integer id;
        private Integer invoiceQuantity;
        private BigDecimal profitRetention;
        private Integer unitPrice;
        private Integer itemCount;

        public Integer getId() {
            return id;
        }

        public void setId(Integer id) {
            this.id = id;
        }

        public Integer getInvoiceQuantity() {
            return invoiceQuantity;
        }

        public void setInvoiceQuantity(Integer invoiceQuantity) {
            this.invoiceQuantity = invoiceQuantity;
        }

        public BigDecimal getProfitRetention() {
            return profitRetention;
        }

        public void setProfitRetention(BigDecimal profitRetention) {
            this.profitRetention = profitRetention;
        }

        public Integer getUnitPrice() {
            return unitPrice;
        }

        public void setUnitPrice(Integer unitPrice) {
            this.unitPrice = unitPrice;
        }

        public Integer getItemCount() {
            return itemCount;
        }

        public void setItemCount(Integer itemCount) {
            this.itemCount = itemCount;
        }
    }

    public static class AutoAssignResponse {
        private List<ChainResult> chains = new ArrayList<>();

        public List<ChainResult> getChains() {
            return chains;
        }

        public void setChains(List<ChainResult> chains) {
            this.chains = chains;
        }
    }

    public static class ChainResult {
        private List<NodeResult> nodes = new ArrayList<>();
        private List<EdgeResult> edges = new ArrayList<>();
        private String terminationReason;
        private int equalRoundsUsed;
        private int splitRoundsUsed;
        private BigDecimal cumulativeProfitRetention = BigDecimal.ZERO;
        private List<String> logs = new ArrayList<>();

        public List<NodeResult> getNodes() {
            return nodes;
        }

        public void setNodes(List<NodeResult> nodes) {
            this.nodes = nodes;
        }

        public List<EdgeResult> getEdges() {
            return edges;
        }

        public void setEdges(List<EdgeResult> edges) {
            this.edges = edges;
        }

        public String getTerminationReason() {
            return terminationReason;
        }

        public void setTerminationReason(String terminationReason) {
            this.terminationReason = terminationReason;
        }

        public int getEqualRoundsUsed() {
            return equalRoundsUsed;
        }

        public void setEqualRoundsUsed(int equalRoundsUsed) {
            this.equalRoundsUsed = equalRoundsUsed;
        }

        public int getSplitRoundsUsed() {
            return splitRoundsUsed;
        }

        public void setSplitRoundsUsed(int splitRoundsUsed) {
            this.splitRoundsUsed = splitRoundsUsed;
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

    public static class NodeResult {
        private int nodeId;
        private Integer companyId;
        private String companyName;
        private String role;
        private Integer invoiceQuantity;
        private BigDecimal profitRetention = BigDecimal.ZERO;
        private Integer itemCount;
        private Integer unitPrice;
        private BigDecimal totalAmount = BigDecimal.ZERO;
        private String matchType;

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

        public Integer getInvoiceQuantity() {
            return invoiceQuantity;
        }

        public void setInvoiceQuantity(Integer invoiceQuantity) {
            this.invoiceQuantity = invoiceQuantity;
        }

        public BigDecimal getProfitRetention() {
            return profitRetention;
        }

        public void setProfitRetention(BigDecimal profitRetention) {
            this.profitRetention = profitRetention;
        }

        public Integer getItemCount() {
            return itemCount;
        }

        public void setItemCount(Integer itemCount) {
            this.itemCount = itemCount;
        }

        public Integer getUnitPrice() {
            return unitPrice;
        }

        public void setUnitPrice(Integer unitPrice) {
            this.unitPrice = unitPrice;
        }

        public BigDecimal getTotalAmount() {
            return totalAmount;
        }

        public void setTotalAmount(BigDecimal totalAmount) {
            this.totalAmount = totalAmount;
        }

        public String getMatchType() {
            return matchType;
        }

        public void setMatchType(String matchType) {
            this.matchType = matchType;
        }
    }

    public static class EdgeResult {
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

