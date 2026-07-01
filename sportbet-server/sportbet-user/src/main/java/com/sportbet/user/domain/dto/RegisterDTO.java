package com.sportbet.user.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "用户注册请求")
public class RegisterDTO {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 4, max = 20, message = "用户名长度4-20位")
    @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "用户名只能包含字母数字下划线")
    @Schema(description = "用户名", example = "player001")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Schema(description = "密码", example = "Abc12345")
    private String password;

    @Schema(description = "手机号（预留）", example = "13800138000")
    private String phone;

    @Schema(description = "邀请码（可选）", example = "INV12345")
    private String inviteCode;
}
