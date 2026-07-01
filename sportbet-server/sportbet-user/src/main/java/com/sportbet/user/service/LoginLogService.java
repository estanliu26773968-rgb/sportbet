package com.sportbet.user.service;

import com.sportbet.user.domain.entity.LoginLog;
import com.sportbet.user.domain.enums.DeviceType;
import com.sportbet.user.domain.enums.LoginStatus;

public interface LoginLogService {

    void record(Long userId, String username, String loginIp, String userAgent,
                DeviceType deviceType, LoginStatus status, String failReason);
}
