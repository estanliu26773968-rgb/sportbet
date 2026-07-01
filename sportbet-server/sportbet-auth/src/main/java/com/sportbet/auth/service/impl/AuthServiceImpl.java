package com.sportbet.auth.service.impl;

import com.sportbet.auth.properties.JwtProperties;
import com.sportbet.auth.provider.JwtTokenProvider;
import com.sportbet.auth.service.AuthService;
import com.sportbet.auth.service.LoginAttemptService;
import com.sportbet.auth.service.TokenService;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.security.RoleNormalizer;
import com.sportbet.common.exception.BizException;
import com.sportbet.user.domain.dto.LoginDTO;
import com.sportbet.user.domain.dto.RegisterDTO;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.domain.entity.UserProfile;
import com.sportbet.user.domain.enums.DeviceType;
import com.sportbet.user.domain.enums.LoginStatus;
import com.sportbet.user.domain.enums.UserRole;
import com.sportbet.user.domain.enums.UserStatus;
import com.sportbet.user.domain.vo.LoginVO;
import com.sportbet.user.domain.vo.RegisterVO;
import com.sportbet.user.domain.vo.UserVO;
import com.sportbet.user.mapper.UserProfileMapper;
import com.sportbet.rbac.domain.vo.RbacContextVO;
import com.sportbet.rbac.service.RbacService;
import com.sportbet.rbac.support.RbacAuthSupport;
import com.sportbet.rbac.support.RbacRedisCache;
import com.sportbet.user.service.LoginLogService;
import com.sportbet.user.service.UserService;
import com.sportbet.user.util.DeviceTypeUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserService userService;
    private final UserProfileMapper userProfileMapper;
    private final JwtTokenProvider jwtTokenProvider;
    private final JwtProperties jwtProperties;
    private final TokenService tokenService;
    private final LoginAttemptService loginAttemptService;
    private final LoginLogService loginLogService;
    private final RbacService rbacService;
    private final RbacRedisCache rbacRedisCache;
    private final RbacAuthSupport rbacAuthSupport;

    public AuthServiceImpl(UserService userService,
                           UserProfileMapper userProfileMapper,
                           JwtTokenProvider jwtTokenProvider,
                           JwtProperties jwtProperties,
                           TokenService tokenService,
                           LoginAttemptService loginAttemptService,
                           LoginLogService loginLogService,
                           RbacService rbacService,
                           RbacRedisCache rbacRedisCache,
                           RbacAuthSupport rbacAuthSupport) {
        this.userService = userService;
        this.userProfileMapper = userProfileMapper;
        this.jwtTokenProvider = jwtTokenProvider;
        this.jwtProperties = jwtProperties;
        this.tokenService = tokenService;
        this.loginAttemptService = loginAttemptService;
        this.loginLogService = loginLogService;
        this.rbacService = rbacService;
        this.rbacRedisCache = rbacRedisCache;
        this.rbacAuthSupport = rbacAuthSupport;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RegisterVO register(RegisterDTO request) {
        return userService.register(request);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO login(LoginDTO request, String loginIp, String userAgent) {
        loginAttemptService.checkLocked(request.getAccount());
        DeviceType deviceType = DeviceTypeUtil.parse(userAgent);

        User user = userService.findByAccount(request.getAccount());
        if (user == null) {
            loginAttemptService.onLoginFail(request.getAccount());
            loginLogService.record(null, request.getAccount(), loginIp, userAgent,
                    deviceType, LoginStatus.FAIL, "用户不存在");
            throw new BizException(ResultCodeEnum.PASSWORD_ERROR);
        }

        if (user.getStatus() != null && user.getStatus() != UserStatus.NORMAL.getCode()) {
            loginLogService.record(user.getId(), user.getUsername(), loginIp, userAgent,
                    deviceType, LoginStatus.FAIL, "账号已冻结或禁用");
            throw new BizException(ResultCodeEnum.ACCOUNT_FROZEN);
        }

        if (!userService.verifyPassword(user, request.getPassword())) {
            loginAttemptService.onLoginFail(request.getAccount());
            loginLogService.record(user.getId(), user.getUsername(), loginIp, userAgent,
                    deviceType, LoginStatus.FAIL, "密码错误");
            throw new BizException(ResultCodeEnum.PASSWORD_ERROR);
        }

        loginAttemptService.onLoginSuccess(request.getAccount());
        userService.updateLastLogin(user.getId(), loginIp);
        loginLogService.record(user.getId(), user.getUsername(), loginIp, userAgent,
                deviceType, LoginStatus.SUCCESS, null);

        UserProfile profile = userProfileMapper.selectByUserId(user.getId());
        String role = RoleNormalizer.normalize(
                profile != null ? profile.getRole() : UserRole.USER.getCode());

        String accessToken = jwtTokenProvider.createAccessToken(user.getId(), user.getUsername(), role);
        String refreshToken = jwtTokenProvider.createRefreshToken(user.getId(), user.getUsername());
        tokenService.saveSession(user.getId(), accessToken, jwtProperties.getAccessTokenExpire());

        RbacContextVO rbacContext = rbacService.loadUserRbacContext(user.getId(), role);
        rbacRedisCache.cacheContext(user.getId(), rbacContext);
        rbacAuthSupport.loadAuthorities(user.getId(), role);

        UserVO userInfo = userService.getUserInfo(user.getId());
        userInfo.setPermissions(rbacContext.getPermissions());
        userInfo.setRoleCodes(rbacContext.getRoleCodes());
        userInfo.setMenus(rbacContext.getMenus());

        return LoginVO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(jwtProperties.getAccessTokenExpire())
                .userInfo(userInfo)
                .build();
    }

    @Override
    public void logout(Long userId, String accessToken) {
        tokenService.invalidateSession(userId, accessToken);
        tokenService.blacklistToken(accessToken, jwtProperties.getAccessTokenExpire());
    }
}
