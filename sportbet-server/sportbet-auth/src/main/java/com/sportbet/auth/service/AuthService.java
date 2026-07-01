package com.sportbet.auth.service;

import com.sportbet.user.domain.dto.LoginDTO;
import com.sportbet.user.domain.dto.RegisterDTO;
import com.sportbet.user.domain.vo.LoginVO;
import com.sportbet.user.domain.vo.RegisterVO;

public interface AuthService {

    RegisterVO register(RegisterDTO request);

    LoginVO login(LoginDTO request, String loginIp, String userAgent);

    void logout(Long userId, String accessToken);
}
