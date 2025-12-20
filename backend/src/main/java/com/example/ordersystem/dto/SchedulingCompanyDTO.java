package com.example.ordersystem.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 排单公司创建/更新DTO
 */
@Data
@Schema(description = "排单公司DTO")
public class SchedulingCompanyDTO {

    @Schema(description = "服务器名称", example = "服务器01")
    @NotBlank(message = "服务器名称不能为空")
    private String serverName;

    @Schema(description = "链条名称", example = "链条A")
    @NotBlank(message = "链条名称不能为空")
    private String chainName;

    @Schema(description = "上游名称", example = "公司A")
    @NotBlank(message = "上游名称不能为空")
    private String mainCompany;

    @Schema(description = "下游名称", example = "公司B")
    @NotBlank(message = "下游名称不能为空")
    private String partnerCompany;

    @Schema(description = "件数", example = "100")
    @NotNull(message = "件数不能为空")
    private Integer quantity;

    @Schema(description = "单价", example = "100.50")
    @NotNull(message = "单价不能为空")
    private BigDecimal unitPrice;

    @Schema(description = "总价", example = "10050.00")
    @NotNull(message = "总价不能为空")
    private BigDecimal totalPrice;

    @Schema(description = "金额数", example = "10000.00")
    @NotNull(message = "金额数不能为空")
    private BigDecimal amount;

    @Schema(description = "利润", example = "500.00")
    @NotNull(message = "利润不能为空")
    private BigDecimal profit;

    @Schema(description = "类目", example = "类目A")
    private String category;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "业务日期", example = "2025-11-28")
    private LocalDate bizDate;
}
