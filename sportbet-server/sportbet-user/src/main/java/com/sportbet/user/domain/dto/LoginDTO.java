package com.sportbet.user.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "用户登录请求")
public class LoginDTO {

    @NotBlank(message = "账号不能为空")
    @Schema(description = "用户名/手机号/邮箱", example = "player001")
    private String account;

    @NotBlank(message = "密码不能为空")
    @Schema(description = "密码", example = "Abc12345")
    private String password;
}
