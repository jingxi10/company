package com.example.ordersystem.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 自动匹配结果VO
 */
@Data
@Schema(description = "自动匹配结果VO")
public class AutoMatchVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "上游公司ID")
    private Long mainCompanyId;

    @Schema(description = "上游公司名称")
    private String mainCompanyName;

    @Schema(description = "上游公司开票量")
    private BigDecimal mainCompanyInvoiceAmount;

    @Schema(description = "下游公司ID")
    private Long partnerCompanyId;

    @Schema(description = "下游公司名称")
    private String partnerCompanyName;

    @Schema(description = "下游公司开票量")
    private BigDecimal partnerCompanyInvoiceAmount;

    @Schema(description = "匹配类型：EQUAL_MATCH-相等开票量匹配，PIVOT_MATCH-支点匹配，TRANSITION_MATCH-过渡公司合作")
    private String matchType;

    @Schema(description = "匹配说明")
    private String matchDescription;

    @Schema(description = "完整公司链条")
    private String chain;
    
    @Schema(description = "上游公司单价")
    private BigDecimal upstreamUnitPrice;
    
    @Schema(description = "下游公司件数")
    private Integer downstreamItemCount;
    
    @Schema(description = "下游公司利润留存")
    private BigDecimal downstreamProfitRetention;
    
    @Schema(description = "下游公司总金额（根据公式计算）")
    private BigDecimal downstreamTotalAmount;
    
    @Schema(description = "下游公司单价（根据公式计算）")
    private BigDecimal downstreamUnitPrice;
}

