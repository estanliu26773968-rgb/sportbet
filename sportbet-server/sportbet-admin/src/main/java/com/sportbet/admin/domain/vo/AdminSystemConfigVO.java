package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AdminSystemConfigVO {

    private String configKey;
    private String description;
    private String configJson;
    private boolean fromDatabase;
    private LocalDateTime updatedAt;
}
