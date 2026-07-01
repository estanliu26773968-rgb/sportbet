package com.sportbet.message.domain.vo;

import lombok.Data;

import java.util.Map;

@Data
public class UnreadCountVO {
    private Integer total;
    private Map<String, Integer> byType;
}
