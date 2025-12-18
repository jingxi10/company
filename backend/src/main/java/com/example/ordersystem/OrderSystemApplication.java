package com.example.ordersystem;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 报单排单计划表系统启动类
 * 注意：MapperScan 已在 MultiDataSourceConfig 中配置
 */
@SpringBootApplication
public class OrderSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderSystemApplication.class, args);
        System.out.println("\n========================================");
        System.out.println("报单排单计划表系统启动成功！");
        System.out.println("接口文档地址: http://localhost:8080/swagger-ui.html");
        System.out.println("Druid 监控地址: http://localhost:8080/druid/");
        System.out.println("========================================\n");
    }

}

