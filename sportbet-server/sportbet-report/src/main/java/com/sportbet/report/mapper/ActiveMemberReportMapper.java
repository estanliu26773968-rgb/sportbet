package com.sportbet.report.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.report.domain.dto.PersonalReportQueryDTO;
import com.sportbet.report.domain.entity.ActiveMemberReport;
import com.sportbet.report.domain.vo.ActiveMemberReportSummaryVO;
import com.sportbet.report.domain.vo.ActiveMemberReportVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ActiveMemberReportMapper extends BaseMapper<ActiveMemberReport> {

    long countByUser(@Param("userId") Long userId, @Param("q") PersonalReportQueryDTO query);

    List<ActiveMemberReportVO> selectPageByUser(@Param("userId") Long userId, @Param("q") PersonalReportQueryDTO query);

    ActiveMemberReportSummaryVO summarizeByUser(@Param("userId") Long userId, @Param("q") PersonalReportQueryDTO query);
}
