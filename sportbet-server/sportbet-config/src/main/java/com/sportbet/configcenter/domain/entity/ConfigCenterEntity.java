package com.sportbet.configcenter.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("config_center")
public class ConfigCenterEntity {
    @TableId
    private Long id;
    private String configKey;
    private String configValue;
    private String configGroup;
    private String env;
    private String valueType;
    private Integer grayEnabled;
    private String grayValue;
    private Integer version;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
