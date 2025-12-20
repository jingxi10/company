package com.example.ordersystem.vo;

import lombok.Data;

/**
 * 自动匹配请求参数
 */
@Data
public class AutoMatchRequest {
    /**
     * 初始公司ID
     */
    private Long initialCompany;
    
    /**
     * 过渡公司1ID
     */
    private Long transitionCompany1;
    
    /**
     * 过渡公司2ID
     */
    private Long transitionCompany2;
    
    /**
     * 结尾公司ID
     */
    private Long endCompany;
}