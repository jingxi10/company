package com.example.ordersystem.controller;

import com.example.ordersystem.dao.CompanyInvoiceDataDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 公司信息Controller
 * 提供公司名称相关的API接口
 */
@RestController
@RequestMapping("/api/company")
@CrossOrigin(origins = "*") // 允许跨域访问
public class CompanyController {

    @Autowired
    private CompanyInvoiceDataDao companyInvoiceDataDao;

    /**
     * 获取所有公司名称
     */
    @GetMapping("/names")
    public Map<String, Object> getAllCompanyNames() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<String> companyNames = companyInvoiceDataDao.findAllCompanyNames();
            result.put("success", true);
            result.put("data", companyNames);
            result.put("count", companyNames.size());
            result.put("message", "获取公司名称列表成功");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取公司名称列表失败: " + e.getMessage());
            result.put("error", e.getClass().getName());
        }
        return result;
    }

    /**
     * 根据关键词搜索公司名称
     */
    @GetMapping("/search")
    public Map<String, Object> searchCompanyNames(@RequestParam(required = false, defaultValue = "") String keyword) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<String> companyNames;
            if (keyword == null || keyword.trim().isEmpty()) {
                // 如果关键词为空，返回所有公司名称
                companyNames = companyInvoiceDataDao.findAllCompanyNames();
            } else {
                // 根据关键词搜索
                companyNames = companyInvoiceDataDao.searchCompanyNames(keyword.trim());
            }
            result.put("success", true);
            result.put("data", companyNames);
            result.put("count", companyNames.size());
            result.put("message", "搜索公司名称成功");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "搜索公司名称失败: " + e.getMessage());
            result.put("error", e.getClass().getName());
        }
        return result;
    }

    /**
     * 根据公司名称获取开票量
     */
    @GetMapping("/invoice-quantity")
    public Map<String, Object> getInvoiceQuantity(@RequestParam String companyName) {
        Map<String, Object> result = new HashMap<>();
        try {
            if (companyName == null || companyName.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "公司名称不能为空");
                result.put("data", 0);
            } else {
                Integer quantity = companyInvoiceDataDao.getInvoiceQuantityByCompanyName(companyName.trim());
                result.put("success", true);
                result.put("data", quantity);
                result.put("message", "获取开票量成功");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取开票量失败: " + e.getMessage());
            result.put("error", e.getClass().getName());
            result.put("data", 0);
        }
        return result;
    }
}

