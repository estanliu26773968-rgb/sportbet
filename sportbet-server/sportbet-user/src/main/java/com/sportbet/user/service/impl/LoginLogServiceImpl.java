package com.sportbet.user.service.impl;

import com.sportbet.user.domain.entity.LoginLog;
import com.sportbet.user.domain.enums.DeviceType;
import com.sportbet.user.domain.enums.LoginStatus;
import com.sportbet.user.mapper.LoginLogMapper;
import com.sportbet.user.service.LoginLogService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class LoginLogServiceImpl implements LoginLogService {

    private final LoginLogMapper loginLogMapper;

    public LoginLogServiceImpl(LoginLogMapper loginLogMapper) {
        this.loginLogMapper = loginLogMapper;
    }

    @Override
    public void record(Long userId, String username, String loginIp, String userAgent,
                       DeviceType deviceType, LoginStatus status, String failReason) {
        LoginLog log = new LoginLog();
        log.setUserId(userId);
        log.setUsername(username);
        log.setLoginIp(loginIp);
        log.setUserAgent(userAgent);
        log.setDeviceType(deviceType.getCode());
        log.setLoginStatus(status.getCode());
        log.setFailReason(failReason);
        log.setLoginAt(LocalDateTime.now());
        loginLogMapper.insert(log);
    }
}
