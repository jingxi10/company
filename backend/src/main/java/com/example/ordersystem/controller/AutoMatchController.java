package com.example.ordersystem.controller;

import com.example.ordersystem.common.Result;
import com.example.ordersystem.service.AutoMatchService;
import com.example.ordersystem.vo.AutoMatchRequest;
import com.example.ordersystem.vo.AutoMatchVO;
import com.example.ordersystem.vo.CompanyVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/auto-match")
public class AutoMatchController {

    @Autowired
    private AutoMatchService autoMatchService;

    @PostMapping("/match")
    public Result<List<AutoMatchVO>> autoMatchCompanies(@RequestBody AutoMatchRequest request) {
        // 调用AutoMatchService的匹配逻辑
        List<AutoMatchVO> results = autoMatchService.autoMatchCompanies(request);
        return Result.success(results);
    }
    
    @GetMapping("/companies")
    public Result<List<CompanyVO>> getCompaniesFromOrderPlan() {
        // 调用AutoMatchService获取公司列表
        List<CompanyVO> companies = autoMatchService.getCompaniesFromOrderPlan();
        return Result.success(companies);
    }
    
    @PostMapping("/import")
    public Result<Integer> importToSchedulingPlan(@RequestBody List<AutoMatchVO> matchResults) {
        // 调用AutoMatchService导入排单计划表
        int count = autoMatchService.importToSchedulingPlan(matchResults);
        return Result.success(count);
    }
}