package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class AdminAgentTeamNodeVO {

    private String nodeType;
    private Long agentId;
    private Long userId;
    private String username;
    private String agentCode;
    private String agentLevel;
    private Integer level;
    private String levelDesc;
    private Long parentAgentId;
    private String agentPath;
    private Integer teamCount;
    private String bindSource;
    private LocalDateTime bindAt;
    private List<AdminAgentTeamNodeVO> children;
}
