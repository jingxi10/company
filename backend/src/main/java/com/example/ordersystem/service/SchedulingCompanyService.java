package com.example.ordersystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ordersystem.dto.SchedulingCompanyDTO;
import com.example.ordersystem.vo.SchedulingCompanyVO;

import java.util.List;

/**
 * 排单公司管理服务接口
 */
public interface SchedulingCompanyService {

    /**
     * 分页查询排单公司列表
     */
    Page<SchedulingCompanyVO> getSchedulingCompanyPage(
            Long page,
            Long pageSize,
            String keyword,
            String serverName,
            String chainName
    );

    /**
     * 根据ID查询排单公司详情
     */
    SchedulingCompanyVO getSchedulingCompanyById(Long id);

    /**
     * 新增排单公司
     */
    void addSchedulingCompany(SchedulingCompanyDTO dto);

    /**
     * 更新排单公司信息
     */
    void updateSchedulingCompany(Long id, SchedulingCompanyDTO dto);

    /**
     * 删除排单公司
     */
    void deleteSchedulingCompany(Long id);

    /**
     * 批量删除排单公司
     */
    void batchDeleteSchedulingCompanies(List<Long> ids);
}
