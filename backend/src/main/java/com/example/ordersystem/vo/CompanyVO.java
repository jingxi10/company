package com.example.ordersystem.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 公司信息VO
 */
@Data
@Schema(description = "公司信息VO")
public class CompanyVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "公司名称")
    private String companyName;

    @Schema(description = "新老用户")
    private String userType;

    @Schema(description = "开票量")
    private BigDecimal invoiceAmount;

    @Schema(description = "利润留存")
    private String profitRetention;

    @Schema(description = "类目")
    private String category;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "票额（万）")
    private BigDecimal ticketAmount;

    @Schema(description = "转账限额（万）")
    private BigDecimal transferLimit;

    @Schema(description = "件数")
    private String itemCount;

    @Schema(description = "单价")
    private String unitPrice;

    @Schema(description = "品名")
    private String productName;

    @Schema(description = "产品型号")
    private String productModel;

    @Schema(description = "总金额")
    private String totalAmount;

    @Schema(description = "加价率")
    private String markupRate;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;
}
