package com.example.ordersystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 公司信息实体类
 */
@Data
@TableName("company_invoice_data")
public class Company implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 公司名称
     */
    @TableField("company_name")
    private String companyName;

//    /**
//     * 公司类型（报单公司/提额公司）
//     */
//    @TableField("company_type")
//    private String companyType;

    /**
     * 新老用户（新用户/老用户/未知）
     */
    @TableField("user_type")
    private String userType;

    /**
     * 开票量
     */
    @TableField("invoice_quantity")
    private BigDecimal invoiceAmount;

    /**
     * 利润留存
     */
    @TableField("profit_retention")
    private String profitRetention;

    /**
     * 类目
     */
    @TableField("category")
    private String category;

    /**
     * 备注
     */
    @TableField("remarks")
    private String remark;

    /**
     * 票额（万）
     */
    @TableField("invoice_amount")
    private BigDecimal ticketAmount;

    /**
     * 转账限额（万）
     */
//    @TableField("transfer_limit")
//    private BigDecimal transferLimit;
//    件数
    @TableField("item_count")
    private String itemCount;

//    单价
    @TableField("unit_price")
    private String unit_price;

    @TableField("product_name")
    private String product_name;

    @TableField("product_model")
    private String product_model;

    @TableField("markup_rate")
    private String markup_rate;

     @TableField("total_amount")
    private String total_amount;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField("update_time")
    private LocalDateTime updateTime;

}

