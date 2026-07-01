package com.sportbet.common.tenant;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;

import java.util.Set;

public class SportBetTenantLineHandler implements TenantLineHandler {

    private static final Set<String> IGNORE_TABLES = Set.of(
            "sys_tenant", "tenant_brand", "tenant_config", "feature_toggle",
            "campaign_definition", "campaign_execution_log", "settlement_batch", "settlement_item",
            "i18n_message", "tenant_currency", "gateway_ip_whitelist", "gateway_api_key",
            "gateway_rate_limit_rule", "observability_alert_rule", "config_center", "gray_release_rule",
            "sys_role", "sys_permission", "sys_role_permission", "sys_user_role", "sys_data_scope",
            "event_outbox", "mq_consume_log", "fund_audit_trace", "risk_decision_log",
            "risk_rule", "risk_blacklist", "risk_score_record",
            // 尚未加 tenant_id 的存量表，避免业务 SQL 报错
            "user_profile", "wallet_ledger", "wallet_freeze", "login_log",
            "recharge_order", "withdraw_order", "payment_channel", "payment_callback",
            "match_info", "odds_info", "bet_detail", "slot_spin_record", "lottery_order",
            "lottery_issue", "lottery_chase", "lottery_settlement", "lottery_bet_line", "lottery_result",
            "slot_symbol_config", "slot_payline_config", "slot_result", "slot_payout_log",
            "activity", "activity_record", "reward_record", "turnover_statistics", "check_in_record",
            "vip_level", "vip_user", "vip_growth_record", "vip_reward_record", "vip_privilege",
            "vip_growth_config", "vip_risk_record",
            "message", "message_template", "message_user_status", "message_push_log", "message_broadcast_task",
            "dashboard_financial_snapshot", "dashboard_product_metrics", "dashboard_realtime_metrics",
            "dashboard_daily_snapshot", "dashboard_risk_snapshot",
            "finance_transfer_record", "finance_daily_report", "finance_monthly_report",
            "finance_manual_adjust", "finance_recharge_audit", "finance_withdraw_audit",
            "finance_risk_monitor",
            "usdt_recharge", "usdt_withdraw", "usdt_address",
            "third_game_bet_order", "reward_issue_record",
            "account_change_log", "agent", "agent_info", "agent_relation", "commission_record",
            // Casino BJ/RL child tables (no tenant_id column; tenant on parent order)
            "blackjack_hand", "blackjack_action_log", "roulette_bet_item", "roulette_spin_result",
            "dragontiger_bet_item", "dragontiger_result",
            // Legacy casino tables (no tenant_id; BJ/RL use blackjack_table / roulette_table with tenant_id)
            "casino_provider", "casino_table", "casino_game_session", "casino_bet_order", "casino_settlement"
    );

    @Override
    public Expression getTenantId() {
        return new LongValue(TenantContext.getTenantId());
    }

    @Override
    public String getTenantIdColumn() {
        return "tenant_id";
    }

    @Override
    public boolean ignoreTable(String tableName) {
        if (tableName == null) {
            return true;
        }
        return IGNORE_TABLES.contains(tableName.toLowerCase());
    }
}
