package com.sportbet.sportsbook.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("match_info")
public class MatchInfo {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String externalId;

    private String sportType;

    private String leagueName;

    private String homeTeam;

    private String awayTeam;

    private Integer homeScore;

    private Integer awayScore;

    private Integer matchStatus;

    private Integer betStatus;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private String resultSource;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
