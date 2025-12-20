package com.example.ordersystem.dto;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * 合同数据传输对象（支持动态字段）
 */
@Data
@Schema(description = "合同数据")
public class ContractDTO {
    
    @Schema(description = "甲方公司名称（上游公司）")
    private String partyA;
    
    @Schema(description = "乙方公司名称（下游公司）")
    private String partyB;
    
    @Schema(description = "产品名称")
    private String productName;
    
    @Schema(description = "型号配置")
    private String modelConfig;
    
    @Schema(description = "单位")
    private String unit;
    
    @Schema(description = "单价")
    private BigDecimal unitPrice;
    
    @Schema(description = "数量")
    private Integer quantity;
    
    @Schema(description = "金额")
    private BigDecimal amount;
    
    @Schema(description = "合同日期")
    private LocalDate date;
    
    @Schema(description = "备注")
    private String remark;
    
    @Schema(description = "保存路径（可选，如果不指定则使用默认路径）")
    private String savePath;
    
    // 动态字段存储
    private Map<String, Object> additionalFields = new HashMap<>();
    
    @JsonAnyGetter
    public Map<String, Object> getAdditionalFields() {
        return additionalFields;
    }
    
    @JsonAnySetter
    public void setAdditionalField(String key, Object value) {
        additionalFields.put(key, value);
    }
}


