package com.sportbet.user.controller;

import com.sportbet.common.result.Result;
import com.sportbet.user.domain.dto.ChangePasswordDTO;
import com.sportbet.user.domain.dto.UpdateProfileDTO;
import com.sportbet.user.domain.vo.ProfileVO;
import com.sportbet.user.domain.vo.UserVO;
import com.sportbet.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "User", description = "用户中心接口")
@RestController
@RequestMapping("/api/user")
@PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "获取个人资料")
    @GetMapping("/profile")
    public Result<ProfileVO> profile() {
        return Result.success(userService.getProfile(currentUserId()));
    }

    @Operation(summary = "修改个人资料")
    @PutMapping("/profile")
    public Result<ProfileVO> updateProfile(@Valid @RequestBody UpdateProfileDTO request) {
        return Result.success(userService.updateProfile(currentUserId(), request));
    }

    @Operation(summary = "修改密码")
    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordDTO request) {
        userService.changePassword(currentUserId(), request);
        return Result.success();
    }

    @Operation(summary = "获取用户基本信息")
    @GetMapping("/info")
    public Result<UserVO> info() {
        return Result.success(userService.getUserInfo(currentUserId()));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new IllegalStateException("未登录");
        }
        return Long.parseLong(authentication.getPrincipal().toString());
    }
}
