package com.example.ordersystem.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;

/**
 * 数据库配置类
 * 用于测试数据库连接
 */
@Component
public class DatabaseConfig implements CommandLineRunner {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) throws Exception {
        try {
            // 测试数据库连接
            Connection connection = dataSource.getConnection();
            DatabaseMetaData metaData = connection.getMetaData();
            
            System.out.println("========================================");
            System.out.println("数据库连接成功！");
            System.out.println("数据库URL: " + metaData.getURL());
            System.out.println("数据库用户名: " + metaData.getUserName());
            System.out.println("数据库产品名称: " + metaData.getDatabaseProductName());
            System.out.println("数据库产品版本: " + metaData.getDatabaseProductVersion());
            System.out.println("驱动名称: " + metaData.getDriverName());
            System.out.println("驱动版本: " + metaData.getDriverVersion());
            System.out.println("========================================");
            
            // 检查表是否存在
            String tableName = "company_invoice_data";
            String sql = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'admin' AND table_name = ?";
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, tableName);
            
            if (count != null && count > 0) {
                System.out.println("表 '" + tableName + "' 存在！");
                
                // 查询表记录数
                String countSql = "SELECT COUNT(*) FROM " + tableName;
                Integer recordCount = jdbcTemplate.queryForObject(countSql, Integer.class);
                System.out.println("表 '" + tableName + "' 当前记录数: " + recordCount);
            } else {
                System.out.println("警告: 表 '" + tableName + "' 不存在，请先执行建表语句！");
            }
            
            connection.close();
        } catch (Exception e) {
            System.err.println("数据库连接失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}

