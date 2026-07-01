package com.sportbet.user.service;

import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.user.domain.dto.ChangePasswordDTO;
import com.sportbet.user.domain.dto.RegisterDTO;
import com.sportbet.user.domain.dto.UpdateProfileDTO;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.domain.entity.UserProfile;
import com.sportbet.user.domain.enums.UserRole;
import com.sportbet.user.domain.enums.UserStatus;
import com.sportbet.user.domain.vo.ProfileVO;
import com.sportbet.user.domain.vo.RegisterVO;
import com.sportbet.user.domain.vo.UserVO;
import com.sportbet.user.mapper.UserMapper;
import com.sportbet.user.mapper.UserProfileMapper;
import com.sportbet.user.service.impl.UserServiceImpl;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.service.WalletAccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private UserProfileMapper userProfileMapper;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private WalletAccountService walletAccountService;

    @InjectMocks
    private UserServiceImpl userService;

    private User user;
    private UserProfile profile;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1001L);
        user.setUsername("player001");
        user.setPasswordHash("encoded");
        user.setStatus(UserStatus.NORMAL.getCode());
        user.setKycStatus(0);
        user.setInviteCode("INV12345");
        user.setCreatedAt(LocalDateTime.now());

        profile = new UserProfile();
        profile.setId(2001L);
        profile.setUserId(1001L);
        profile.setRole(UserRole.USER.getCode());
        profile.setNickname("player001");
    }

    @Test
    void register_success() {
        RegisterDTO request = new RegisterDTO();
        request.setUsername("newuser");
        request.setPassword("Abc12345");

        when(userMapper.selectByUsername("newuser")).thenReturn(null);
        when(passwordEncoder.encode("Abc12345")).thenReturn("encoded-pass");
        when(userMapper.selectByInviteCode(any())).thenReturn(null);
        doAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(3001L);
            return 1;
        }).when(userMapper).insert(any(User.class));

        RegisterVO result = userService.register(request);

        assertEquals(3001L, result.getUserId());
        assertEquals("newuser", result.getUsername());

        verify(userProfileMapper).insert(any(UserProfile.class));
        verify(walletAccountService).getOrCreateAccount(3001L, AccountType.FIAT, "CNY", null);
        verify(walletAccountService).getOrCreateAccount(3001L, AccountType.USDT, "USDT", null);
    }

    @Test
    void register_duplicateUsername() {
        RegisterDTO request = new RegisterDTO();
        request.setUsername("player001");
        request.setPassword("Abc12345");

        when(userMapper.selectByUsername("player001")).thenReturn(user);

        BizException ex = assertThrows(BizException.class, () -> userService.register(request));
        assertEquals(ResultCodeEnum.USERNAME_EXISTS.getCode(), ex.getCode());
        verify(userMapper, never()).insert(any());
    }

    @Test
    void verifyPassword_match() {
        when(passwordEncoder.matches("Abc12345", "encoded")).thenReturn(true);
        assertEquals(true, userService.verifyPassword(user, "Abc12345"));
    }

    @Test
    void changePassword_success() {
        ChangePasswordDTO request = new ChangePasswordDTO();
        request.setOldPassword("Abc12345");
        request.setNewPassword("Xyz98765");

        when(userMapper.selectById(1001L)).thenReturn(user);
        when(passwordEncoder.matches("Abc12345", "encoded")).thenReturn(true);
        when(passwordEncoder.encode("Xyz98765")).thenReturn("new-encoded");

        userService.changePassword(1001L, request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).updateById(captor.capture());
        assertEquals("new-encoded", captor.getValue().getPasswordHash());
    }

    @Test
    void changePassword_wrongOldPassword() {
        ChangePasswordDTO request = new ChangePasswordDTO();
        request.setOldPassword("wrong");
        request.setNewPassword("Xyz98765");

        when(userMapper.selectById(1001L)).thenReturn(user);
        when(passwordEncoder.matches("wrong", "encoded")).thenReturn(false);

        BizException ex = assertThrows(BizException.class,
                () -> userService.changePassword(1001L, request));
        assertEquals(ResultCodeEnum.PASSWORD_ERROR.getCode(), ex.getCode());
    }

    @Test
    void getUserInfo_success() {
        when(userMapper.selectById(1001L)).thenReturn(user);
        when(userProfileMapper.selectByUserId(1001L)).thenReturn(profile);

        UserVO vo = userService.getUserInfo(1001L);

        assertEquals(1001L, vo.getUserId());
        assertEquals("player001", vo.getUsername());
        assertEquals(UserRole.USER.getCode(), vo.getRole());
    }

    @Test
    void updateProfile_success() {
        UpdateProfileDTO request = new UpdateProfileDTO();
        request.setNickname("newNick");
        request.setAvatarUrl("https://cdn/avatar.png");

        when(userMapper.selectById(1001L)).thenReturn(user);
        when(userProfileMapper.selectByUserId(1001L)).thenReturn(profile);

        ProfileVO vo = userService.updateProfile(1001L, request);

        assertEquals("newNick", vo.getNickname());
        assertEquals("https://cdn/avatar.png", vo.getAvatarUrl());
        verify(userMapper).updateById(any(User.class));
        verify(userProfileMapper).updateById(any(UserProfile.class));
    }

    @Test
    void getById_notFound() {
        when(userMapper.selectById(999L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> userService.getById(999L));
        assertEquals(ResultCodeEnum.USER_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void register_withInviteCode() {
        RegisterDTO request = new RegisterDTO();
        request.setUsername("invited");
        request.setPassword("Abc12345");
        request.setInviteCode("INV12345");

        User inviter = new User();
        inviter.setId(900L);

        when(userMapper.selectByUsername("invited")).thenReturn(null);
        when(userMapper.selectByInviteCode("INV12345")).thenReturn(inviter);
        when(passwordEncoder.encode("Abc12345")).thenReturn("encoded-pass");
        doAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(4001L);
            return 1;
        }).when(userMapper).insert(any(User.class));

        RegisterVO result = userService.register(request);

        assertEquals(4001L, result.getUserId());
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        assertEquals(900L, captor.getValue().getInviterId());
    }

    @Test
    void updateLastLogin_success() {
        userService.updateLastLogin(1001L, "10.0.0.1");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).updateById(captor.capture());
        assertEquals(1001L, captor.getValue().getId());
        assertEquals("10.0.0.1", captor.getValue().getLastLoginIp());
        assertNotNull(captor.getValue().getLastLoginAt());
    }

    @Test
    void findByAccount_delegatesToMapper() {
        when(userMapper.selectByAccount("player001")).thenReturn(user);
        assertEquals(user, userService.findByAccount("player001"));
    }

}
