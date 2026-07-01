package com.sportbet.risk.device.service;

public interface UserDeviceService {

    void upsertDeviceLog(Long userId, String deviceId, String clientIp);
}
