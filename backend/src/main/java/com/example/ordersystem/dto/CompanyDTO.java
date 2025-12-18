package com.example.ordersystem.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 公司信息DTO（数据传输对象）
 */
@Data
@Schema(description = "公司信息DTO")
public class CompanyDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "公司名称", required = true, example = "XX科技有限公司")
    @NotBlank(message = "公司名称不能为空")
    private String companyName;

//    @Schema(description = "公司类型", required = true, example = "报单公司", allowableValues = {"报单公司", "提额公司"})
//    @NotBlank(message = "公司类型不能为空")
//    private String companyType;

    @Schema(description = "新老用户", required = true, example = "新用户", allowableValues = {"新用户", "老用户", "未知"})
    @NotBlank(message = "新老用户不能为空")
    private String userType;

    @Schema(description = "开票量", required = true, example = "100.50")
    @NotNull(message = "开票量不能为空")
    @DecimalMin(value = "0.0", message = "开票量不能小于0")
    private BigDecimal invoiceAmount;

    @Schema(description = "利润留存", required = true, example = "千一")
    @NotBlank(message = "利润留存不能为空")
    private String profitRetention;

    @Schema(description = "类目", example = "电子产品")
    private String category;

    @Schema(description = "备注", example = "急需处理")
    private String remark;

    @Schema(description = "票额（万）", required = true, example = "50.00")
    @NotNull(message = "票额不能为空")
    @DecimalMin(value = "0.0", message = "票额不能小于0")
    private BigDecimal ticketAmount;

    @Schema(description = "转账限额（万）", required = true, example = "100.00")
    @NotNull(message = "转账限额不能为空")
    @DecimalMin(value = "0.0", message = "转账限额不能小于0")
    private BigDecimal transferLimit;

}

