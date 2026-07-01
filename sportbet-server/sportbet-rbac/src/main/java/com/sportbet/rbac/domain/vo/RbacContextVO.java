package com.sportbet.rbac.domain.vo;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class RbacContextVO {
    private Long userId;
    private String primaryRoleCode;
    private List<String> roleCodes;
    private List<String> permissions;
    private List<MenuVO> menus;
    private Map<String, String> dataScopes;
}
