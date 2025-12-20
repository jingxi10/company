-- 为相关表添加 product_model（产品型号）字段
-- 执行时间：需要在重启后端前执行
-- 注意：如果字段已存在，会报错，但不影响数据

-- 1. 为 company_invoice_data 表添加产品型号字段
ALTER TABLE `company_invoice_data` 
ADD COLUMN `product_model` VARCHAR(1000) DEFAULT NULL COMMENT '产品型号' AFTER `product_name`;

-- 2. 为 scheduling_company 表添加产品型号字段  
ALTER TABLE `scheduling_company` 
ADD COLUMN `product_model` VARCHAR(1000) DEFAULT NULL COMMENT '产品型号' AFTER `product_name`;

-- 3. 验证字段添加成功
SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE, COLUMN_COMMENT 
FROM INFORMATION_SCHEMA.COLUMNS 
WHERE COLUMN_NAME = 'product_model' 
AND TABLE_SCHEMA = DATABASE()
ORDER BY TABLE_NAME;
