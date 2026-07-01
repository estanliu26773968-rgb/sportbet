package com.sportbet.message.security;

public final class MessageSecurityExpressions {

    private MessageSecurityExpressions() {
    }

    public static final String READ =
            "hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('AUDITOR') or hasRole('FINANCE')";
    public static final String WRITE = "hasRole('ADMIN') or hasRole('OPERATOR')";
    public static final String SEND = "hasRole('ADMIN') or hasRole('OPERATOR')";
}
