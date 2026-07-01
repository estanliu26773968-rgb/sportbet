package com.sportbet.user.util;

import com.sportbet.user.domain.enums.DeviceType;
import org.springframework.util.StringUtils;

public final class DeviceTypeUtil {

    private DeviceTypeUtil() {
    }

    public static DeviceType parse(String userAgent) {
        if (!StringUtils.hasText(userAgent)) {
            return DeviceType.UNKNOWN;
        }
        String ua = userAgent.toLowerCase();
        if (ua.contains("iphone") || ua.contains("ipad")) {
            return DeviceType.IOS;
        }
        if (ua.contains("android")) {
            return DeviceType.ANDROID;
        }
        if (ua.contains("mobile")) {
            return DeviceType.H5;
        }
        return DeviceType.WEB;
    }
}
