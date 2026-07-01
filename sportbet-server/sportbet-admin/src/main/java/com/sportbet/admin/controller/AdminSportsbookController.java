package com.sportbet.admin.controller;

import com.sportbet.admin.domain.dto.AdminMatchQueryDTO;
import com.sportbet.admin.domain.dto.AdminMatchStatusUpdateDTO;
import com.sportbet.admin.domain.dto.AdminOddsQueryDTO;
import com.sportbet.admin.domain.dto.AdminOddsUpdateDTO;
import com.sportbet.admin.domain.dto.AdminOrderQueryDTO;
import com.sportbet.admin.domain.dto.AdminResettleDTO;
import com.sportbet.admin.domain.vo.AdminActionResultVO;
import com.sportbet.admin.domain.vo.AdminMarketSummaryVO;
import com.sportbet.admin.domain.vo.AdminOddsPushStatusVO;
import com.sportbet.admin.domain.vo.AdminOddsVO;
import com.sportbet.admin.domain.vo.AdminOrderSummaryVO;
import com.sportbet.admin.security.AdminSecurityExpressions;
import com.sportbet.admin.service.AdminService;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.sportsbook.domain.vo.MatchVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "Admin", description = "平台运营后台")
@RestController
@RequestMapping("/api/admin/sportsbook")
public class AdminSportsbookController {

    private final AdminService adminService;

    public AdminSportsbookController(AdminService adminService) {
        this.adminService = adminService;
    }

    @Operation(summary = "体育订单列表")
    @GetMapping("/order")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminOrderSummaryVO>> order(AdminOrderQueryDTO query) {
        return Result.success(adminService.listSportsbookOrders(query));
    }

    @Operation(summary = "体育订单详情")
    @GetMapping("/detail/{orderNo}")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<Map<String, Object>> detail(@PathVariable String orderNo) {
        return Result.success(adminService.getSportsbookDetail(orderNo));
    }

    @Operation(summary = "体育人工重结算")
    @PostMapping("/resettle")
    @PreAuthorize(AdminSecurityExpressions.WRITE)
    public Result<AdminActionResultVO> resettle(@Valid @RequestBody AdminResettleDTO request) {
        return Result.success(adminService.resettleSportsbook(request));
    }

    @Operation(summary = "赛事列表")
    @GetMapping("/match")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<MatchVO>> matchList(AdminMatchQueryDTO query) {
        return Result.success(adminService.listAdminMatches(query));
    }

    @Operation(summary = "赛事详情")
    @GetMapping("/match/{matchId}")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<MatchVO> matchDetail(@PathVariable Long matchId) {
        return Result.success(adminService.getAdminMatchDetail(matchId));
    }

    @Operation(summary = "赔率列表")
    @GetMapping("/odds")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminOddsVO>> oddsList(AdminOddsQueryDTO query) {
        return Result.success(adminService.listAdminOdds(query));
    }

    @Operation(summary = "盘口汇总")
    @GetMapping("/market")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<List<AdminMarketSummaryVO>> marketList(AdminOddsQueryDTO query) {
        return Result.success(adminService.listAdminMarkets(query));
    }

    @Operation(summary = "更新赛事状态")
    @PostMapping("/match/status")
    @PreAuthorize(AdminSecurityExpressions.WRITE)
    public Result<AdminActionResultVO> updateMatchStatus(@Valid @RequestBody AdminMatchStatusUpdateDTO request) {
        return Result.success(adminService.updateAdminMatchStatus(request));
    }

    @Operation(summary = "更新赔率")
    @PostMapping("/odds/update")
    @PreAuthorize(AdminSecurityExpressions.WRITE)
    public Result<AdminActionResultVO> updateOdds(@Valid @RequestBody AdminOddsUpdateDTO request) {
        return Result.success(adminService.updateAdminOdds(request));
    }

    @Operation(summary = "赔率推送状态")
    @GetMapping("/push/status")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<AdminOddsPushStatusVO> pushStatus() {
        return Result.success(adminService.getOddsPushStatus());
    }
}
