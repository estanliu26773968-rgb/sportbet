package com.sportbet.user.service.impl;

import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.exception.BizException;
import com.sportbet.user.domain.dto.ChangePasswordDTO;
import com.sportbet.user.domain.dto.RegisterDTO;
import com.sportbet.user.domain.dto.UpdateProfileDTO;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.domain.entity.UserProfile;
import com.sportbet.user.domain.enums.KycStatus;
import com.sportbet.user.domain.enums.UserRole;
import com.sportbet.user.domain.enums.UserStatus;
import com.sportbet.user.domain.vo.ProfileVO;
import com.sportbet.user.domain.vo.RegisterVO;
import com.sportbet.user.domain.vo.UserVO;
import com.sportbet.user.mapper.UserMapper;
import com.sportbet.user.mapper.UserProfileMapper;
import com.sportbet.user.service.UserService;
import com.sportbet.user.util.InviteCodeUtil;
import com.sportbet.user.util.PasswordUtil;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.service.WalletAccountService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final UserProfileMapper userProfileMapper;
    private final PasswordEncoder passwordEncoder;
    private final WalletAccountService walletAccountService;

    public UserServiceImpl(UserMapper userMapper,
                           UserProfileMapper userProfileMapper,
                           PasswordEncoder passwordEncoder,
                           WalletAccountService walletAccountService) {
        this.userMapper = userMapper;
        this.userProfileMapper = userProfileMapper;
        this.passwordEncoder = passwordEncoder;
        this.walletAccountService = walletAccountService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RegisterVO register(RegisterDTO request) {
        PasswordUtil.validateStrength(request.getPassword());

        if (userMapper.selectByUsername(request.getUsername()) != null) {
            throw new BizException(ResultCodeEnum.USERNAME_EXISTS);
        }
        if (StringUtils.hasText(request.getPhone()) && userMapper.selectByPhone(request.getPhone()) != null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "手机号已注册");
        }

        Long inviterId = null;
        if (StringUtils.hasText(request.getInviteCode())) {
            User inviter = userMapper.selectByInviteCode(request.getInviteCode());
            if (inviter == null) {
                throw new BizException(ResultCodeEnum.PARAM_ERROR, "邀请码无效");
            }
            inviterId = inviter.getId();
        }

        User user = new User();
        user.setTenantId(TenantContext.getTenantId());
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setPhone(StringUtils.hasText(request.getPhone()) ? request.getPhone() : null);
        user.setInviteCode(generateUniqueInviteCode());
        user.setInviterId(inviterId);
        user.setKycStatus(KycStatus.NOT_SUBMITTED.getCode());
        user.setStatus(UserStatus.NORMAL.getCode());
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);

        UserProfile profile = new UserProfile();
        profile.setUserId(user.getId());
        profile.setRole(UserRole.USER.getCode());
        profile.setNickname(request.getUsername());
        profile.setCreatedAt(LocalDateTime.now());
        profile.setUpdatedAt(LocalDateTime.now());
        userProfileMapper.insert(profile);

        initWalletAccounts(user.getId());

        return RegisterVO.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .build();
    }

    private void initWalletAccounts(Long userId) {
        walletAccountService.getOrCreateAccount(userId, AccountType.FIAT, "CNY", null);
        walletAccountService.getOrCreateAccount(userId, AccountType.USDT, "USDT", null);
    }

    private String generateUniqueInviteCode() {
        for (int i = 0; i < 10; i++) {
            String code = InviteCodeUtil.generate();
            if (userMapper.selectByInviteCode(code) == null) {
                return code;
            }
        }
        throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "邀请码生成失败");
    }

    @Override
    public User findByAccount(String account) {
        return userMapper.selectByAccount(account);
    }

    @Override
    public User getById(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCodeEnum.USER_NOT_FOUND);
        }
        return user;
    }

    @Override
    public UserVO getUserInfo(Long userId) {
        User user = getById(userId);
        UserProfile profile = userProfileMapper.selectByUserId(userId);
        return toUserVO(user, profile);
    }

    @Override
    public ProfileVO getProfile(Long userId) {
        User user = getById(userId);
        UserProfile profile = userProfileMapper.selectByUserId(userId);
        return toProfileVO(user, profile);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProfileVO updateProfile(Long userId, UpdateProfileDTO request) {
        User user = getById(userId);
        UserProfile profile = userProfileMapper.selectByUserId(userId);
        if (profile == null) {
            throw new BizException(ResultCodeEnum.USER_NOT_FOUND, "用户资料不存在");
        }

        if (StringUtils.hasText(request.getNickname())) {
            user.setNickname(request.getNickname());
            profile.setNickname(request.getNickname());
        }
        if (StringUtils.hasText(request.getAvatarUrl())) {
            user.setAvatarUrl(request.getAvatarUrl());
            profile.setAvatarUrl(request.getAvatarUrl());
        }
        if (request.getGender() != null) {
            profile.setGender(request.getGender());
        }
        if (request.getBirthday() != null) {
            profile.setBirthday(request.getBirthday());
        }
        if (request.getBio() != null) {
            profile.setBio(request.getBio());
        }

        user.setUpdatedAt(LocalDateTime.now());
        profile.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        userProfileMapper.updateById(profile);

        return toProfileVO(user, profile);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(Long userId, ChangePasswordDTO request) {
        User user = getById(userId);
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new BizException(ResultCodeEnum.PASSWORD_ERROR, "旧密码错误");
        }
        PasswordUtil.validateStrength(request.getNewPassword());
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Override
    public void updateLastLogin(Long userId, String loginIp) {
        User user = new User();
        user.setId(userId);
        user.setLastLoginAt(LocalDateTime.now());
        user.setLastLoginIp(loginIp);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Override
    public boolean verifyPassword(User user, String rawPassword) {
        return passwordEncoder.matches(rawPassword, user.getPasswordHash());
    }

    private UserVO toUserVO(User user, UserProfile profile) {
        return UserVO.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .phone(user.getPhone())
                .email(user.getEmail())
                .nickname(profile != null && profile.getNickname() != null ? profile.getNickname() : user.getNickname())
                .avatarUrl(profile != null && profile.getAvatarUrl() != null ? profile.getAvatarUrl() : user.getAvatarUrl())
                .role(profile != null ? profile.getRole() : UserRole.USER.getCode())
                .kycStatus(user.getKycStatus())
                .status(user.getStatus())
                .inviteCode(user.getInviteCode())
                .lastLoginAt(user.getLastLoginAt())
                .build();
    }

    private ProfileVO toProfileVO(User user, UserProfile profile) {
        return ProfileVO.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .role(profile != null ? profile.getRole() : UserRole.USER.getCode())
                .nickname(profile != null && profile.getNickname() != null ? profile.getNickname() : user.getNickname())
                .avatarUrl(profile != null && profile.getAvatarUrl() != null ? profile.getAvatarUrl() : user.getAvatarUrl())
                .phone(user.getPhone())
                .email(user.getEmail())
                .gender(profile != null ? profile.getGender() : null)
                .birthday(profile != null ? profile.getBirthday() : null)
                .bio(profile != null ? profile.getBio() : null)
                .kycStatus(user.getKycStatus())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
