package com.example.ordersystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 排单计划表业务记录实体类
 * 注意：此实体类不指定@TableName，因为表名是动态的（chain_a, chain_b等）
 */
@Data
public class SchedulingRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 服务器名称
     */
    @TableField("server_name")
    private String serverName;

    /**
     * 链条名称
     */
    @TableField("chain_name")
    private String chainName;

    /**
     * 主公司名称（发起方）
     */
    @TableField("main_company")
    private String mainCompany;

    /**
     * 合作公司名称（对方）
     */
    @TableField("partner_company")
    private String partnerCompany;

    /**
     * 件数
     */
    @TableField("quantity")
    private Integer quantity;

    /**
     * 单价
     */
    @TableField("unit_price")
    private BigDecimal unitPrice;

    /**
     * 总价
     */
    @TableField("total_price")
    private BigDecimal totalPrice;

    /**
     * 金额数
     */
    @TableField("amount")
    private BigDecimal amount;

    /**
     * 利润（直接存储）
     */
    @TableField("profit")
    private BigDecimal profit;

    /**
     * 类目
     */
    @TableField("category")
    private String category;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;

    /**
     * 业务日期
     */
    @TableField("biz_date")
    private LocalDate bizDate;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
