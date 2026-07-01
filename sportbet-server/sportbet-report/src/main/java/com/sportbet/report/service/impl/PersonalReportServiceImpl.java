package com.sportbet.report.service.impl;

import com.sportbet.report.domain.dto.PersonalReportQueryDTO;
import com.sportbet.report.domain.vo.ActiveMemberReportSummaryVO;
import com.sportbet.report.domain.vo.ActiveMemberReportVO;
import com.sportbet.report.domain.vo.RebateReportSummaryVO;
import com.sportbet.report.domain.vo.RebateReportVO;
import com.sportbet.report.domain.vo.ReportPageVO;
import com.sportbet.report.domain.vo.ThirdPartyGameReportSummaryVO;
import com.sportbet.report.domain.vo.ThirdPartyGameReportVO;
import com.sportbet.report.mapper.ActiveMemberReportMapper;
import com.sportbet.report.mapper.RebateReportMapper;
import com.sportbet.report.mapper.ThirdPartyGameReportMapper;
import com.sportbet.report.service.PersonalReportService;
import com.sportbet.report.support.ReportLabels;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PersonalReportServiceImpl implements PersonalReportService {

    private final RebateReportMapper rebateReportMapper;
    private final ActiveMemberReportMapper activeMemberReportMapper;
    private final ThirdPartyGameReportMapper thirdPartyGameReportMapper;

    public PersonalReportServiceImpl(RebateReportMapper rebateReportMapper,
                                     ActiveMemberReportMapper activeMemberReportMapper,
                                     ThirdPartyGameReportMapper thirdPartyGameReportMapper) {
        this.rebateReportMapper = rebateReportMapper;
        this.activeMemberReportMapper = activeMemberReportMapper;
        this.thirdPartyGameReportMapper = thirdPartyGameReportMapper;
    }

    @Override
    public ReportPageVO<RebateReportVO, RebateReportSummaryVO> listRebate(Long userId, PersonalReportQueryDTO query) {
        assertUserScope(userId);
        normalizeQuery(query);
        long total = rebateReportMapper.countByUser(userId, query);
        List<RebateReportVO> records = rebateReportMapper.selectPageByUser(userId, query);
        records.forEach(row -> row.setProductTypeLabel(ReportLabels.productType(row.getProductType())));
        RebateReportSummaryVO summary = rebateReportMapper.summarizeByUser(userId, query);
        if (summary == null) {
            summary = emptyRebateSummary();
        }
        return ReportPageVO.of(total, records, summary);
    }

    @Override
    public ReportPageVO<ActiveMemberReportVO, ActiveMemberReportSummaryVO> listActiveMembers(Long userId, PersonalReportQueryDTO query) {
        assertUserScope(userId);
        normalizeQuery(query);
        long total = activeMemberReportMapper.countByUser(userId, query);
        List<ActiveMemberReportVO> records = activeMemberReportMapper.selectPageByUser(userId, query);
        ActiveMemberReportSummaryVO summary = activeMemberReportMapper.summarizeByUser(userId, query);
        if (summary == null) {
            summary = ActiveMemberReportSummaryVO.builder()
                    .totalNewMembers(0)
                    .totalActiveMembers(0)
                    .totalDeposit(BigDecimal.ZERO)
                    .totalBetAmount(BigDecimal.ZERO)
                    .build();
        }
        return ReportPageVO.of(total, records, summary);
    }

    @Override
    public ReportPageVO<ThirdPartyGameReportVO, ThirdPartyGameReportSummaryVO> listThirdPartyGames(Long userId, PersonalReportQueryDTO query) {
        assertUserScope(userId);
        normalizeQuery(query);
        long total = thirdPartyGameReportMapper.countByUser(userId, query);
        List<ThirdPartyGameReportVO> records = thirdPartyGameReportMapper.selectPageByUser(userId, query);
        records.forEach(this::decorateThirdPartyRow);
        ThirdPartyGameReportSummaryVO summary = thirdPartyGameReportMapper.summarizeByUser(userId, query);
        if (summary == null) {
            summary = emptyThirdPartySummary();
        }
        return ReportPageVO.of(total, records, summary);
    }

    private void decorateThirdPartyRow(ThirdPartyGameReportVO row) {
        row.setGamePlatformLabel(ReportLabels.platform(row.getGamePlatform()));
        row.setGameCategoryLabel(ReportLabels.category(row.getGameCategory()));
        row.setOrderStatusLabel(ReportLabels.orderStatus(row.getOrderStatus()));
    }

    private static void assertUserScope(Long userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("Invalid user scope");
        }
    }

    private static void normalizeQuery(PersonalReportQueryDTO query) {
        if (query.getPage() == null) {
            query.setPage(1);
        }
        if (query.getSize() == null) {
            query.setSize(10);
        }
    }

    private static RebateReportSummaryVO emptyRebateSummary() {
        return RebateReportSummaryVO.builder()
                .totalBetAmount(BigDecimal.ZERO)
                .totalValidBet(BigDecimal.ZERO)
                .totalRebateAmount(BigDecimal.ZERO)
                .totalPaidRebate(BigDecimal.ZERO)
                .totalPendingRebate(BigDecimal.ZERO)
                .build();
    }

    private static ThirdPartyGameReportSummaryVO emptyThirdPartySummary() {
        return ThirdPartyGameReportSummaryVO.builder()
                .totalBetAmount(BigDecimal.ZERO)
                .totalValidBet(BigDecimal.ZERO)
                .totalWinLoss(BigDecimal.ZERO)
                .totalRebateAmount(BigDecimal.ZERO)
                .build();
    }
}
