package com.sportbet.user.domain.enums;

import lombok.Getter;

@Getter
public enum DeviceType {

    WEB("WEB", "网页"),
    H5("H5", "移动网页"),
    IOS("IOS", "iOS"),
    ANDROID("ANDROID", "Android"),
    UNKNOWN("UNKNOWN", "未知");

    private final String code;
    private final String desc;

    DeviceType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
