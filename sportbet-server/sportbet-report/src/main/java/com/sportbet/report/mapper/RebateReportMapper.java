package com.sportbet.report.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.report.domain.dto.PersonalReportQueryDTO;
import com.sportbet.report.domain.entity.RebateReport;
import com.sportbet.report.domain.vo.RebateReportSummaryVO;
import com.sportbet.report.domain.vo.RebateReportVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RebateReportMapper extends BaseMapper<RebateReport> {

    long countByUser(@Param("userId") Long userId, @Param("q") PersonalReportQueryDTO query);

    List<RebateReportVO> selectPageByUser(@Param("userId") Long userId, @Param("q") PersonalReportQueryDTO query);

    RebateReportSummaryVO summarizeByUser(@Param("userId") Long userId, @Param("q") PersonalReportQueryDTO query);
}
