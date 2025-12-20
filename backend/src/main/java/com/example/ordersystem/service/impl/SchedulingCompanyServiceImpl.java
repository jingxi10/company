package com.example.ordersystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ordersystem.dto.SchedulingCompanyDTO;
import com.example.ordersystem.entity.SchedulingCompany;
import com.example.ordersystem.mapper.SchedulingCompanyMapper;
import com.example.ordersystem.service.SchedulingCompanyService;
import com.example.ordersystem.vo.SchedulingCompanyVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 排单公司管理服务实现类
 */
@Service
@RequiredArgsConstructor
public class SchedulingCompanyServiceImpl implements SchedulingCompanyService {

    private final SchedulingCompanyMapper schedulingCompanyMapper;

    @Override
    public Page<SchedulingCompanyVO> getSchedulingCompanyPage(
            Long page,
            Long pageSize,
            String keyword,
            String serverName,
            String chainName
    ) {
        LambdaQueryWrapper<SchedulingCompany> queryWrapper = new LambdaQueryWrapper<>();
        
        // 关键词搜索（上游或下游）
        if (StringUtils.hasText(keyword)) {
            queryWrapper.and(wrapper -> wrapper
                    .like(SchedulingCompany::getMainCompany, keyword)
                    .or()
                    .like(SchedulingCompany::getPartnerCompany, keyword)
            );
        }
        
        // 服务器筛选
        if (StringUtils.hasText(serverName)) {
            queryWrapper.eq(SchedulingCompany::getServerName, serverName);
        }
        
        // 链条筛选
        if (StringUtils.hasText(chainName)) {
            queryWrapper.eq(SchedulingCompany::getChainName, chainName);
        }
        
        // 按创建时间倒序
        queryWrapper.orderByDesc(SchedulingCompany::getCreatedAt);
        
        Page<SchedulingCompany> pageParam = new Page<>(page, pageSize);
        Page<SchedulingCompany> pageResult = schedulingCompanyMapper.selectPage(pageParam, queryWrapper);
        
        // 转换为VO
        List<SchedulingCompanyVO> voList = pageResult.getRecords().stream()
                .map(this::entityToVO)
                .collect(Collectors.toList());
        
        Page<SchedulingCompanyVO> voPage = new Page<>(page, pageSize, pageResult.getTotal());
        voPage.setRecords(voList);
        
        return voPage;
    }

    @Override
    public SchedulingCompanyVO getSchedulingCompanyById(Long id) {
        SchedulingCompany company = schedulingCompanyMapper.selectById(id);
        if (company == null) {
            throw new RuntimeException("排单公司不存在");
        }
        return entityToVO(company);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addSchedulingCompany(SchedulingCompanyDTO dto) {
        SchedulingCompany company = new SchedulingCompany();
        BeanUtils.copyProperties(dto, company);
        company.setCreatedAt(LocalDateTime.now());
        company.setUpdatedAt(LocalDateTime.now());
        
        schedulingCompanyMapper.insert(company);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSchedulingCompany(Long id, SchedulingCompanyDTO dto) {
        SchedulingCompany existing = schedulingCompanyMapper.selectById(id);
        if (existing == null) {
            throw new RuntimeException("排单公司不存在");
        }
        
        BeanUtils.copyProperties(dto, existing);
        existing.setId(id);
        existing.setUpdatedAt(LocalDateTime.now());
        
        schedulingCompanyMapper.updateById(existing);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSchedulingCompany(Long id) {
        SchedulingCompany company = schedulingCompanyMapper.selectById(id);
        if (company == null) {
            throw new RuntimeException("排单公司不存在");
        }
        schedulingCompanyMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDeleteSchedulingCompanies(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        schedulingCompanyMapper.deleteBatchIds(ids);
    }

    /**
     * 实体转VO
     */
    private SchedulingCompanyVO entityToVO(SchedulingCompany company) {
        SchedulingCompanyVO vo = new SchedulingCompanyVO();
        BeanUtils.copyProperties(company, vo);
        return vo;
    }
}
