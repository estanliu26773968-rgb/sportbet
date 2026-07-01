package com.sportbet.report.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.report.domain.dto.PersonalReportQueryDTO;
import com.sportbet.report.domain.entity.ThirdPartyGameReport;
import com.sportbet.report.domain.vo.ThirdPartyGameReportSummaryVO;
import com.sportbet.report.domain.vo.ThirdPartyGameReportVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ThirdPartyGameReportMapper extends BaseMapper<ThirdPartyGameReport> {

    long countByUser(@Param("userId") Long userId, @Param("q") PersonalReportQueryDTO query);

    List<ThirdPartyGameReportVO> selectPageByUser(@Param("userId") Long userId, @Param("q") PersonalReportQueryDTO query);

    ThirdPartyGameReportSummaryVO summarizeByUser(@Param("userId") Long userId, @Param("q") PersonalReportQueryDTO query);
}
