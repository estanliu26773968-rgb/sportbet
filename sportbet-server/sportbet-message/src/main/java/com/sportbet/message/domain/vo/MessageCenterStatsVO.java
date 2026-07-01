package com.sportbet.message.domain.vo;

import lombok.Data;

import java.util.Map;

@Data
public class MessageCenterStatsVO {
    private Long totalMessages;
    private Long todayMessages;
    private Long pendingBroadcasts;
    private Long failedPushes;
    private Long templateCount;
    private Map<String, Long> typeDistribution;
    private Map<String, Long> channelDistribution;
}
