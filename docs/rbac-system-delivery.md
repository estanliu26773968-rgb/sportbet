# 统一权限系统（RBAC + 数据权限）— 交付文档

## 概述

构建企业级 RBAC + 数据权限体系，解决多模块权限割裂、数据越权风险。完全兼容 finance/vip/agent/message/dashboard 等现有模块。

## 数据库设计

| 表名 | 说明 |
|------|------|
| `sys_role` | 角色（SUPER_ADMIN/ADMIN/FINANCE/RISK/OPERATOR/AUDITOR/CUSTOMER_SERVICE） |
| `sys_permission` | 权限点（MENU/BUTTON/API） |
| `sys_role_permission` | 角色-权限关联 |
| `sys_user_role` | 用户-角色关联 |
| `sys_data_scope` | 数据权限配置 |

**SQL：** `deploy/mysql/init/18-init-rbac.sql`

## 后端模块

**模块：** `sportbet-server/sportbet-rbac`

```
sportbet-rbac/
├── controller/AdminRbacController.java
├── service/RbacService.java + impl
├── security/
│   ├── SecurityService.java          → @Component("ss") hasPerm()
│   └── RbacSecurityExpressions.java
├── datascope/
│   ├── DataScope.java                → 注解
│   ├── DataScopeContext.java         → ThreadLocal
│   ├── DataScopeAspect.java          → AOP
│   ├── DataScopeSqlBuilder.java      → SQL拼接
│   └── DataScopeInnerInterceptor.java → MyBatis拦截器
├── support/RbacAuthSupport.java      → JWT权限加载
├── support/RbacRedisCache.java
└── domain/entity|dto|vo|enums|mapper
```

## 接口权限

```java
@PreAuthorize("@ss.hasPerm('finance:withdraw:audit')")
```

兼容现有 `hasRole('ADMIN')` 表达式，JWT Filter 同时加载 ROLE_* 和权限码。

## 数据权限

```java
@DataScope(resource = ResourceTypeEnum.FINANCE, userAlias = "u", agentAlias = "a")
public PageResult<...> list(...) { ... }
```

自动拼接 SQL：
- `ALL` — 不限制
- `SELF` — `user_id = 当前用户`
- `AGENT_LINE` — `agent_path LIKE '...%'`
- `VIP_LEVEL` — `user_id IN (SELECT ... FROM vip_user WHERE level_code IN (...))`
- `CUSTOM` — `user_id IN (...)`

## API

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/admin/rbac/context` | 当前用户权限上下文 |
| GET | `/api/admin/rbac/role/list` | 角色列表 |
| POST | `/api/admin/rbac/role/save` | 保存角色 |
| GET | `/api/admin/rbac/permission/tree` | 权限树 |
| POST | `/api/admin/rbac/user/assign` | 分配用户角色 |
| GET | `/api/admin/rbac/data-scope/list` | 数据权限列表 |
| POST | `/api/admin/rbac/data-scope/save` | 保存数据权限 |

## 前端

| 页面 | 路径 |
|------|------|
| 角色管理 | `/system/role` |
| 权限管理 | `/system/permission` |
| 用户管理 | `/system/user-role` |
| 数据权限 | `/system/data-scope` |

### Vue 权限能力

- `stores/permission.js` — 权限状态
- `v-permission="'finance:withdraw:audit'"` — 按钮权限
- 动态菜单 — 登录返回 `menus`，Sidebar 优先使用
- 路由守卫 — `meta.permission` 校验

## 角色体系

| 角色 | 说明 |
|------|------|
| SUPER_ADMIN | 超级管理员，全部权限 |
| ADMIN | 平台管理员 |
| FINANCE | 财务审核/报表 |
| RISK | 风控监控 |
| OPERATOR | 运营配置 |
| AUDITOR | 只读审计 |
| CUSTOMER_SERVICE | 客服查询 |

## 向后兼容

- `user_profile.role` 保留为主角色
- 无 `sys_user_role` 记录时，按 `user_profile.role` 映射权限
- 现有 `*SecurityExpressions` 继续有效
- 登录响应新增 `permissions`、`roleCodes`、`menus`

## 部署

1. 执行 SQL：`deploy/mysql/init/18-init-rbac.sql`
2. 编译：`mvn -pl sportbet-rbac -am compile`
3. 为管理员分配角色：
   ```sql
   INSERT INTO sys_user_role (id, user_id, role_id, is_primary) VALUES (199001, {userId}, 180001, 1);
   UPDATE user_profile SET role='SUPER_ADMIN' WHERE user_id={userId};
   ```
4. 重启 API，重新登录后台
