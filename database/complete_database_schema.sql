-- 报单排单计划表系统完整数据库schema
-- 创建时间：2025年
-- 包含所有系统所需的表结构

-- 创建默认数据库
CREATE DATABASE IF NOT EXISTS `admin` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 创建排单计划表数据库（示例）
CREATE DATABASE IF NOT EXISTS `server01` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS `server02` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- ==================== 公司发票数据表 ====================
-- 使用默认数据库
USE `admin`;

-- 公司发票数据表
CREATE TABLE IF NOT EXISTS `company_invoice_data` (
  `id` INT(11) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `company_name` VARCHAR(255) NOT NULL COMMENT '公司名称',
  `user_type` ENUM('新用户', '老用户') NOT NULL DEFAULT '新用户' COMMENT '新老用户',
  `invoice_quantity` INT(11) DEFAULT 0 COMMENT '开票量',
  `profit_retention` DECIMAL(10,3) DEFAULT 0.000 COMMENT '利润留存（保留三位小数）',
  `category` VARCHAR(255) DEFAULT NULL COMMENT '类目',
  `remarks` VARCHAR(500) DEFAULT NULL COMMENT '备注',
  `invoice_amount` VARCHAR(255) DEFAULT NULL COMMENT '票额',
  `item_count` INT(11) DEFAULT 0 COMMENT '件数',
  `unit_price` INT(11) DEFAULT 0 COMMENT '单价',
  `product_name` VARCHAR(255) DEFAULT NULL COMMENT '品名',
  `total_amount` INT(11) DEFAULT 0 COMMENT '总金额',
  `markup_rate` DECIMAL(10,3) DEFAULT 0.000 COMMENT '加价率（保留三位小数）',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  INDEX `idx_company_name` (`company_name`),
  INDEX `idx_user_type` (`user_type`),
  INDEX `idx_category` (`category`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='公司发票数据表';

-- ==================== 排单公司管理表 ====================
-- 排单公司管理表（存储在order_system数据库中）
CREATE TABLE IF NOT EXISTS `scheduling_company` (
  `id` BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `server_name` VARCHAR(255) DEFAULT NULL COMMENT '服务器名称',
  `chain_name` VARCHAR(255) DEFAULT NULL COMMENT '链条名称',
  `main_company` VARCHAR(255) NOT NULL COMMENT '上游名称（发起方）',
  `partner_company` VARCHAR(255) NOT NULL COMMENT '下游名称（对方）',
  `quantity` INT(11) DEFAULT 0 COMMENT '件数',
  `unit_price` DECIMAL(10,2) DEFAULT 0.00 COMMENT '单价',
  `total_price` DECIMAL(10,2) DEFAULT 0.00 COMMENT '总价',
  `amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '金额数',
  `profit` DECIMAL(10,2) DEFAULT 0.00 COMMENT '利润（直接存储）',
  `remaining_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '剩余开票量（上游公司票数 - 下游公司票数）',
  `category` VARCHAR(255) DEFAULT NULL COMMENT '类目',
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
  `biz_date` DATE DEFAULT NULL COMMENT '业务日期',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  INDEX `idx_server_name` (`server_name`),
  INDEX `idx_chain_name` (`chain_name`),
  INDEX `idx_main_company` (`main_company`),
  INDEX `idx_partner_company` (`partner_company`),
  INDEX `idx_category` (`category`),
  INDEX `idx_biz_date` (`biz_date`),
  INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='排单公司管理表';

-- ==================== 排单计划表业务记录表 ====================
-- 使用排单计划表数据库示例
USE `server01`;

-- 排单计划表业务记录表模板（动态表结构）
-- 注意：实际部署时需要为每个链条创建对应的表（如chain_a, chain_b等）

-- 创建示例链条表：chain_a
CREATE TABLE IF NOT EXISTS `chain_a` (
  `id` BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `server_name` VARCHAR(255) DEFAULT NULL COMMENT '服务器名称',
  `chain_name` VARCHAR(255) DEFAULT NULL COMMENT '链条名称',
  `main_company` VARCHAR(255) NOT NULL COMMENT '主公司名称（发起方）',
  `partner_company` VARCHAR(255) NOT NULL COMMENT '合作公司名称（对方）',
  `quantity` INT(11) DEFAULT 0 COMMENT '件数',
  `unit_price` DECIMAL(10,2) DEFAULT 0.00 COMMENT '单价',
  `total_price` DECIMAL(10,2) DEFAULT 0.00 COMMENT '总价',
  `amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '金额数',
  `profit` DECIMAL(10,2) DEFAULT 0.00 COMMENT '利润（直接存储）',
  `category` VARCHAR(255) DEFAULT NULL COMMENT '类目',
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
  `biz_date` DATE DEFAULT NULL COMMENT '业务日期',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  INDEX `idx_server_name` (`server_name`),
  INDEX `idx_chain_name` (`chain_name`),
  INDEX `idx_main_company` (`main_company`),
  INDEX `idx_partner_company` (`partner_company`),
  INDEX `idx_category` (`category`),
  INDEX `idx_biz_date` (`biz_date`),
  INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='排单计划表业务记录（链条A）';

-- 创建示例链条表：chain_b
CREATE TABLE IF NOT EXISTS `chain_b` (
  `id` BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `server_name` VARCHAR(255) DEFAULT NULL COMMENT '服务器名称',
  `chain_name` VARCHAR(255) DEFAULT NULL COMMENT '链条名称',
  `main_company` VARCHAR(255) NOT NULL COMMENT '主公司名称（发起方）',
  `partner_company` VARCHAR(255) NOT NULL COMMENT '合作公司名称（对方）',
  `quantity` INT(11) DEFAULT 0 COMMENT '件数',
  `unit_price` DECIMAL(10,2) DEFAULT 0.00 COMMENT '单价',
  `total_price` DECIMAL(10,2) DEFAULT 0.00 COMMENT '总价',
  `amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '金额数',
  `profit` DECIMAL(10,2) DEFAULT 0.00 COMMENT '利润（直接存储）',
  `category` VARCHAR(255) DEFAULT NULL COMMENT '类目',
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
  `biz_date` DATE DEFAULT NULL COMMENT '业务日期',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  INDEX `idx_server_name` (`server_name`),
  INDEX `idx_chain_name` (`chain_name`),
  INDEX `idx_main_company` (`main_company`),
  INDEX `idx_partner_company` (`partner_company`),
  INDEX `idx_category` (`category`),
  INDEX `idx_biz_date` (`biz_date`),
  INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='排单计划表业务记录（链条B）';

-- 其他服务器数据库的表结构与server01相同
-- 例如，在server02数据库中创建相同的表结构