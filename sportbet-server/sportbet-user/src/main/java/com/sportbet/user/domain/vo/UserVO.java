package com.sportbet.user.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@Schema(description = "用户基本信息")
public class UserVO {

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "头像")
    private String avatarUrl;

    @Schema(description = "角色")
    private String role;

    @Schema(description = "KYC状态")
    private Integer kycStatus;

    @Schema(description = "账号状态")
    private Integer status;

    @Schema(description = "邀请码")
    private String inviteCode;

    @Schema(description = "最后登录时间")
    private LocalDateTime lastLoginAt;

    @Schema(description = "权限码列表")
    private List<String> permissions;

    @Schema(description = "角色码列表")
    private List<String> roleCodes;

    @Schema(description = "动态菜单")
    private List<?> menus;
}
