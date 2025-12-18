package com.example.ordersystem.dao;

import com.example.ordersystem.entity.CompanyInvoiceData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 公司发票数据DAO类
 */
@Repository
public class CompanyInvoiceDataDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 查询所有数据
     */
    public List<CompanyInvoiceData> findAll() {
        String sql = "SELECT * FROM company_invoice_data ORDER BY id DESC";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(CompanyInvoiceData.class));
    }

    /**
     * 根据ID查询
     */
    public CompanyInvoiceData findById(Integer id) {
        String sql = "SELECT * FROM company_invoice_data WHERE id = ?";
        return jdbcTemplate.queryForObject(sql, new BeanPropertyRowMapper<>(CompanyInvoiceData.class), id);
    }

    /**
     * 根据公司名称查询
     */
    public List<CompanyInvoiceData> findByCompanyName(String companyName) {
        String sql = "SELECT * FROM company_invoice_data WHERE company_name LIKE ? ORDER BY id DESC";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(CompanyInvoiceData.class), "%" + companyName + "%");
    }

    /**
     * 插入数据
     */
    public int insert(CompanyInvoiceData data) {
        String sql = "INSERT INTO company_invoice_data (" +
                "company_name, user_type, invoice_quantity, profit_retention, category, " +
                "remarks, invoice_amount, item_count, unit_price, product_name, " +
                "total_amount, markup_rate" +
                ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        
        return jdbcTemplate.update(sql,
                data.getCompanyName(),
                data.getUserType(),
                data.getInvoiceQuantity(),
                data.getProfitRetention(),
                data.getCategory(),
                data.getRemarks(),
                data.getInvoiceAmount(),
                data.getItemCount(),
                data.getUnitPrice(),
                data.getProductName(),
                data.getTotalAmount(),
                data.getMarkupRate()
        );
    }

    /**
     * 更新数据
     */
    public int update(CompanyInvoiceData data) {
        String sql = "UPDATE company_invoice_data SET " +
                "company_name = ?, user_type = ?, invoice_quantity = ?, profit_retention = ?, " +
                "category = ?, remarks = ?, invoice_amount = ?, item_count = ?, unit_price = ?, " +
                "product_name = ?, total_amount = ?, markup_rate = ? " +
                "WHERE id = ?";
        
        return jdbcTemplate.update(sql,
                data.getCompanyName(),
                data.getUserType(),
                data.getInvoiceQuantity(),
                data.getProfitRetention(),
                data.getCategory(),
                data.getRemarks(),
                data.getInvoiceAmount(),
                data.getItemCount(),
                data.getUnitPrice(),
                data.getProductName(),
                data.getTotalAmount(),
                data.getMarkupRate(),
                data.getId()
        );
    }

    /**
     * 根据ID删除
     */
    public int deleteById(Integer id) {
        String sql = "DELETE FROM company_invoice_data WHERE id = ?";
        return jdbcTemplate.update(sql, id);
    }

    /**
     * 统计总数
     */
    public int count() {
        String sql = "SELECT COUNT(*) FROM company_invoice_data";
        return jdbcTemplate.queryForObject(sql, Integer.class);
    }

    /**
     * 获取所有不重复的公司名称
     */
    public List<String> findAllCompanyNames() {
        String sql = "SELECT DISTINCT company_name FROM company_invoice_data WHERE company_name IS NOT NULL AND company_name != '' ORDER BY company_name";
        return jdbcTemplate.queryForList(sql, String.class);
    }

    /**
     * 根据关键词搜索公司名称
     */
    public List<String> searchCompanyNames(String keyword) {
        String sql = "SELECT DISTINCT company_name FROM company_invoice_data WHERE company_name LIKE ? AND company_name IS NOT NULL AND company_name != '' ORDER BY company_name";
        return jdbcTemplate.queryForList(sql, String.class, "%" + keyword + "%");
    }

    /**
     * 根据公司名称精确查询开票量（取第一条记录）
     */
    public Integer getInvoiceQuantityByCompanyName(String companyName) {
        String sql = "SELECT invoice_quantity FROM company_invoice_data WHERE company_name = ? LIMIT 1";
        try {
            Integer quantity = jdbcTemplate.queryForObject(sql, Integer.class, companyName);
            return quantity != null ? quantity : 0;
        } catch (Exception e) {
            return 0;
        }
    }
}

