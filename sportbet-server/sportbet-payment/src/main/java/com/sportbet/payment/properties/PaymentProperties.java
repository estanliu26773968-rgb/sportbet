package com.sportbet.payment.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "sportbet.payment")
public class PaymentProperties {

    /**
     * 开发/联调环境模拟收银台地址（返回给前端的 payUrl 前缀）
     */
    private String mockPayBaseUrl = "http://127.0.0.1:3000/pay/mock";
}
