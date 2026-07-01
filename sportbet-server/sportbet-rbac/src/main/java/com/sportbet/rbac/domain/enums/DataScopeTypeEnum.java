package com.sportbet.rbac.domain.enums;

import lombok.Getter;

@Getter
public enum DataScopeTypeEnum {
    ALL("全部数据"),
    SELF("本人数据"),
    DEPT("本部门数据"),
    AGENT_LINE("指定代理线"),
    VIP_LEVEL("VIP层级"),
    CUSTOM("自定义");

    private final String label;

    DataScopeTypeEnum(String label) {
        this.label = label;
    }
}
