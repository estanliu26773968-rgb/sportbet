package com.sportbet.auth.service;

import com.sportbet.auth.properties.JwtProperties;
import com.sportbet.auth.provider.JwtTokenProvider;
import com.sportbet.auth.service.impl.AuthServiceImpl;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.rbac.domain.vo.RbacContextVO;
import com.sportbet.rbac.service.RbacService;
import com.sportbet.rbac.support.RbacAuthSupport;
import com.sportbet.rbac.support.RbacRedisCache;
import com.sportbet.user.domain.dto.LoginDTO;
import com.sportbet.user.domain.dto.RegisterDTO;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.domain.entity.UserProfile;
import com.sportbet.user.domain.enums.UserRole;
import com.sportbet.user.domain.enums.UserStatus;
import com.sportbet.user.domain.vo.LoginVO;
import com.sportbet.user.domain.vo.RegisterVO;
import com.sportbet.user.domain.vo.UserVO;
import com.sportbet.user.mapper.UserProfileMapper;
import com.sportbet.user.service.LoginLogService;
import com.sportbet.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserService userService;
    @Mock
    private UserProfileMapper userProfileMapper;
    @Mock
    private JwtTokenProvider jwtTokenProvider;
    @Mock
    private JwtProperties jwtProperties;
    @Mock
    private TokenService tokenService;
    @Mock
    private LoginAttemptService loginAttemptService;
    @Mock
    private LoginLogService loginLogService;
    @Mock
    private RbacService rbacService;
    @Mock
    private RbacRedisCache rbacRedisCache;
    @Mock
    private RbacAuthSupport rbacAuthSupport;

    @InjectMocks
    private AuthServiceImpl authService;

    private User user;
    private UserProfile profile;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1001L);
        user.setUsername("player001");
        user.setPasswordHash("hash");
        user.setStatus(UserStatus.NORMAL.getCode());

        profile = new UserProfile();
        profile.setUserId(1001L);
        profile.setRole(UserRole.USER.getCode());
    }

    @Test
    void register_success() {
        RegisterDTO request = new RegisterDTO();
        request.setUsername("player001");
        request.setPassword("Abc12345");

        RegisterVO expected = RegisterVO.builder().userId(1001L).username("player001").build();
        when(userService.register(request)).thenReturn(expected);

        RegisterVO result = authService.register(request);

        assertEquals(1001L, result.getUserId());
        verify(userService).register(request);
    }

    @Test
    void login_success() {
        LoginDTO request = new LoginDTO();
        request.setAccount("player001");
        request.setPassword("Abc12345");

        doNothing().when(loginAttemptService).checkLocked("player001");
        when(userService.findByAccount("player001")).thenReturn(user);
        when(userService.verifyPassword(user, "Abc12345")).thenReturn(true);
        when(userProfileMapper.selectByUserId(1001L)).thenReturn(profile);
        when(jwtTokenProvider.createAccessToken(1001L, "player001", UserRole.USER.getCode()))
                .thenReturn("access-token");
        when(jwtTokenProvider.createRefreshToken(1001L, "player001")).thenReturn("refresh-token");
        when(jwtProperties.getAccessTokenExpire()).thenReturn(900L);
        when(userService.getUserInfo(1001L)).thenReturn(UserVO.builder().userId(1001L).username("player001").build());
        RbacContextVO rbacContext = new RbacContextVO();
        when(rbacService.loadUserRbacContext(1001L, UserRole.USER.getCode())).thenReturn(rbacContext);

        LoginVO result = authService.login(request, "127.0.0.1", "Mozilla/5.0");

        assertNotNull(result.getAccessToken());
        assertEquals("access-token", result.getAccessToken());
        assertEquals(900L, result.getExpiresIn());
        verify(tokenService).saveSession(1001L, "access-token", 900L);
        verify(loginAttemptService).onLoginSuccess("player001");
        verify(loginLogService).record(eq(1001L), eq("player001"), anyString(), anyString(), any(), any(), eq(null));
    }

    @Test
    void login_passwordError() {
        LoginDTO request = new LoginDTO();
        request.setAccount("player001");
        request.setPassword("WrongPass1");

        doNothing().when(loginAttemptService).checkLocked("player001");
        when(userService.findByAccount("player001")).thenReturn(user);
        when(userService.verifyPassword(user, "WrongPass1")).thenReturn(false);

        BizException ex = assertThrows(BizException.class,
                () -> authService.login(request, "127.0.0.1", "Mozilla/5.0"));

        assertEquals(ResultCodeEnum.PASSWORD_ERROR.getCode(), ex.getCode());
        verify(loginAttemptService).onLoginFail("player001");
        verify(tokenService, never()).saveSession(anyLong(), anyString(), anyLong());
    }

    @Test
    void login_userNotFound() {
        LoginDTO request = new LoginDTO();
        request.setAccount("unknown");
        request.setPassword("Abc12345");

        doNothing().when(loginAttemptService).checkLocked("unknown");
        when(userService.findByAccount("unknown")).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> authService.login(request, "127.0.0.1", "Mozilla/5.0"));

        assertEquals(ResultCodeEnum.PASSWORD_ERROR.getCode(), ex.getCode());
        verify(loginAttemptService).onLoginFail("unknown");
    }

    @Test
    void login_accountFrozen() {
        user.setStatus(UserStatus.FROZEN.getCode());
        LoginDTO request = new LoginDTO();
        request.setAccount("player001");
        request.setPassword("Abc12345");

        doNothing().when(loginAttemptService).checkLocked("player001");
        when(userService.findByAccount("player001")).thenReturn(user);

        BizException ex = assertThrows(BizException.class,
                () -> authService.login(request, "127.0.0.1", "Mozilla/5.0"));

        assertEquals(ResultCodeEnum.ACCOUNT_FROZEN.getCode(), ex.getCode());
        verify(tokenService, never()).saveSession(anyLong(), anyString(), anyLong());
    }

    @Test
    void logout_invalidatesSession() {
        when(jwtProperties.getAccessTokenExpire()).thenReturn(900L);

        authService.logout(1001L, "access-token");

        verify(tokenService).invalidateSession(1001L, "access-token");
        verify(tokenService).blacklistToken("access-token", 900L);
    }

    @Test
    void login_lockedAccount() {
        LoginDTO request = new LoginDTO();
        request.setAccount("player001");
        request.setPassword("Abc12345");

        org.mockito.Mockito.doThrow(new BizException(ResultCodeEnum.ACCOUNT_LOCKED))
                .when(loginAttemptService).checkLocked("player001");

        BizException ex = assertThrows(BizException.class,
                () -> authService.login(request, "127.0.0.1", "Mozilla/5.0"));

        assertEquals(ResultCodeEnum.ACCOUNT_LOCKED.getCode(), ex.getCode());
    }
}
