-- 修复 payment_channel 中文名称乱码（UTF-8 误存为 Latin1 后的数据纠正）
-- 执行前请确认数据库连接字符集为 utf8mb4

UPDATE payment_channel SET channel_name = '银行卡充值' WHERE channel_code = 'BANK';
UPDATE payment_channel SET channel_name = '支付宝'   WHERE channel_code = 'ALIPAY';
UPDATE payment_channel SET channel_name = '微信支付' WHERE channel_code = 'WECHAT';
UPDATE payment_channel SET channel_name = '本地支付' WHERE channel_code = 'LOCAL';
