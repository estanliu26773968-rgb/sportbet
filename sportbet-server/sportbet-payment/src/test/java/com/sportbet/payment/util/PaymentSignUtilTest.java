package com.sportbet.payment.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentSignUtilTest {

    private static final String API_KEY = "sportbet-alipay-secret-key";

    @Test
    void verifyCallbackSign_acceptsCanonicalAndPlainAmount() {
        String signedWithPlain = PaymentSignUtil.sign(API_KEY,
                PaymentSignUtil.buildSignContent("MCH_ALIPAY", "RO001", "THIRD001",
                        "100.0", "SUCCESS", "1718000000"));

        assertTrue(PaymentSignUtil.verifyCallbackSign(
                API_KEY, "MCH_ALIPAY", "RO001", "THIRD001",
                new BigDecimal("100.0000"), "SUCCESS", "1718000000", signedWithPlain));
    }
}
