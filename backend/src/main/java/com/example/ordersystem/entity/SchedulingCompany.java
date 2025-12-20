package com.example.ordersystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 排单公司管理实体类
 * 存储在order_system数据库的scheduling_company表中
 */
@Data
@TableName("scheduling_company")
public class SchedulingCompany implements Serializable {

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
     * 上游名称（发起方）
     */
    @TableField("main_company")
    private String mainCompany;

    /**
     * 下游名称（对方）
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
     * 剩余开票量（上游公司票数 - 下游公司票数）
     */
    @TableField("remaining_amount")
    private BigDecimal remainingAmount;

    /**
     * 类目
     */
    @TableField("category")
    private String category;

    /**
     * 品名
     */
    @TableField("product_name")
    private String productName;

    /**
     * 产品型号
     */
    @TableField("product_model")
    private String productModel;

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
