package com.sportbet.user.service;

import com.sportbet.user.domain.dto.ChangePasswordDTO;
import com.sportbet.user.domain.dto.RegisterDTO;
import com.sportbet.user.domain.dto.UpdateProfileDTO;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.domain.vo.ProfileVO;
import com.sportbet.user.domain.vo.RegisterVO;
import com.sportbet.user.domain.vo.UserVO;

public interface UserService {

    RegisterVO register(RegisterDTO request);

    User findByAccount(String account);

    User getById(Long userId);

    UserVO getUserInfo(Long userId);

    ProfileVO getProfile(Long userId);

    ProfileVO updateProfile(Long userId, UpdateProfileDTO request);

    void changePassword(Long userId, ChangePasswordDTO request);

    void updateLastLogin(Long userId, String loginIp);

    boolean verifyPassword(User user, String rawPassword);
}
