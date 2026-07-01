package com.sportbet.rbac.domain.vo;

import lombok.Data;

import java.util.List;

@Data
public class MenuVO {
    private Long id;
    private String title;
    private String path;
    private String icon;
    private String permissionCode;
    private List<MenuVO> children;
}
