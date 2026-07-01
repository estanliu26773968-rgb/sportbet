package com.sportbet.agent.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class PromotionTeamVO {

    private String inviteCode;
    private String inviteLink;
    private String qrCodeUrl;
    private Integer directMemberCount;
    private Integer teamCount;
    private Integer todayNewMembers;
    private Integer activeMemberCount;
    private BigDecimal totalCommission;
    private BigDecimal todayCommission;
    private List<TeamMemberVO> directMembers;
}
