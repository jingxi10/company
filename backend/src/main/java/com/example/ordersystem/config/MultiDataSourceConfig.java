package com.example.ordersystem.config;

import com.alibaba.druid.pool.DruidDataSource;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.core.handlers.MybatisEnumTypeHandler;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

/**
 * 多数据源配置
 * 支持动态切换server01和server02数据库
 */
@Configuration
@MapperScan(basePackages = "com.example.ordersystem.mapper", sqlSessionFactoryRef = "sqlSessionFactory")
public class MultiDataSourceConfig {

    /**
     * 数据源上下文持有者（ThreadLocal）
     */
    public static class DataSourceContextHolder {
        private static final ThreadLocal<String> contextHolder = new ThreadLocal<>();

        public static void setDataSource(String dataSource) {
            contextHolder.set(dataSource);
        }

        public static String getDataSource() {
            return contextHolder.get();
        }

        public static void clearDataSource() {
            contextHolder.remove();
        }
    }

    /**
     * 动态数据源路由
     */
    public static class DynamicRoutingDataSource extends AbstractRoutingDataSource {
        @Override
        protected Object determineCurrentLookupKey() {
            String dataSource = DataSourceContextHolder.getDataSource();
            // 如果没有设置数据源，返回"default"使用默认数据源（order_system）
            // 如果设置了数据源，返回对应的数据源key
            if (dataSource == null || dataSource.isEmpty()) {
                return "default";
            }
            // 确保返回的数据源key存在于targetDataSources中
            return dataSource;
        }
    }

    /**
     * 服务器01数据源配置
     */
    @Bean(name = "server01DataSource")
    @ConfigurationProperties(prefix = "spring.datasource.server01")
    public DataSource server01DataSource() {
        return new DruidDataSource();
    }

    /**
     * 服务器02数据源配置
     */
    @Bean(name = "server02DataSource")
    @ConfigurationProperties(prefix = "spring.datasource.server02")
    public DataSource server02DataSource() {
        return new DruidDataSource();
    }

    /**
     * 默认数据源（用于CompanyMapper等，使用order_system数据库）
     */
    @Bean(name = "defaultDataSource")
    @ConfigurationProperties(prefix = "spring.datasource.default")
    public DataSource defaultDataSource() {
        return new DruidDataSource();
    }

    /**
     * 动态数据源
     */
    @Bean(name = "dynamicDataSource")
    @Primary
    public DataSource dynamicDataSource(
            @Qualifier("defaultDataSource") DataSource defaultDataSource,
            @Qualifier("server01DataSource") DataSource server01DataSource,
            @Qualifier("server02DataSource") DataSource server02DataSource) {
        DynamicRoutingDataSource dynamicDataSource = new DynamicRoutingDataSource();
        Map<Object, Object> targetDataSources = new HashMap<>();
        targetDataSources.put("default", defaultDataSource);
        targetDataSources.put("server01", server01DataSource);
        targetDataSources.put("server02", server02DataSource);
        dynamicDataSource.setTargetDataSources(targetDataSources);
        dynamicDataSource.setDefaultTargetDataSource(defaultDataSource); // 默认使用order_system
        return dynamicDataSource;
    }

    /**
     * SqlSessionFactory
     * 使用 MyBatis Plus 的 MybatisSqlSessionFactoryBean 以支持 BaseMapper
     */
    @Bean(name = "sqlSessionFactory")
    @Primary
    public SqlSessionFactory sqlSessionFactory(@Qualifier("dynamicDataSource") DataSource dynamicDataSource) throws Exception {
        MybatisSqlSessionFactoryBean sessionFactory = new MybatisSqlSessionFactoryBean();
        sessionFactory.setDataSource(dynamicDataSource);
        sessionFactory.setMapperLocations(new PathMatchingResourcePatternResolver()
                .getResources("classpath*:/mapper/**/*.xml"));
        
        // 设置类型别名包
        sessionFactory.setTypeAliasesPackage("com.example.ordersystem.entity");
        
        // 配置 MyBatis Plus
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setDefaultEnumTypeHandler(MybatisEnumTypeHandler.class);
        sessionFactory.setConfiguration(configuration);
        
        // 配置 MyBatis Plus 全局配置
        GlobalConfig globalConfig = new GlobalConfig();
        GlobalConfig.DbConfig dbConfig = new GlobalConfig.DbConfig();
        dbConfig.setIdType(com.baomidou.mybatisplus.annotation.IdType.AUTO);
        dbConfig.setLogicDeleteField("deleted");
        dbConfig.setLogicDeleteValue("1");
        dbConfig.setLogicNotDeleteValue("0");
        globalConfig.setDbConfig(dbConfig);
        sessionFactory.setGlobalConfig(globalConfig);
        
        return sessionFactory.getObject();
    }

    /**
     * 事务管理器
     */
    @Bean(name = "transactionManager")
    @Primary
    public DataSourceTransactionManager transactionManager(@Qualifier("dynamicDataSource") DataSource dynamicDataSource) {
        return new DataSourceTransactionManager(dynamicDataSource);
    }
}
