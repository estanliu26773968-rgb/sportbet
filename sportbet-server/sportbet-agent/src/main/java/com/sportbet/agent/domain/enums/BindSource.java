package com.sportbet.agent.domain.enums;

import lombok.Getter;

@Getter
public enum BindSource {

    INVITE("INVITE"),
    ADMIN("ADMIN");

    private final String code;

    BindSource(String code) {
        this.code = code;
    }
}
