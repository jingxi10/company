package com.example.ordersystem.controller;

import com.example.ordersystem.dao.CompanyInvoiceDataDao;
import com.example.ordersystem.dto.AutoAssignModels.AutoAssignRequest;
import com.example.ordersystem.dto.AutoAssignModels.AutoAssignResponse;
import com.example.ordersystem.dto.AutoAssignModels.UpdateNodeRequest;
import com.example.ordersystem.entity.CompanyInvoiceData;
import com.example.ordersystem.service.AutoAssignService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * 自动排单接口
 */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class AutoAssignController {

    @Autowired
    private AutoAssignService autoAssignService;

    @Autowired
    private CompanyInvoiceDataDao companyInvoiceDataDao;

    @PostMapping("/auto-assign")
    public Map<String, Object> autoAssign(@RequestBody AutoAssignRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            AutoAssignResponse response = autoAssignService.autoAssign(request);
            result.put("success", true);
            result.put("data", response);
            result.put("message", "自动排单完成");
        } catch (IllegalArgumentException e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "自动排单失败: " + e.getMessage());
            result.put("error", e.getClass().getName());
        }
        return result;
    }

    @PostMapping("/chain/update-node")
    public Map<String, Object> updateNode(@RequestBody UpdateNodeRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            if (request.getId() == null) {
                throw new IllegalArgumentException("节点ID不能为空");
            }
            CompanyInvoiceData data = companyInvoiceDataDao.findById(request.getId());
            if (data == null) {
                throw new IllegalArgumentException("未找到节点对应的公司数据");
            }

            if (request.getInvoiceQuantity() != null) {
                data.setInvoiceQuantity(request.getInvoiceQuantity());
            }
            if (request.getProfitRetention() != null) {
                data.setProfitRetention(request.getProfitRetention());
            }
            if (request.getUnitPrice() != null) {
                data.setUnitPrice(request.getUnitPrice());
            }
            if (request.getItemCount() != null) {
                data.setItemCount(request.getItemCount());
            }

            BigDecimal totalAmount = autoAssignService.calcTotalAmount(
                    data.getUnitPrice(),
                    data.getItemCount(),
                    data.getProfitRetention()
            );
            data.setTotalAmount(totalAmount.intValue());

            companyInvoiceDataDao.update(data);

            result.put("success", true);
            result.put("message", "节点更新成功");
            result.put("data", data);
        } catch (IllegalArgumentException e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "节点更新失败: " + e.getMessage());
            result.put("error", e.getClass().getName());
        }
        return result;
    }
}

