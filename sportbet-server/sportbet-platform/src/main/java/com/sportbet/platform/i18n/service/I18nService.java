package com.sportbet.platform.i18n.service;

import java.util.Map;

public interface I18nService {

    String getMessage(String key, String locale);

    String getMessage(String key);

    Map<String, String> getModuleMessages(String module, String locale);
}
