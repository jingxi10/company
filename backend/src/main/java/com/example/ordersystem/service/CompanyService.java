package com.example.ordersystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ordersystem.dto.CompanyDTO;
import com.example.ordersystem.dto.CompanyUpdateDTO;
import com.example.ordersystem.entity.Company;
import com.example.ordersystem.vo.CompanyVO;

import java.util.List;

/**
 * 公司信息服务接口
 */
public interface CompanyService {

    /**
     * 分页查询公司列表
     */
    Page<CompanyVO> getCompanyPage(Long page, Long pageSize, String keyword, String userType, String profitRetention);

    /**
     * 根据ID查询公司详情
     */
    CompanyVO getCompanyById(Long id);

    /**
     * 新增公司
     */
    void addCompany(CompanyDTO companyDTO);

    /**
     * 更新公司信息
     */
    void updateCompany(Long id, CompanyUpdateDTO companyUpdateDTO);

    /**
     * 删除公司
     */
    void deleteCompany(Long id);

    /**
     * 批量删除公司
     */
    void batchDeleteCompanies(List<Long> ids);

    /**
     * 查询报单公司列表（按开票量降序）
     */
    Page<CompanyVO> getOrderCompanyPage(Long page, Long pageSize, String userType, String profitRetention, String sort, String order);

    /**
     * 查询提额公司列表（按开票量降序）
     */
    Page<CompanyVO> getQuotaCompanyPage(Long page, Long pageSize, String userType, String profitRetention, String sort, String order);

    /**
     * 根据公司名称列表批量获取公司信息
     */
    List<CompanyVO> getCompaniesByNames(List<String> companyNames);

    /**
     * 根据公司名称获取公司信息
     */
    CompanyVO getCompanyByName(String companyName);

    /**
     * 根据公司名称更新公司信息
     */
    void updateCompanyByName(String companyName, CompanyUpdateDTO companyUpdateDTO);

}

