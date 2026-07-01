package com.sportbet.user.util;

import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;

import java.util.regex.Pattern;

public final class PasswordUtil {

    private static final Pattern PASSWORD_PATTERN =
            Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,}$");

    private PasswordUtil() {
    }

    public static void validateStrength(String password) {
        if (password == null || !PASSWORD_PATTERN.matcher(password).matches()) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "密码至少8位且包含大小写字母和数字");
        }
    }
}
