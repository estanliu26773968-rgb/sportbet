package com.sportbet.configcenter.domain.dto;

import lombok.Data;

@Data
public class ConfigSaveDTO {
    private Long id;
    private String configKey;
    private String configValue;
    private String configGroup;
    private String env;
    private String valueType;
    private Integer grayEnabled;
    private String grayValue;
    private String remark;
}
