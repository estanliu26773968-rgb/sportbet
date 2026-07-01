package com.sportbet.rbac.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.rbac.datascope.DataScopeContext;
import com.sportbet.rbac.domain.dto.*;
import com.sportbet.rbac.domain.entity.*;
import com.sportbet.rbac.domain.enums.DataScopeTypeEnum;
import com.sportbet.rbac.domain.enums.PermissionTypeEnum;
import com.sportbet.rbac.domain.vo.*;
import com.sportbet.rbac.mapper.*;
import com.sportbet.rbac.service.RbacService;
import com.sportbet.rbac.support.RbacAuthSupport;
import com.sportbet.user.domain.entity.UserProfile;
import com.sportbet.user.mapper.UserProfileMapper;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RbacServiceImpl implements RbacService {

    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysDataScopeMapper dataScopeMapper;
    private final UserProfileMapper userProfileMapper;
    private final RbacAuthSupport rbacAuthSupport;
    private final JdbcTemplate jdbcTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public RbacServiceImpl(SysRoleMapper roleMapper,
                           SysPermissionMapper permissionMapper,
                           SysRolePermissionMapper rolePermissionMapper,
                           SysUserRoleMapper userRoleMapper,
                           SysDataScopeMapper dataScopeMapper,
                           UserProfileMapper userProfileMapper,
                           @Lazy RbacAuthSupport rbacAuthSupport,
                           JdbcTemplate jdbcTemplate,
                           SnowflakeIdGenerator snowflakeIdGenerator) {
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
        this.rolePermissionMapper = rolePermissionMapper;
        this.userRoleMapper = userRoleMapper;
        this.dataScopeMapper = dataScopeMapper;
        this.userProfileMapper = userProfileMapper;
        this.rbacAuthSupport = rbacAuthSupport;
        this.jdbcTemplate = jdbcTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @Override
    public List<RoleVO> listRoles() {
        return roleMapper.selectList(new LambdaQueryWrapper<SysRoleEntity>()
                        .orderByAsc(SysRoleEntity::getSortOrder))
                .stream().map(this::toRoleVO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void saveRole(RoleSaveDTO dto) {
        SysRoleEntity entity;
        if (dto.getId() != null) {
            entity = roleMapper.selectById(dto.getId());
            if (entity == null) throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        } else {
            entity = new SysRoleEntity();
            entity.setId(snowflakeIdGenerator.nextId());
            entity.setCreateTime(LocalDateTime.now());
        }
        entity.setRoleCode(dto.getRoleCode());
        entity.setRoleName(dto.getRoleName());
        entity.setRoleType(StringUtils.hasText(dto.getRoleType()) ? dto.getRoleType() : "CUSTOM");
        entity.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        entity.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
        entity.setRemark(dto.getRemark() != null ? dto.getRemark() : "");
        entity.setUpdateTime(LocalDateTime.now());
        if (dto.getId() != null) {
            roleMapper.updateById(entity);
        } else {
            roleMapper.insert(entity);
        }
        if (dto.getPermissionIds() != null) {
            rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermissionEntity>()
                    .eq(SysRolePermissionEntity::getRoleId, entity.getId()));
            for (Long permId : dto.getPermissionIds()) {
                SysRolePermissionEntity rp = new SysRolePermissionEntity();
                rp.setId(snowflakeIdGenerator.nextId());
                rp.setRoleId(entity.getId());
                rp.setPermissionId(permId);
                rp.setCreateTime(LocalDateTime.now());
                rolePermissionMapper.insert(rp);
            }
        }
    }

    @Override
    @Transactional
    public void deleteRole(Long id) {
        roleMapper.deleteById(id);
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermissionEntity>()
                .eq(SysRolePermissionEntity::getRoleId, id));
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRoleEntity>()
                .eq(SysUserRoleEntity::getRoleId, id));
        dataScopeMapper.delete(new LambdaQueryWrapper<SysDataScopeEntity>()
                .eq(SysDataScopeEntity::getRoleId, id));
    }

    @Override
    public List<PermissionVO> listPermissionTree() {
        List<SysPermissionEntity> all = permissionMapper.selectList(
                new LambdaQueryWrapper<SysPermissionEntity>().orderByAsc(SysPermissionEntity::getSortOrder));
        Map<Long, PermissionVO> map = new LinkedHashMap<>();
        for (SysPermissionEntity e : all) {
            map.put(e.getId(), toPermissionVO(e));
        }
        List<PermissionVO> roots = new ArrayList<>();
        for (PermissionVO vo : map.values()) {
            if (vo.getParentId() == null || vo.getParentId() == 0) {
                roots.add(vo);
            } else {
                PermissionVO parent = map.get(vo.getParentId());
                if (parent != null) {
                    if (parent.getChildren() == null) parent.setChildren(new ArrayList<>());
                    parent.getChildren().add(vo);
                } else {
                    roots.add(vo);
                }
            }
        }
        return roots;
    }

    @Override
    @Transactional
    public void savePermission(PermissionSaveDTO dto) {
        SysPermissionEntity entity;
        if (dto.getId() != null) {
            entity = permissionMapper.selectById(dto.getId());
            if (entity == null) throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        } else {
            entity = new SysPermissionEntity();
            entity.setId(snowflakeIdGenerator.nextId());
            entity.setCreateTime(LocalDateTime.now());
        }
        entity.setPermissionCode(dto.getPermissionCode());
        entity.setPermissionName(dto.getPermissionName());
        entity.setModule(dto.getModule());
        entity.setPermissionType(dto.getPermissionType());
        entity.setParentId(dto.getParentId() != null ? dto.getParentId() : 0L);
        entity.setRoutePath(dto.getRoutePath() != null ? dto.getRoutePath() : "");
        entity.setIcon(dto.getIcon() != null ? dto.getIcon() : "");
        entity.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
        entity.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        entity.setUpdateTime(LocalDateTime.now());
        if (dto.getId() != null) {
            permissionMapper.updateById(entity);
        } else {
            permissionMapper.insert(entity);
        }
    }

    @Override
    @Transactional
    public void deletePermission(Long id) {
        permissionMapper.deleteById(id);
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermissionEntity>()
                .eq(SysRolePermissionEntity::getPermissionId, id));
    }

    @Override
    public List<DataScopeVO> listDataScopes(Long roleId) {
        LambdaQueryWrapper<SysDataScopeEntity> w = new LambdaQueryWrapper<>();
        if (roleId != null) w.eq(SysDataScopeEntity::getRoleId, roleId);
        return dataScopeMapper.selectList(w).stream().map(this::toDataScopeVO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void saveDataScope(DataScopeSaveDTO dto) {
        SysDataScopeEntity entity = null;
        if (dto.getId() != null) {
            entity = dataScopeMapper.selectById(dto.getId());
        }
        if (entity == null) {
            entity = dataScopeMapper.selectOne(new LambdaQueryWrapper<SysDataScopeEntity>()
                    .eq(SysDataScopeEntity::getRoleId, dto.getRoleId())
                    .eq(SysDataScopeEntity::getResourceType, dto.getResourceType())
                    .last("LIMIT 1"));
        }
        boolean isNew = entity == null;
        if (isNew) {
            entity = new SysDataScopeEntity();
            entity.setId(snowflakeIdGenerator.nextId());
            entity.setCreateTime(LocalDateTime.now());
        }
        entity.setRoleId(dto.getRoleId());
        entity.setResourceType(dto.getResourceType());
        entity.setScopeType(dto.getScopeType());
        entity.setScopeValue(dto.getScopeValue());
        entity.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        entity.setUpdateTime(LocalDateTime.now());
        if (isNew) {
            dataScopeMapper.insert(entity);
        } else {
            dataScopeMapper.updateById(entity);
        }
    }

    @Override
    public UserRoleVO getUserRoles(Long userId) {
        UserRoleVO vo = new UserRoleVO();
        vo.setUserId(userId);
        List<String> names = jdbcTemplate.queryForList(
                "SELECT username FROM users WHERE id = ? LIMIT 1", String.class, userId);
        vo.setUsername(names.isEmpty() ? "" : names.get(0));

        List<SysUserRoleEntity> userRoles = userRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRoleEntity>().eq(SysUserRoleEntity::getUserId, userId));
        List<RoleVO> roles = new ArrayList<>();
        for (SysUserRoleEntity ur : userRoles) {
            SysRoleEntity role = roleMapper.selectById(ur.getRoleId());
            if (role != null) {
                RoleVO rv = toRoleVO(role);
                roles.add(rv);
                if (ur.getIsPrimary() != null && ur.getIsPrimary() == 1) {
                    vo.setPrimaryRoleCode(role.getRoleCode());
                }
            }
        }
        if (!StringUtils.hasText(vo.getPrimaryRoleCode()) && !roles.isEmpty()) {
            vo.setPrimaryRoleCode(roles.get(0).getRoleCode());
        }
        vo.setRoles(roles);
        return vo;
    }

    @Override
    @Transactional
    public void assignUserRoles(UserRoleAssignDTO dto) {
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRoleEntity>()
                .eq(SysUserRoleEntity::getUserId, dto.getUserId()));
        if (dto.getRoleIds() == null || dto.getRoleIds().isEmpty()) {
            rbacAuthSupport.refreshUserCache(dto.getUserId());
            return;
        }
        String primaryRoleCode = null;
        for (Long roleId : dto.getRoleIds()) {
            SysUserRoleEntity ur = new SysUserRoleEntity();
            ur.setId(snowflakeIdGenerator.nextId());
            ur.setUserId(dto.getUserId());
            ur.setRoleId(roleId);
            ur.setIsPrimary(dto.getPrimaryRoleId() != null && dto.getPrimaryRoleId().equals(roleId) ? 1 : 0);
            ur.setCreateTime(LocalDateTime.now());
            userRoleMapper.insert(ur);
            if (ur.getIsPrimary() == 1) {
                SysRoleEntity role = roleMapper.selectById(roleId);
                if (role != null) primaryRoleCode = role.getRoleCode();
            }
        }
        if (primaryRoleCode == null) {
            SysRoleEntity role = roleMapper.selectById(dto.getRoleIds().get(0));
            if (role != null) primaryRoleCode = role.getRoleCode();
        }
        if (primaryRoleCode != null) {
            UserProfile profile = userProfileMapper.selectByUserId(dto.getUserId());
            if (profile != null) {
                profile.setRole(primaryRoleCode);
                userProfileMapper.updateById(profile);
            }
        }
        rbacAuthSupport.refreshUserCache(dto.getUserId());
    }

    @Override
    public RbacContextVO loadUserRbacContext(Long userId, String fallbackRole) {
        RbacContextVO ctx = new RbacContextVO();
        ctx.setUserId(userId);

        List<SysUserRoleEntity> userRoles = userRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRoleEntity>().eq(SysUserRoleEntity::getUserId, userId));

        List<String> roleCodes = new ArrayList<>();
        Set<Long> roleIds = new LinkedHashSet<>();
        String primaryRole = fallbackRole;

        if (!userRoles.isEmpty()) {
            for (SysUserRoleEntity ur : userRoles) {
                roleIds.add(ur.getRoleId());
                SysRoleEntity role = roleMapper.selectById(ur.getRoleId());
                if (role != null && role.getStatus() == 1) {
                    roleCodes.add(role.getRoleCode());
                    if (ur.getIsPrimary() != null && ur.getIsPrimary() == 1) {
                        primaryRole = role.getRoleCode();
                    }
                }
            }
        } else if (StringUtils.hasText(fallbackRole)) {
            roleCodes.add(fallbackRole);
            SysRoleEntity role = roleMapper.selectOne(new LambdaQueryWrapper<SysRoleEntity>()
                    .eq(SysRoleEntity::getRoleCode, fallbackRole).last("LIMIT 1"));
            if (role != null) roleIds.add(role.getId());
        }

        if (!StringUtils.hasText(primaryRole) && !roleCodes.isEmpty()) {
            primaryRole = roleCodes.get(0);
        }

        ctx.setPrimaryRoleCode(primaryRole);
        ctx.setRoleCodes(roleCodes);

        Set<String> permCodes = new LinkedHashSet<>();
        if (roleCodes.contains("SUPER_ADMIN")) {
            permCodes.addAll(permissionMapper.selectList(null).stream()
                    .map(SysPermissionEntity::getPermissionCode).collect(Collectors.toSet()));
        } else {
            for (Long roleId : roleIds) {
                List<SysRolePermissionEntity> rps = rolePermissionMapper.selectList(
                        new LambdaQueryWrapper<SysRolePermissionEntity>().eq(SysRolePermissionEntity::getRoleId, roleId));
                for (SysRolePermissionEntity rp : rps) {
                    SysPermissionEntity perm = permissionMapper.selectById(rp.getPermissionId());
                    if (perm != null && perm.getStatus() == 1) {
                        permCodes.add(perm.getPermissionCode());
                    }
                }
            }
            if (permCodes.isEmpty() && StringUtils.hasText(fallbackRole)) {
                permCodes.addAll(resolveLegacyRolePermissions(fallbackRole));
            }
        }
        ctx.setPermissions(new ArrayList<>(permCodes));
        ctx.setMenus(buildMenus(ctx.getPermissions()));

        Map<String, String> dataScopes = new LinkedHashMap<>();
        for (Long roleId : roleIds) {
            List<SysDataScopeEntity> scopes = dataScopeMapper.selectList(
                    new LambdaQueryWrapper<SysDataScopeEntity>()
                            .eq(SysDataScopeEntity::getRoleId, roleId).eq(SysDataScopeEntity::getStatus, 1));
            for (SysDataScopeEntity ds : scopes) {
                dataScopes.putIfAbsent(ds.getResourceType(), ds.getScopeType());
            }
        }
        if (dataScopes.isEmpty()) {
            dataScopes.put("ALL", "ALL");
        }
        ctx.setDataScopes(dataScopes);
        return ctx;
    }

    @Override
    public List<MenuVO> buildMenus(List<String> permissionCodes) {
        if (permissionCodes == null || permissionCodes.isEmpty()) {
            return Collections.emptyList();
        }
        Set<String> codeSet = new HashSet<>(permissionCodes);
        List<SysPermissionEntity> menus = permissionMapper.selectList(
                new LambdaQueryWrapper<SysPermissionEntity>()
                        .eq(SysPermissionEntity::getPermissionType, PermissionTypeEnum.MENU.name())
                        .eq(SysPermissionEntity::getStatus, 1)
                        .orderByAsc(SysPermissionEntity::getSortOrder));

        Map<Long, MenuVO> map = new LinkedHashMap<>();
        for (SysPermissionEntity p : menus) {
            if (!codeSet.contains(p.getPermissionCode()) && !hasParentPermission(p, codeSet, menus)) {
                continue;
            }
            MenuVO m = new MenuVO();
            m.setId(p.getId());
            m.setTitle(p.getPermissionName());
            m.setPath(p.getRoutePath());
            m.setIcon(p.getIcon());
            m.setPermissionCode(p.getPermissionCode());
            map.put(p.getId(), m);
        }
        List<MenuVO> roots = new ArrayList<>();
        for (SysPermissionEntity p : menus) {
            MenuVO m = map.get(p.getId());
            if (m == null) continue;
            if (p.getParentId() == null || p.getParentId() == 0 || !map.containsKey(p.getParentId())) {
                roots.add(m);
            } else {
                MenuVO parent = map.get(p.getParentId());
                if (parent != null) {
                    if (parent.getChildren() == null) parent.setChildren(new ArrayList<>());
                    parent.getChildren().add(m);
                }
            }
        }
        return roots;
    }

    @Override
    public DataScopeContext.ScopeParam buildDataScopeParam(Long userId, String resourceType) {
        RbacContextVO ctx = loadUserRbacContext(userId, null);
        DataScopeContext.ScopeParam param = new DataScopeContext.ScopeParam();
        param.setUserId(userId);
        param.setResourceType(resourceType);

        if (ctx.getRoleCodes() != null && ctx.getRoleCodes().contains("SUPER_ADMIN")) {
            param.setScopeType("ALL");
            param.setSkip(true);
            return param;
        }

        String scopeType = "ALL";
        String scopeValue = null;
        if (ctx.getDataScopes() != null) {
            if (ctx.getDataScopes().containsKey("ALL")) {
                scopeType = ctx.getDataScopes().get("ALL");
            }
            if (ctx.getDataScopes().containsKey(resourceType)) {
                scopeType = ctx.getDataScopes().get(resourceType);
            }
        }

        List<Long> roleIds = userRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRoleEntity>().eq(SysUserRoleEntity::getUserId, userId))
                .stream().map(SysUserRoleEntity::getRoleId).collect(Collectors.toList());
        for (Long roleId : roleIds) {
            SysDataScopeEntity ds = dataScopeMapper.selectOne(new LambdaQueryWrapper<SysDataScopeEntity>()
                    .eq(SysDataScopeEntity::getRoleId, roleId)
                    .eq(SysDataScopeEntity::getResourceType, resourceType)
                    .eq(SysDataScopeEntity::getStatus, 1).last("LIMIT 1"));
            if (ds != null) {
                scopeType = ds.getScopeType();
                scopeValue = ds.getScopeValue();
                break;
            }
        }
        param.setScopeType(scopeType);
        param.setScopeValue(scopeValue);
        if ("ALL".equalsIgnoreCase(scopeType)) {
            param.setSkip(true);
        }
        return param;
    }

    private boolean hasParentPermission(SysPermissionEntity p, Set<String> codes, List<SysPermissionEntity> all) {
        if (p.getParentId() == null || p.getParentId() == 0) return false;
        return all.stream().anyMatch(x -> x.getId().equals(p.getParentId()) && codes.contains(x.getPermissionCode()));
    }

    private List<String> resolveLegacyRolePermissions(String role) {
        SysRoleEntity sysRole = roleMapper.selectOne(new LambdaQueryWrapper<SysRoleEntity>()
                .eq(SysRoleEntity::getRoleCode, role).last("LIMIT 1"));
        if (sysRole == null) return Collections.emptyList();
        List<SysRolePermissionEntity> rps = rolePermissionMapper.selectList(
                new LambdaQueryWrapper<SysRolePermissionEntity>().eq(SysRolePermissionEntity::getRoleId, sysRole.getId()));
        return rps.stream().map(rp -> {
            SysPermissionEntity p = permissionMapper.selectById(rp.getPermissionId());
            return p != null ? p.getPermissionCode() : null;
        }).filter(Objects::nonNull).collect(Collectors.toList());
    }

    private RoleVO toRoleVO(SysRoleEntity e) {
        RoleVO vo = new RoleVO();
        vo.setId(e.getId());
        vo.setRoleCode(e.getRoleCode());
        vo.setRoleName(e.getRoleName());
        vo.setRoleType(e.getRoleType());
        vo.setStatus(e.getStatus());
        vo.setStatusLabel(e.getStatus() == 1 ? "启用" : "禁用");
        vo.setSortOrder(e.getSortOrder());
        vo.setRemark(e.getRemark());
        vo.setCreateTime(e.getCreateTime());
        List<SysRolePermissionEntity> rps = rolePermissionMapper.selectList(
                new LambdaQueryWrapper<SysRolePermissionEntity>().eq(SysRolePermissionEntity::getRoleId, e.getId()));
        vo.setPermissionIds(rps.stream().map(SysRolePermissionEntity::getPermissionId).collect(Collectors.toList()));
        return vo;
    }

    private PermissionVO toPermissionVO(SysPermissionEntity e) {
        PermissionVO vo = new PermissionVO();
        vo.setId(e.getId());
        vo.setPermissionCode(e.getPermissionCode());
        vo.setPermissionName(e.getPermissionName());
        vo.setModule(e.getModule());
        vo.setPermissionType(e.getPermissionType());
        vo.setParentId(e.getParentId());
        vo.setRoutePath(e.getRoutePath());
        vo.setIcon(e.getIcon());
        vo.setSortOrder(e.getSortOrder());
        vo.setStatus(e.getStatus());
        vo.setCreateTime(e.getCreateTime());
        return vo;
    }

    private DataScopeVO toDataScopeVO(SysDataScopeEntity e) {
        DataScopeVO vo = new DataScopeVO();
        vo.setId(e.getId());
        vo.setRoleId(e.getRoleId());
        SysRoleEntity role = roleMapper.selectById(e.getRoleId());
        if (role != null) {
            vo.setRoleCode(role.getRoleCode());
            vo.setRoleName(role.getRoleName());
        }
        vo.setResourceType(e.getResourceType());
        vo.setScopeType(e.getScopeType());
        try {
            vo.setScopeTypeLabel(DataScopeTypeEnum.valueOf(e.getScopeType()).getLabel());
        } catch (Exception ex) {
            vo.setScopeTypeLabel(e.getScopeType());
        }
        vo.setScopeValue(e.getScopeValue());
        vo.setStatus(e.getStatus());
        vo.setUpdateTime(e.getUpdateTime());
        return vo;
    }
}
