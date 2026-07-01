package com.sportbet.rbac.service;

import com.sportbet.rbac.datascope.DataScopeContext;
import com.sportbet.rbac.domain.dto.*;
import com.sportbet.rbac.domain.vo.*;

import java.util.List;

public interface RbacService {

    List<RoleVO> listRoles();

    void saveRole(RoleSaveDTO dto);

    void deleteRole(Long id);

    List<PermissionVO> listPermissionTree();

    void savePermission(PermissionSaveDTO dto);

    void deletePermission(Long id);

    List<DataScopeVO> listDataScopes(Long roleId);

    void saveDataScope(DataScopeSaveDTO dto);

    UserRoleVO getUserRoles(Long userId);

    void assignUserRoles(UserRoleAssignDTO dto);

    RbacContextVO loadUserRbacContext(Long userId, String fallbackRole);

    List<MenuVO> buildMenus(List<String> permissionCodes);

    DataScopeContext.ScopeParam buildDataScopeParam(Long userId, String resourceType);
}
