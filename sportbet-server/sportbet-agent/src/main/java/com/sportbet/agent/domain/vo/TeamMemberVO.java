package com.sportbet.agent.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class TeamMemberVO {

    private Long userId;
    private String username;
    private Integer level;
    private String levelDesc;
    private String agentPath;
    private LocalDateTime bindAt;
}
