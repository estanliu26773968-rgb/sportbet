-- ============================================================
-- 34-init-payment.sql
-- APP 端充值/提现模块 DDL 增强
-- ============================================================

-- recharge_order: 增加 channel 冗余字段与 success_at
ALTER TABLE recharge_order
    ADD COLUMN channel VARCHAR(32) DEFAULT NULL COMMENT '支付渠道编码（BANK/ALIPAY等）' AFTER channel_id,
    ADD COLUMN success_at DATETIME DEFAULT NULL COMMENT '充值成功时间' AFTER paid_at;

-- withdraw_order: 增加 success_at
ALTER TABLE withdraw_order
    ADD COLUMN success_at DATETIME DEFAULT NULL COMMENT '提现成功时间' AFTER paid_at;

-- 充值订单索引增强
CREATE INDEX IF NOT EXISTS idx_recharge_user_created ON recharge_order (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_recharge_channel ON recharge_order (channel);

-- 提现订单索引增强
CREATE INDEX IF NOT EXISTS idx_withdraw_user_created ON withdraw_order (user_id, created_at DESC);

-- 确保 order_no 唯一（幂等保障）
-- uk_order_no 已在 01-init-db.sql 创建，此处仅补充注释
ALTER TABLE recharge_order COMMENT = '用户充值订单表（APP充值）';
ALTER TABLE withdraw_order COMMENT = '用户提现订单表（APP提现）';
