package com.example.ordersystem.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 公司发票数据实体类
 * 对应数据库表: company_invoice_data
 */
public class CompanyInvoiceData {
    
    private Integer id;
    private String companyName;
    private String userType; // '新用户' 或 '老用户'
    private Integer invoiceQuantity;
    private BigDecimal profitRetention;
    private String category;
    private String remarks;
    private String invoiceAmount;
    private Integer itemCount;
    private Integer unitPrice;
    private String productName;
    private String productModel;
    private Integer totalAmount;
    private BigDecimal markupRate;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    // 构造函数
    public CompanyInvoiceData() {
    }

    // Getter和Setter方法
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getUserType() {
        return userType;
    }

    public void setUserType(String userType) {
        this.userType = userType;
    }

    public Integer getInvoiceQuantity() {
        return invoiceQuantity;
    }

    public void setInvoiceQuantity(Integer invoiceQuantity) {
        this.invoiceQuantity = invoiceQuantity;
    }

    public BigDecimal getProfitRetention() {
        return profitRetention;
    }

    public void setProfitRetention(BigDecimal profitRetention) {
        this.profitRetention = profitRetention;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public String getInvoiceAmount() {
        return invoiceAmount;
    }

    public void setInvoiceAmount(String invoiceAmount) {
        this.invoiceAmount = invoiceAmount;
    }

    public Integer getItemCount() {
        return itemCount;
    }

    public void setItemCount(Integer itemCount) {
        this.itemCount = itemCount;
    }

    public Integer getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(Integer unitPrice) {
        this.unitPrice = unitPrice;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getProductModel() {
        return productModel;
    }

    public void setProductModel(String productModel) {
        this.productModel = productModel;
    }

    public Integer getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(Integer totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BigDecimal getMarkupRate() {
        return markupRate;
    }

    public void setMarkupRate(BigDecimal markupRate) {
        this.markupRate = markupRate;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    @Override
    public String toString() {
        return "CompanyInvoiceData{" +
                "id=" + id +
                ", companyName='" + companyName + '\'' +
                ", userType='" + userType + '\'' +
                ", invoiceQuantity=" + invoiceQuantity +
                ", profitRetention=" + profitRetention +
                ", category='" + category + '\'' +
                ", remarks='" + remarks + '\'' +
                ", invoiceAmount='" + invoiceAmount + '\'' +
                ", itemCount=" + itemCount +
                ", unitPrice=" + unitPrice +
                ", productName='" + productName + '\'' +
                ", totalAmount=" + totalAmount +
                ", markupRate=" + markupRate +
                ", createTime=" + createTime +
                ", updateTime=" + updateTime +
                '}';
    }
}

