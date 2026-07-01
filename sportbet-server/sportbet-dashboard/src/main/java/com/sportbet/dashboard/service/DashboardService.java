package com.sportbet.dashboard.service;

import com.sportbet.dashboard.domain.dto.DashboardQueryDTO;
import com.sportbet.dashboard.domain.vo.DashboardCockpitVO;

import java.time.LocalDate;

public interface DashboardService {

    DashboardCockpitVO getCockpit(DashboardQueryDTO query);

    void refreshRealtimeMetrics();

    void aggregateBusinessData();

    int generateDailySnapshot(LocalDate date);
}
