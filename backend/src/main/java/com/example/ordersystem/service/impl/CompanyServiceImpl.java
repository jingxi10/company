package com.example.ordersystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ordersystem.dto.CompanyDTO;
import com.example.ordersystem.dto.CompanyUpdateDTO;
import com.example.ordersystem.entity.Company;
import com.example.ordersystem.mapper.CompanyMapper;
import com.example.ordersystem.service.CompanyService;
import com.example.ordersystem.vo.CompanyVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 公司信息服务实现类
 */
@Service
@RequiredArgsConstructor
public class CompanyServiceImpl implements CompanyService {

    private final CompanyMapper companyMapper;

    @Override
    public Page<CompanyVO> getCompanyPage(Long page, Long pageSize, String keyword, String userType, String profitRetention) {
        LambdaQueryWrapper<Company> queryWrapper = new LambdaQueryWrapper<>();
        
        // 关键词搜索
        if (StringUtils.hasText(keyword)) {
            queryWrapper.like(Company::getCompanyName, keyword);
        }
        
        // 新老用户筛选
        if (StringUtils.hasText(userType)) {
            queryWrapper.eq(Company::getUserType, userType);
        }
        
        // 利润留存筛选
        if (StringUtils.hasText(profitRetention)) {
            queryWrapper.eq(Company::getProfitRetention, profitRetention);
        }
        
        // 按开票量降序
        queryWrapper.orderByDesc(Company::getInvoiceAmount);
        
        Page<Company> pageParam = new Page<>(page, pageSize);
        Page<Company> pageResult = companyMapper.selectPage(pageParam, queryWrapper);
        
        // 转换为VO
        List<CompanyVO> voList = pageResult.getRecords().stream()
                .map(this::entityToVO)
                .collect(Collectors.toList());
        
        Page<CompanyVO> voPage = new Page<>(page, pageSize, pageResult.getTotal());
        voPage.setRecords(voList);
        
        return voPage;
    }

    @Override
    public CompanyVO getCompanyById(Long id) {
        Company company = companyMapper.selectById(id);
        if (company == null) {
            throw new RuntimeException("公司不存在");
        }
        return entityToVO(company);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addCompany(CompanyDTO companyDTO) {
        Company company = new Company();
        BeanUtils.copyProperties(companyDTO, company);
        company.setCreateTime(LocalDateTime.now());
        company.setUpdateTime(LocalDateTime.now());
        
        companyMapper.insert(company);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCompany(Long id, CompanyUpdateDTO companyUpdateDTO) {
        Company existing = companyMapper.selectById(id);
        if (existing == null) {
            throw new RuntimeException("公司不存在");
        }
        
        // 只更新非空字段
        if (companyUpdateDTO.getUserType() != null) {
            existing.setUserType(companyUpdateDTO.getUserType());
        }
        if (companyUpdateDTO.getInvoiceAmount() != null) {
            existing.setInvoiceAmount(companyUpdateDTO.getInvoiceAmount());
        }
        if (companyUpdateDTO.getProfitRetention() != null) {
            existing.setProfitRetention(companyUpdateDTO.getProfitRetention());
        }
        if (companyUpdateDTO.getCategory() != null) {
            existing.setCategory(companyUpdateDTO.getCategory());
        }
        if (companyUpdateDTO.getProductName() != null) {
            existing.setProduct_name(companyUpdateDTO.getProductName());
        }
        if (companyUpdateDTO.getProductModel() != null) {
            existing.setProduct_model(companyUpdateDTO.getProductModel());
        }
        if (companyUpdateDTO.getRemark() != null) {
            existing.setRemark(companyUpdateDTO.getRemark());
        }
        if (companyUpdateDTO.getTicketAmount() != null) {
            existing.setTicketAmount(companyUpdateDTO.getTicketAmount());
        }
        if (companyUpdateDTO.getTransferLimit() != null) {
            // 注意：如果数据库表中没有transfer_limit字段，需要注释掉这行
            // existing.setTransferLimit(companyUpdateDTO.getTransferLimit());
        }
        
        existing.setUpdateTime(LocalDateTime.now());
        
        companyMapper.updateById(existing);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCompany(Long id) {
        Company company = companyMapper.selectById(id);
        if (company == null) {
            throw new RuntimeException("公司不存在");
        }
        companyMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDeleteCompanies(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        // 使用 MyBatis Plus 的批量删除
        companyMapper.deleteBatchIds(ids);
    }

    @Override
    public Page<CompanyVO> getOrderCompanyPage(Long page, Long pageSize, String userType, String profitRetention, String sort, String order) {
        LambdaQueryWrapper<Company> queryWrapper = new LambdaQueryWrapper<>();
        
        // 新老用户筛选
        if (StringUtils.hasText(userType)) {
            queryWrapper.eq(Company::getUserType, userType);
        }
        
        // 利润留存筛选
        if (StringUtils.hasText(profitRetention)) {
            queryWrapper.eq(Company::getProfitRetention, profitRetention);
        }
        
        // 排序
        if ("asc".equalsIgnoreCase(order)) {
            if ("invoiceAmount".equals(sort)) {
                queryWrapper.orderByAsc(Company::getInvoiceAmount);
            } else {
                queryWrapper.orderByAsc(Company::getInvoiceAmount);
            }
        } else {
            if ("invoiceAmount".equals(sort)) {
                queryWrapper.orderByDesc(Company::getInvoiceAmount);
            } else {
                queryWrapper.orderByDesc(Company::getInvoiceAmount);
            }
        }
        
        Page<Company> pageParam = new Page<>(page, pageSize);
        Page<Company> pageResult = companyMapper.selectPage(pageParam, queryWrapper);
        
        // 转换为VO
        List<CompanyVO> voList = pageResult.getRecords().stream()
                .map(this::entityToVO)
                .collect(Collectors.toList());
        
        Page<CompanyVO> voPage = new Page<>(page, pageSize, pageResult.getTotal());
        voPage.setRecords(voList);
        
        return voPage;
    }

    @Override
    public Page<CompanyVO> getQuotaCompanyPage(Long page, Long pageSize, String userType, String profitRetention, String sort, String order) {
        // 提额公司和报单公司使用同一个表，逻辑相同
        return getOrderCompanyPage(page, pageSize, userType, profitRetention, sort, order);
    }

    @Override
    public List<CompanyVO> getCompaniesByNames(List<String> companyNames) {
        if (companyNames == null || companyNames.isEmpty()) {
            return List.of();
        }
        
        LambdaQueryWrapper<Company> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(Company::getCompanyName, companyNames);
        
        List<Company> companies = companyMapper.selectList(queryWrapper);
        
        return companies.stream()
                .map(this::entityToVO)
                .collect(Collectors.toList());
    }

    @Override
    public CompanyVO getCompanyByName(String companyName) {
        LambdaQueryWrapper<Company> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Company::getCompanyName, companyName)
                .last("LIMIT 1");
        
        Company company = companyMapper.selectOne(queryWrapper);
        if (company == null) {
            return null;
        }
        
        return entityToVO(company);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCompanyByName(String companyName, CompanyUpdateDTO companyUpdateDTO) {
        LambdaQueryWrapper<Company> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Company::getCompanyName, companyName)
                .last("LIMIT 1");
        
        Company existing = companyMapper.selectOne(queryWrapper);
        if (existing == null) {
            throw new RuntimeException("公司不存在: " + companyName);
        }
        
        updateCompany(existing.getId(), companyUpdateDTO);
    }

    /**
     * 实体转VO
     */
    private CompanyVO entityToVO(Company company) {
        CompanyVO vo = new CompanyVO();
        BeanUtils.copyProperties(company, vo);
        return vo;
    }
}
