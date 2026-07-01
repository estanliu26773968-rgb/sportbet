package utils;

import config.TestConfig;
import utils.DbClient.MapRow;

public final class RoundWaiter {

    private RoundWaiter() {
    }

    public static MapRow waitOrderSettled(DbClient db, String orderNo) {
        long deadline = System.currentTimeMillis() + TestConfig.SETTLEMENT_TIMEOUT_SEC * 1000L;
        MapRow order = null;
        while (System.currentTimeMillis() < deadline) {
            order = db.findOrderByNo(orderNo);
            if (order != null && order.integer("status") == 2) {
                return order;
            }
            if (order != null && order.integer("status") == 3) {
                return order;
            }
            sleep();
        }
        throw new AssertionError("Order not settled in time: " + orderNo + ", last=" + order);
    }

    public static MapRow waitOrderFrozen(DbClient db, String orderNo) {
        long deadline = System.currentTimeMillis() + TestConfig.SETTLEMENT_TIMEOUT_SEC * 1000L;
        while (System.currentTimeMillis() < deadline) {
            MapRow order = db.findOrderByNo(orderNo);
            if (order != null && order.integer("status") >= 1) {
                return order;
            }
            sleep();
        }
        throw new AssertionError("Order not frozen in time: " + orderNo);
    }

    public static MapRow waitRoundComplete(DbClient db, long roundId) {
        long deadline = System.currentTimeMillis() + TestConfig.SETTLEMENT_TIMEOUT_SEC * 1000L;
        while (System.currentTimeMillis() < deadline) {
            MapRow round = db.findRound(roundId);
            if (round != null && "COMPLETE".equalsIgnoreCase(round.str("status"))) {
                return round;
            }
            sleep();
        }
        throw new AssertionError("Round not complete: " + roundId);
    }

    private static void sleep() {
        try {
            Thread.sleep(TestConfig.POLL_INTERVAL_MS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
    }
}
