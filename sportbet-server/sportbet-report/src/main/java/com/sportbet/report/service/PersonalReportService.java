package com.sportbet.report.service;

import com.sportbet.report.domain.dto.PersonalReportQueryDTO;
import com.sportbet.report.domain.vo.ActiveMemberReportSummaryVO;
import com.sportbet.report.domain.vo.ActiveMemberReportVO;
import com.sportbet.report.domain.vo.RebateReportSummaryVO;
import com.sportbet.report.domain.vo.RebateReportVO;
import com.sportbet.report.domain.vo.ReportPageVO;
import com.sportbet.report.domain.vo.ThirdPartyGameReportSummaryVO;
import com.sportbet.report.domain.vo.ThirdPartyGameReportVO;

public interface PersonalReportService {

    ReportPageVO<RebateReportVO, RebateReportSummaryVO> listRebate(Long userId, PersonalReportQueryDTO query);

    ReportPageVO<ActiveMemberReportVO, ActiveMemberReportSummaryVO> listActiveMembers(Long userId, PersonalReportQueryDTO query);

    ReportPageVO<ThirdPartyGameReportVO, ThirdPartyGameReportSummaryVO> listThirdPartyGames(Long userId, PersonalReportQueryDTO query);
}
