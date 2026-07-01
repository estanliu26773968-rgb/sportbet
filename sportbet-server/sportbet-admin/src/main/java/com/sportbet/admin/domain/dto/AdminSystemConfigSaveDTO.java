package com.sportbet.admin.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AdminSystemConfigSaveDTO {

    @NotBlank(message = "配置键不能为空")
    private String configKey;

    private String description;

    @NotBlank(message = "配置内容不能为空")
    private String configJson;
}
