package com.example.ordersystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ordersystem.entity.Company;
import org.apache.ibatis.annotations.Mapper;

/**
 * 公司信息 Mapper 接口
 */
@Mapper
public interface CompanyMapper extends BaseMapper<Company> {

}

