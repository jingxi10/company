package com.example.ordersystem.controller;

import com.example.ordersystem.dao.CompanyInvoiceDataDao;
import com.example.ordersystem.entity.CompanyInvoiceData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 测试Controller
 * 用于测试数据库连接和基本操作
 */
@RestController
@RequestMapping("/api/test")
public class TestController {

    @Autowired
    private CompanyInvoiceDataDao companyInvoiceDataDao;

    /**
     * 测试数据库连接
     */
    @GetMapping("/connection")
    public Map<String, Object> testConnection() {
        Map<String, Object> result = new HashMap<>();
        try {
            int count = companyInvoiceDataDao.count();
            result.put("success", true);
            result.put("message", "数据库连接成功！");
            result.put("tableName", "company_invoice_data");
            result.put("recordCount", count);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "数据库连接失败: " + e.getMessage());
            result.put("error", e.getClass().getName());
        }
        return result;
    }

    /**
     * 查询所有数据
     */
    @GetMapping("/list")
    public Map<String, Object> getAllData() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<CompanyInvoiceData> list = companyInvoiceDataDao.findAll();
            result.put("success", true);
            result.put("data", list);
            result.put("count", list.size());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "查询失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 根据ID查询
     */
    @GetMapping("/{id}")
    public Map<String, Object> getById(@PathVariable Integer id) {
        Map<String, Object> result = new HashMap<>();
        try {
            CompanyInvoiceData data = companyInvoiceDataDao.findById(id);
            result.put("success", true);
            result.put("data", data);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "查询失败: " + e.getMessage());
        }
        return result;
    }
}

