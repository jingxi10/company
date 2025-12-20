package com.example.ordersystem.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 公司业务汇总VO
 * 用于公司搜索功能，显示公司的基础信息和所有业务详情
 */
@Data
@Schema(description = "公司业务汇总VO")
public class CompanyBusinessSummaryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "基础信息")
    private BasicInfo basicInfo;

    @Schema(description = "业务记录列表")
    private List<BusinessRecord> records;

    /**
     * 基础信息
     */
    @Data
    @Schema(description = "公司基础信息")
    public static class BasicInfo implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "公司名称")
        private String companyName;

        @Schema(description = "总件数")
        private Integer totalQuantity;

        @Schema(description = "总利润")
        private BigDecimal totalProfit;

        @Schema(description = "总金额")
        private BigDecimal totalAmount;

        @Schema(description = "业务记录数")
        private Integer recordCount;

        @Schema(description = "涉及的服务器数量")
        private Integer serverCount;

        @Schema(description = "涉及的链条数量")
        private Integer chainCount;
    }

    /**
     * 业务记录
     */
    @Data
    @Schema(description = "业务记录")
    public static class BusinessRecord implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "记录ID")
        private Long id;

        @Schema(description = "服务器名称")
        private String serverName;

        @Schema(description = "链条名称")
        private String chainName;

        @Schema(description = "角色（上游/下游）")
        private String role;

        @Schema(description = "上游")
        private String mainCompany;

        @Schema(description = "下游")
        private String partnerCompany;

        @Schema(description = "件数")
        private Integer quantity;

        @Schema(description = "单价")
        private BigDecimal unitPrice;

        @Schema(description = "总价")
        private BigDecimal totalPrice;

        @Schema(description = "金额数")
        private BigDecimal amount;

        @Schema(description = "利润")
        private BigDecimal profit;

        @Schema(description = "类目")
        private String category;

        @Schema(description = "品名")
        private String productName;

        @Schema(description = "产品型号")
        private String productModel;

        @Schema(description = "备注")
        private String remark;

        @Schema(description = "业务日期")
        private String bizDate;

    }
}
