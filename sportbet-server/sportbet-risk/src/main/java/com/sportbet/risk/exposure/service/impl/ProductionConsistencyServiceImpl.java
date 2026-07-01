package com.sportbet.risk.exposure.service.impl;

import com.sportbet.risk.exposure.service.ExposureReconcileService;
import com.sportbet.risk.exposure.service.ProductionConsistencyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ProductionConsistencyServiceImpl implements ProductionConsistencyService {

    private final JdbcTemplate jdbcTemplate;
    private final ExposureReconcileService reconcileService;

    public ProductionConsistencyServiceImpl(JdbcTemplate jdbcTemplate,
                                            ExposureReconcileService reconcileService) {
        this.jdbcTemplate = jdbcTemplate;
        this.reconcileService = reconcileService;
    }

    @Override
    public ConsistencyReport enforceInvariants(boolean autoFix) {
        int walletFixed = 0;
        int expFixed = 0;
        int settledFixed = 0;

        if (autoFix) {
            walletFixed = jdbcTemplate.update("""
                    UPDATE wallet_account w
                    INNER JOIN (
                        SELECT user_id, COALESCE(SUM(total_stake), 0) AS expected
                        FROM bet_order WHERE status = 1 GROUP BY user_id
                    ) bo ON bo.user_id = w.user_id
                    SET w.frozen_balance = bo.expected, w.updated_at = NOW()
                    WHERE w.account_type = 'FIAT'
                      AND ABS(w.frozen_balance - bo.expected) > 0.01
                    """);
            walletFixed += jdbcTemplate.update("""
                    UPDATE wallet_account w
                    LEFT JOIN (
                        SELECT user_id, COALESCE(SUM(total_stake), 0) AS expected
                        FROM bet_order WHERE status = 1 GROUP BY user_id
                    ) bo ON bo.user_id = w.user_id
                    SET w.frozen_balance = 0, w.updated_at = NOW()
                    WHERE w.account_type = 'FIAT'
                      AND w.frozen_balance > 0
                      AND bo.user_id IS NULL
                    """);
        }

        if (autoFix) {
            expFixed += jdbcTemplate.update("""
                    UPDATE exposure_reservation er
                    INNER JOIN bet_order bo ON bo.order_no = er.biz_order_no
                    SET er.state = 'COMMITTED', er.updated_at = NOW()
                    WHERE bo.status = 1 AND er.state NOT IN ('COMMITTED', 'RESERVED')
                    """);
            settledFixed += jdbcTemplate.update("""
                    UPDATE exposure_reservation er
                    INNER JOIN bet_order bo ON bo.order_no = er.biz_order_no
                    SET er.state = 'SETTLED', er.release_at = NOW(),
                        er.release_reason = 'CONSISTENCY:auto-fix', er.updated_at = NOW()
                    WHERE bo.status = 2 AND er.state != 'SETTLED'
                    """);
            expFixed += jdbcTemplate.update("""
                    UPDATE exposure_reservation er
                    INNER JOIN bet_order bo ON bo.order_no = er.biz_order_no
                    SET er.state = 'RELEASED', er.release_at = NOW(),
                        er.release_reason = 'CONSISTENCY:cancel', er.updated_at = NOW()
                    WHERE bo.status = 3 AND er.state NOT IN ('RELEASED', 'SETTLED')
                    """);
        }

        int redisFixed = autoFix ? reconcileService.reconcileAllMarkets(true) : 0;

        Long walletBad = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM wallet_account w
                LEFT JOIN (SELECT user_id, SUM(total_stake) s FROM bet_order WHERE status=1 GROUP BY user_id) bo
                    ON bo.user_id = w.user_id
                WHERE w.account_type='FIAT' AND ABS(w.frozen_balance - COALESCE(bo.s,0)) > 0.01
                """, Long.class);
        Long expBad = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM bet_order bo
                JOIN exposure_reservation er ON er.biz_order_no = bo.order_no
                WHERE (bo.status=1 AND er.state NOT IN ('COMMITTED','RESERVED'))
                   OR (bo.status=2 AND er.state != 'SETTLED')
                   OR (bo.status=3 AND er.state NOT IN ('RELEASED','SETTLED'))
                """, Long.class);

        boolean ok = (walletBad == null || walletBad == 0) && (expBad == null || expBad == 0);
        log.info("[CONSISTENCY] enforce walletFixed={} expFixed={} settledFixed={} redisFixed={} ok={}",
                walletFixed, expFixed, settledFixed, redisFixed, ok);
        return new ConsistencyReport(walletFixed, expFixed, settledFixed, redisFixed, ok);
    }
}
