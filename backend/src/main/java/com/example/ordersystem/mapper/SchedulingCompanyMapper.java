package com.example.ordersystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ordersystem.entity.SchedulingCompany;
import org.apache.ibatis.annotations.Mapper;

/**
 * 排单公司管理 Mapper 接口
 */
@Mapper
public interface SchedulingCompanyMapper extends BaseMapper<SchedulingCompany> {

}
