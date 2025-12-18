-- 快速修复测试数据
-- 为所有公司设置合理的件数和单价
-- 使用前请备份数据库！

-- 显示当前状态
SELECT '修复前的数据状态：' AS '';
SELECT 
    COUNT(*) AS '总公司数',
    SUM(CASE WHEN item_count = 0 OR item_count IS NULL THEN 1 ELSE 0 END) AS '件数为0的公司',
    SUM(CASE WHEN unit_price = 0 OR unit_price IS NULL THEN 1 ELSE 0 END) AS '单价为0的公司',
    SUM(CASE WHEN invoice_quantity > 0 AND item_count > 0 AND unit_price > 0 THEN 1 ELSE 0 END) AS '数据完整的公司'
FROM company_invoice_data;

-- 更新件数和单价
UPDATE company_invoice_data 
SET 
    -- 根据开票量计算合理的件数
    item_count = CASE 
        WHEN invoice_quantity >= 300 THEN FLOOR(invoice_quantity / 10)  -- 大公司：开票量/10
        WHEN invoice_quantity >= 150 THEN FLOOR(invoice_quantity / 8)   -- 中等公司：开票量/8
        WHEN invoice_quantity >= 100 THEN FLOOR(invoice_quantity / 5)   -- 小公司：开票量/5
        WHEN invoice_quantity > 0 THEN FLOOR(invoice_quantity / 3)      -- 微型公司：开票量/3
        ELSE 1  -- 默认至少1件
    END,
    -- 设置默认单价
    unit_price = 100.00
WHERE (item_count = 0 OR item_count IS NULL OR unit_price = 0 OR unit_price IS NULL)
  AND invoice_quantity >= 0;

-- 显示修复后的状态
SELECT '修复后的数据状态：' AS '';
SELECT 
    COUNT(*) AS '总公司数',
    SUM(CASE WHEN item_count = 0 OR item_count IS NULL THEN 1 ELSE 0 END) AS '件数为0的公司',
    SUM(CASE WHEN unit_price = 0 OR unit_price IS NULL THEN 1 ELSE 0 END) AS '单价为0的公司',
    SUM(CASE WHEN invoice_quantity > 0 AND item_count > 0 AND unit_price > 0 THEN 1 ELSE 0 END) AS '数据完整的公司'
FROM company_invoice_data;

-- 显示修复后的示例数据
SELECT '修复后的示例数据（前20条）：' AS '';
SELECT 
    company_name AS '公司名称',
    invoice_quantity AS '开票量',
    item_count AS '件数',
    unit_price AS '单价',
    profit_retention AS '利润留存',
    ROUND(unit_price * item_count * (1 + profit_retention), 2) AS '预计总金额'
FROM company_invoice_data 
WHERE invoice_quantity > 0
ORDER BY invoice_quantity DESC
LIMIT 20;

-- 检查是否有等额匹配的公司（用于测试）
SELECT '等额匹配测试数据：' AS '';
SELECT 
    invoice_quantity AS '开票量',
    COUNT(*) AS '公司数量',
    GROUP_CONCAT(company_name SEPARATOR ', ') AS '公司列表'
FROM company_invoice_data 
WHERE invoice_quantity > 0
GROUP BY invoice_quantity
HAVING COUNT(*) >= 2
ORDER BY invoice_quantity DESC
LIMIT 10;

-- 检查是否有可以拆分匹配的公司（用于测试）
SELECT '拆分匹配测试数据示例：' AS '';
SELECT 
    a.company_name AS '大公司',
    a.invoice_quantity AS '大公司开票量',
    b.company_name AS '小公司1',
    b.invoice_quantity AS '小公司1开票量',
    c.company_name AS '小公司2',
    c.invoice_quantity AS '小公司2开票量',
    (b.invoice_quantity + c.invoice_quantity) AS '小公司开票量之和'
FROM company_invoice_data a
JOIN company_invoice_data b ON b.invoice_quantity < a.invoice_quantity
JOIN company_invoice_data c ON c.invoice_quantity < a.invoice_quantity AND c.id > b.id
WHERE a.invoice_quantity = (b.invoice_quantity + c.invoice_quantity)
  AND a.invoice_quantity > 0
LIMIT 5;

SELECT '数据修复完成！' AS '';
SELECT '请使用以下公司进行测试：' AS '';
SELECT 
    company_name AS '公司名称',
    invoice_quantity AS '开票量',
    item_count AS '件数',
    unit_price AS '单价',
    profit_retention AS '利润留存'
FROM company_invoice_data 
WHERE invoice_quantity > 0 
  AND item_count > 0 
  AND unit_price > 0
ORDER BY invoice_quantity DESC
LIMIT 10;
