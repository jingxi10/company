package com.example.ordersystem.service;

import com.example.ordersystem.vo.AutoMatchVO;

import java.util.List;

/**
 * 自动排公司服务接口
 */
public interface AutoMatchService {

    /**
     * 自动匹配公司合作关系
     * 
     * @param request 请求参数，包含选中的初始公司、过渡公司1、过渡公司2和结尾公司
     * @return 匹配结果列表
     */
    List<AutoMatchVO> autoMatchCompanies(com.example.ordersystem.vo.AutoMatchRequest request);

    /**
     * 从报单公司表中获取公司并按开票量排序
     * 
     * @return 公司列表（按开票量降序）
     */
    List<com.example.ordersystem.vo.CompanyVO> getCompaniesFromOrderPlan();

    /**
     * 将匹配结果导入到排单计划表
     * 
     * @param matchResults 匹配结果列表
     * @return 导入的记录数
     */
    int importToSchedulingPlan(List<AutoMatchVO> matchResults);
}

