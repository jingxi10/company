-- 创建数据库表结构
-- 根据数据名称和数据类型设计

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

