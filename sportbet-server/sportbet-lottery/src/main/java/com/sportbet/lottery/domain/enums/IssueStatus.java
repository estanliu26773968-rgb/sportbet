package com.sportbet.lottery.domain.enums;

import lombok.Getter;

@Getter
public enum IssueStatus {

    ON_SALE(0, "销售中"),
    CLOSED(1, "已截止"),
    DRAWN(2, "已开奖"),
    SETTLING(3, "结算中"),
    SETTLED(4, "已结算");

    private final int code;
    private final String desc;

    IssueStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static IssueStatus fromCode(int code) {
        for (IssueStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return ON_SALE;
    }
}
