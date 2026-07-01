package com.sportbet.rbac.domain.dto;

import lombok.Data;

@Data
public class DataScopeSaveDTO {
    private Long id;
    private Long roleId;
    private String resourceType;
    private String scopeType;
    private String scopeValue;
    private Integer status;
}
