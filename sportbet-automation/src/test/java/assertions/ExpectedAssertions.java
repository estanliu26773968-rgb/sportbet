package assertions;

import data.ExpectedResultParser.ParsedExpected;
import io.qameta.allure.Step;
import org.assertj.core.api.Assertions;
import utils.DbClient.MapRow;

import java.math.BigDecimal;
import java.util.Map;

public final class ExpectedAssertions {

    public static final BigDecimal TOL = new BigDecimal("0.0001");

    private ExpectedAssertions() {
    }

    @Step("Assert API order fields from expectedResult")
    public static void assertOrder(Map<String, Object> orderApi, ParsedExpected expected) {
        if (expected.settleResult != null) {
            Assertions.assertThat(String.valueOf(orderApi.get("settleResult")))
                    .isEqualToIgnoringCase(expected.settleResult);
        }
        if (expected.netAmount != null) {
            assertDecimalEquals("netAmount", toDecimal(orderApi.get("netAmount")), expected.netAmount);
        }
        if (expected.totalPayout != null || expected.winAmount != null) {
            BigDecimal win = toDecimal(orderApi.get("winAmount"));
            BigDecimal target = expected.totalPayout != null ? expected.totalPayout : expected.winAmount;
            assertDecimalEquals("winAmount", win, target);
        }
        if (expected.totalStake != null) {
            assertDecimalEquals("totalStake", toDecimal(orderApi.get("totalStake")), expected.totalStake);
        }
        if (expected.expectSettledStatus) {
            Assertions.assertThat(orderApi.get("status")).isEqualTo(2);
        }
    }

    @Step("Assert DB order + finance from expectedResult")
    public static void assertDbOrderAndFinance(MapRow orderRow,
                                               MapRow roundRow,
                                               ParsedExpected expected,
                                               MapRow freezeRow,
                                               MapRow settleLedger,
                                               int outboxFreezeCount) {
        if (expected.roundResult != null && roundRow != null) {
            Assertions.assertThat(roundRow.str("result")).isEqualToIgnoringCase(expected.roundResult);
        }
        if (expected.settleResult != null) {
            Assertions.assertThat(orderRow.str("settle_result")).isEqualToIgnoringCase(expected.settleResult);
        }
        if (expected.netAmount != null) {
            assertDecimalEquals("net_amount", orderRow.decimal("net_amount"), expected.netAmount);
        }
        if (expected.totalPayout != null || expected.winAmount != null || expected.payout != null) {
            BigDecimal target = firstNonNull(expected.totalPayout, expected.winAmount, expected.payout);
            assertDecimalEquals("win_amount", orderRow.decimal("win_amount"), target);
        }
        if (expected.totalStake != null) {
            assertDecimalEquals("total_stake", orderRow.decimal("total_stake"), expected.totalStake);
        }
        if (expected.expectOutboxFreeze) {
            Assertions.assertThat(outboxFreezeCount).isGreaterThan(0);
        }
        if (expected.expectNoOutboxFreeze) {
            Assertions.assertThat(outboxFreezeCount).isZero();
        }
        if (expected.expectFrozenStatus) {
            Assertions.assertThat(orderRow.integer("status")).isEqualTo(1);
            Assertions.assertThat(orderRow.get("freeze_ledger_id")).isNotNull();
        }
        if (expected.expectSettledStatus) {
            Assertions.assertThat(orderRow.integer("status")).isEqualTo(2);
        }
        if (expected.expectCancelledStatus) {
            Assertions.assertThat(orderRow.integer("status")).isEqualTo(3);
        }
        if (freezeRow != null && orderRow.decimal("total_stake") != null) {
            assertDecimalEquals("freeze.amount", freezeRow.decimal("amount"), orderRow.decimal("total_stake"));
        }
        if (settleLedger != null && orderRow.decimal("win_amount") != null && expected.expectCasinoSettle) {
            assertDecimalEquals("ledger.amount", settleLedger.decimal("amount"), orderRow.decimal("win_amount"));
        }
        if (expected.luckySix != null && roundRow != null) {
            Assertions.assertThat(roundRow.integer("lucky_six")).isEqualTo(expected.luckySix ? 1 : 0);
        }
    }

    public static void assertDecimalEquals(String field, BigDecimal actual, BigDecimal expected) {
        Assertions.assertThat(actual)
                .as(field)
                .isCloseTo(expected, Assertions.within(TOL));
    }

    private static BigDecimal toDecimal(Object value) {
        return value == null ? BigDecimal.ZERO : new BigDecimal(value.toString());
    }

    private static BigDecimal firstNonNull(BigDecimal... values) {
        for (BigDecimal v : values) {
            if (v != null) {
                return v;
            }
        }
        return null;
    }
}
