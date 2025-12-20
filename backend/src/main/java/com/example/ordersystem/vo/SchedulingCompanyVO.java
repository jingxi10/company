package com.example.ordersystem.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 排单公司VO
 */
@Data
@Schema(description = "排单公司VO")
public class SchedulingCompanyVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "服务器名称")
    private String serverName;

    @Schema(description = "链条名称")
    private String chainName;

    @Schema(description = "上游名称")
    private String mainCompany;

    @Schema(description = "下游名称")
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

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "业务日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private LocalDate bizDate;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;
}
