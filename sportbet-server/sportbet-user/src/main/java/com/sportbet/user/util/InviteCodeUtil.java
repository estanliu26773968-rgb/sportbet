package com.sportbet.user.util;

import cn.hutool.core.util.RandomUtil;

public final class InviteCodeUtil {

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private InviteCodeUtil() {
    }

    public static String generate() {
        return RandomUtil.randomString(CHARS, 8);
    }
}
