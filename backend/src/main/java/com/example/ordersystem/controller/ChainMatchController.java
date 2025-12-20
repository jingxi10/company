package com.example.ordersystem.controller;

import com.example.ordersystem.dto.ChainMatchModels.*;
import com.example.ordersystem.service.ChainMatchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 链条匹配接口 - 新版自动排公司
 * 支持分支、合并、自动计算单价和总金额
 */
@RestController
@RequestMapping("/api/chain-match")
@CrossOrigin(origins = "*")
public class ChainMatchController {

    @Autowired
    private ChainMatchService chainMatchService;

    /**
     * 自动匹配 - 生成链条
     */
    @PostMapping("/auto-match")
    public Map<String, Object> autoMatch(@RequestBody ChainMatchRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            ChainMatchResponse response = chainMatchService.performChainMatch(request);
            result.put("success", true);
            result.put("data", response);
            result.put("message", "链条匹配完成");
        } catch (IllegalArgumentException e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "链条匹配失败: " + e.getMessage());
            e.printStackTrace();
        }
        return result;
    }

    /**
     * 获取公司列表（用于下拉选择）
     */
    @GetMapping("/companies")
    public Map<String, Object> getCompanies() {
        Map<String, Object> result = new HashMap<>();
        try {
            result.put("success", true);
            result.put("data", chainMatchService.getAllCompanies());
            result.put("message", "获取公司列表成功");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取公司列表失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 导入链条数据到排单计划表
     */
    @PostMapping("/import")
    public Map<String, Object> importChains(@RequestBody java.util.List<Chain> chains) {
        Map<String, Object> result = new HashMap<>();
        try {
            int count = chainMatchService.importChainsToSchedulingPlan(chains);
            result.put("success", true);
            result.put("data", count);
            result.put("message", "成功导入 " + count + " 条记录");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "导入失败: " + e.getMessage());
            e.printStackTrace();
        }
        return result;
    }
}
