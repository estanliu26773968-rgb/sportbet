package com.sportbet.configcenter.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ConfigVO {
    private Long id;
    private String configKey;
    private String configValue;
    private String configGroup;
    private String env;
    private String valueType;
    private Integer grayEnabled;
    private String grayValue;
    private Integer version;
    private String remark;
    private LocalDateTime updateTime;
}
