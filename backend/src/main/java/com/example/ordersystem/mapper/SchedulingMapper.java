package com.example.ordersystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ordersystem.entity.SchedulingRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 排单计划表Mapper接口
 * 支持动态表名查询
 */
@Mapper
public interface SchedulingMapper extends BaseMapper<SchedulingRecord> {

    /**
     * 查询指定表的所有记录（支持动态表名）
     * 
     * @param tableName 表名（如：chain_a, chain_b）
     * @param mainCompany 主公司名称（可选，模糊查询）
     * @param partnerCompany 合作公司名称（可选，模糊查询）
     * @param category 类目（可选，精确匹配）
     * @return 业务记录列表
     */
    @Select("<script>" +
            "SELECT * FROM ${tableName} " +
            "WHERE 1=1 " +
            "<if test='mainCompany != null and mainCompany != \"\"'>" +
            "  AND main_company LIKE CONCAT('%', #{mainCompany}, '%') " +
            "</if>" +
            "<if test='partnerCompany != null and partnerCompany != \"\"'>" +
            "  AND partner_company LIKE CONCAT('%', #{partnerCompany}, '%') " +
            "</if>" +
            "<if test='category != null and category != \"\"'>" +
            "  AND category = #{category} " +
            "</if>" +
            "ORDER BY created_at DESC" +
            "</script>")
    List<SchedulingRecord> selectByTableName(
            @Param("tableName") String tableName,
            @Param("mainCompany") String mainCompany,
            @Param("partnerCompany") String partnerCompany,
            @Param("category") String category
    );

    /**
     * 统计指定表的记录数
     * 
     * @param tableName 表名
     * @param mainCompany 主公司名称（可选）
     * @param partnerCompany 合作公司名称（可选）
     * @param category 类目（可选）
     * @return 记录数
     */
    @Select("<script>" +
            "SELECT COUNT(*) FROM ${tableName} " +
            "WHERE 1=1 " +
            "<if test='mainCompany != null and mainCompany != \"\"'>" +
            "  AND main_company LIKE CONCAT('%', #{mainCompany}, '%') " +
            "</if>" +
            "<if test='partnerCompany != null and partnerCompany != \"\"'>" +
            "  AND partner_company LIKE CONCAT('%', #{partnerCompany}, '%') " +
            "</if>" +
            "<if test='category != null and category != \"\"'>" +
            "  AND category = #{category} " +
            "</if>" +
            "</script>")
    Long countByTableName(
            @Param("tableName") String tableName,
            @Param("mainCompany") String mainCompany,
            @Param("partnerCompany") String partnerCompany,
            @Param("category") String category
    );

    /**
     * 搜索公司业务（在主公司或合作公司中搜索）
     * 
     * @param tableName 表名
     * @param keyword 公司名称关键词
     * @return 匹配的业务记录列表
     */
    @Select("SELECT * FROM ${tableName} " +
            "WHERE main_company LIKE CONCAT('%', #{keyword}, '%') " +
            "   OR partner_company LIKE CONCAT('%', #{keyword}, '%') " +
            "ORDER BY created_at DESC")
    List<SchedulingRecord> searchCompany(
            @Param("tableName") String tableName,
            @Param("keyword") String keyword
    );

    /**
     * 获取指定表的所有类目（去重）
     * 
     * @param tableName 表名
     * @return 类目列表
     */
    @Select("SELECT DISTINCT category FROM ${tableName} " +
            "WHERE category IS NOT NULL AND category != '' " +
            "ORDER BY category")
    List<String> getCategories(@Param("tableName") String tableName);
}
