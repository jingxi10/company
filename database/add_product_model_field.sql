-- 为相关表添加 product_model（产品型号）字段
-- 执行时间：需要在重启后端前执行

-- 1. 检查并添加 company_invoice_data 表的产品型号字段
SET @dbname = DATABASE();
SET @tablename = 'company_invoice_data';
SET @columnname = 'product_model';
SET @preparedStatement = (SELECT IF(
  (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE
      (TABLE_SCHEMA = @dbname)
      AND (TABLE_NAME = @tablename)
      AND (COLUMN_NAME = @columnname)
  ) > 0,
  'SELECT ''Column already exists'' AS message;',
  'ALTER TABLE `company_invoice_data` ADD COLUMN `product_model` VARCHAR(1000) DEFAULT NULL COMMENT ''产品型号'' AFTER `product_name`;'
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 2. 检查并添加 scheduling_company 表的产品型号字段
SET @tablename = 'scheduling_company';
SET @preparedStatement = (SELECT IF(
  (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE
      (TABLE_SCHEMA = @dbname)
      AND (TABLE_NAME = @tablename)
      AND (COLUMN_NAME = @columnname)
  ) > 0,
  'SELECT ''Column already exists'' AS message;',
  'ALTER TABLE `scheduling_company` ADD COLUMN `product_model` VARCHAR(1000) DEFAULT NULL COMMENT ''产品型号'' AFTER `product_name`;'
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 3. 验证字段添加成功
SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE, COLUMN_COMMENT 
FROM INFORMATION_SCHEMA.COLUMNS 
WHERE COLUMN_NAME = 'product_model' 
AND TABLE_SCHEMA = DATABASE()
ORDER BY TABLE_NAME;

-- 4. 显示表结构确认
SHOW FULL COLUMNS FROM `company_invoice_data` WHERE Field = 'product_model';
SHOW FULL COLUMNS FROM `scheduling_company` WHERE Field = 'product_model';

