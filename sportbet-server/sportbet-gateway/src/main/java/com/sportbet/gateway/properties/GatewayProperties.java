package com.sportbet.gateway.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "sportbet.gateway")
public class GatewayProperties {
    private boolean enabled = true;
    private int globalRateLimitQps = 200;
    private boolean ipBlacklistEnabled = true;
    private boolean signatureEnabled = false;
    private String signatureSecret = "sportbet-gateway-sign-secret";
    private String apiVersionHeader = "X-Api-Version";
    private String defaultApiVersion = "v1";
    private boolean accessLogEnabled = true;
    private String tenantHeader = "X-Tenant-Id";
    private boolean tenantValidationEnabled = true;
    private boolean apiVersionCheckEnabled = true;
    private boolean ipWhitelistEnabled = true;
    private boolean wafEnabled = true;
    private boolean dynamicRateLimitEnabled = true;
}
