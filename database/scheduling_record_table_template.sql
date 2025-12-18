-- 排单计划表业务记录表模板
-- 注意：此表结构适用于动态创建的表（如chain_a, chain_b等）

CREATE TABLE IF NOT EXISTS `{table_name}` (  -- 使用占位符，实际创建时替换为具体表名（chain_a, chain_b等）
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='排单计划表业务记录';

-- 使用示例：创建名为chain_a的表
-- CREATE TABLE IF NOT EXISTS `chain_a` (
--   ... 表结构与上面相同 ...
-- ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='排单计划表业务记录（链条A）';