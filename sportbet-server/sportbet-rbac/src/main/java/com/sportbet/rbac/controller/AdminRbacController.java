package com.sportbet.rbac.controller;

import com.sportbet.common.result.Result;
import com.sportbet.rbac.domain.dto.DataScopeSaveDTO;
import com.sportbet.rbac.domain.dto.PermissionSaveDTO;
import com.sportbet.rbac.domain.dto.RoleSaveDTO;
import com.sportbet.rbac.domain.dto.UserRoleAssignDTO;
import com.sportbet.rbac.domain.vo.*;
import com.sportbet.rbac.security.RbacSecurityExpressions;
import com.sportbet.rbac.service.RbacService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "AdminRbac", description = "统一权限管理")
@RestController
@RequestMapping("/api/admin/rbac")
public class AdminRbacController {

    private final RbacService rbacService;

    public AdminRbacController(RbacService rbacService) {
        this.rbacService = rbacService;
    }

    @Operation(summary = "当前用户权限上下文")
    @GetMapping("/context")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('OPERATOR') or hasRole('AUDITOR') or hasRole('FINANCE') or hasRole('RISK') or hasRole('CUSTOMER_SERVICE')")
    public Result<RbacContextVO> context() {
        return Result.success(rbacService.loadUserRbacContext(currentUserId(), null));
    }

    @Operation(summary = "角色列表")
    @GetMapping("/role/list")
    @PreAuthorize(RbacSecurityExpressions.VIEW)
    public Result<List<RoleVO>> listRoles() {
        return Result.success(rbacService.listRoles());
    }

    @Operation(summary = "保存角色")
    @PostMapping("/role/save")
    @PreAuthorize(RbacSecurityExpressions.MANAGE)
    public Result<Void> saveRole(@RequestBody RoleSaveDTO dto) {
        rbacService.saveRole(dto);
        return Result.success();
    }

    @Operation(summary = "删除角色")
    @DeleteMapping("/role/{id}")
    @PreAuthorize(RbacSecurityExpressions.MANAGE)
    public Result<Void> deleteRole(@PathVariable Long id) {
        rbacService.deleteRole(id);
        return Result.success();
    }

    @Operation(summary = "权限树")
    @GetMapping("/permission/tree")
    @PreAuthorize(RbacSecurityExpressions.VIEW)
    public Result<List<PermissionVO>> permissionTree() {
        return Result.success(rbacService.listPermissionTree());
    }

    @Operation(summary = "保存权限")
    @PostMapping("/permission/save")
    @PreAuthorize(RbacSecurityExpressions.MANAGE)
    public Result<Void> savePermission(@RequestBody PermissionSaveDTO dto) {
        rbacService.savePermission(dto);
        return Result.success();
    }

    @Operation(summary = "删除权限")
    @DeleteMapping("/permission/{id}")
    @PreAuthorize(RbacSecurityExpressions.MANAGE)
    public Result<Void> deletePermission(@PathVariable Long id) {
        rbacService.deletePermission(id);
        return Result.success();
    }

    @Operation(summary = "数据权限列表")
    @GetMapping("/data-scope/list")
    @PreAuthorize(RbacSecurityExpressions.VIEW)
    public Result<List<DataScopeVO>> listDataScopes(@RequestParam(required = false) Long roleId) {
        return Result.success(rbacService.listDataScopes(roleId));
    }

    @Operation(summary = "保存数据权限")
    @PostMapping("/data-scope/save")
    @PreAuthorize(RbacSecurityExpressions.DATA_SCOPE)
    public Result<Void> saveDataScope(@RequestBody DataScopeSaveDTO dto) {
        rbacService.saveDataScope(dto);
        return Result.success();
    }

    @Operation(summary = "用户角色")
    @GetMapping("/user/{userId}/roles")
    @PreAuthorize(RbacSecurityExpressions.VIEW)
    public Result<UserRoleVO> getUserRoles(@PathVariable Long userId) {
        return Result.success(rbacService.getUserRoles(userId));
    }

    @Operation(summary = "分配用户角色")
    @PostMapping("/user/assign")
    @PreAuthorize(RbacSecurityExpressions.USER_ASSIGN)
    public Result<Void> assignUserRoles(@RequestBody UserRoleAssignDTO dto) {
        rbacService.assignUserRoles(dto);
        return Result.success();
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }
}
