package com.sportbet.payment.util;

import com.sportbet.payment.domain.enums.RechargeOrderStatus;
import com.sportbet.payment.domain.enums.WithdrawOrderStatus;

public final class PaymentStatusMapper {

    private PaymentStatusMapper() {
    }

    public static String toDepositStatus(Integer code) {
        if (code == null) {
            return "PENDING";
        }
        RechargeOrderStatus status = RechargeOrderStatus.fromCode(code);
        return switch (status) {
            case SUCCESS -> "SUCCESS";
            case FAIL, TIMEOUT -> "FAILED";
            default -> "PENDING";
        };
    }

    public static String toWithdrawStatus(Integer code) {
        if (code == null) {
            return "PROCESSING";
        }
        WithdrawOrderStatus status = WithdrawOrderStatus.fromCode(code);
        return switch (status) {
            case SUCCESS -> "SUCCESS";
            case REJECTED, FAILED -> "FAILED";
            default -> "PROCESSING";
        };
    }
}
