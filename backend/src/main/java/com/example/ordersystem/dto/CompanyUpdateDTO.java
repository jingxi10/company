package com.example.ordersystem.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 公司更新DTO（数据传输对象）
 * 用于更新公司的部分字段，所有字段都是可选的
 */
@Data
@Schema(description = "公司更新DTO")
public class CompanyUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "新老用户", example = "新用户", allowableValues = {"新用户", "老用户", "未知"})
    private String userType;

    @Schema(description = "开票量", example = "100.50")
    @DecimalMin(value = "0.0", message = "开票量不能小于0")
    private BigDecimal invoiceAmount;

    @Schema(description = "利润留存", example = "千一")
    private String profitRetention;

    @Schema(description = "类目", example = "电子产品")
    private String category;

    @Schema(description = "品名", example = "服务器")
    private String productName;

    @Schema(description = "产品型号", example = "RH2288H V5")
    private String productModel;

    @Schema(description = "备注", example = "急需处理")
    private String remark;

    @Schema(description = "票额（万）", example = "50.00")
    @DecimalMin(value = "0.0", message = "票额不能小于0")
    private BigDecimal ticketAmount;

    @Schema(description = "转账限额（万）", example = "100.00")
    @DecimalMin(value = "0.0", message = "转账限额不能小于0")
    private BigDecimal transferLimit;

}
