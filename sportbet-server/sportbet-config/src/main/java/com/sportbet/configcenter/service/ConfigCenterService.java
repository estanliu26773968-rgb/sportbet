package com.sportbet.configcenter.service;

import com.sportbet.configcenter.domain.dto.ConfigSaveDTO;
import com.sportbet.configcenter.domain.vo.ConfigVO;

import java.util.List;
import java.util.Map;

public interface ConfigCenterService {

    String getString(String key, String defaultValue);

    int getInt(String key, int defaultValue);

    boolean getBoolean(String key, boolean defaultValue);

    Map<String, String> getGroup(String group);

    List<ConfigVO> listAll(String env);

    void save(ConfigSaveDTO dto);

    void refreshCache();
}
