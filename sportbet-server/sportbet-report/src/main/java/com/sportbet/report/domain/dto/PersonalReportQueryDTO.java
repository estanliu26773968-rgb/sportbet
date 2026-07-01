package com.sportbet.report.domain.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
public class PersonalReportQueryDTO {

    private Integer page = 1;
    private Integer size = 10;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;

    /** 返水：产品类型 SPORTS|LOTTERY|LIVE|SLOT|CHESS|FISHING */
    private String productType;

    /** 第三方：游戏平台 */
    private String gamePlatform;

    /** 第三方：游戏分类 LIVE|SLOT|CHESS|FISHING|LOTTERY */
    private String gameCategory;

    public int resolvePage() {
        return page == null || page < 1 ? 1 : page;
    }

    public int resolveSize() {
        if (size == null || size < 1) {
            return 10;
        }
        return Math.min(size, 100);
    }

    public long getOffset() {
        return (long) (resolvePage() - 1) * resolveSize();
    }
}
