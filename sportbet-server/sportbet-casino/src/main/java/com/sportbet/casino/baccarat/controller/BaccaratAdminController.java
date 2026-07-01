package com.sportbet.casino.baccarat.controller;

import com.sportbet.casino.baccarat.dto.BaccaratAdminTableSaveDTO;
import com.sportbet.casino.baccarat.dto.BaccaratOrderQueryDTO;
import com.sportbet.casino.baccarat.entity.BaccaratStatistics;
import com.sportbet.casino.baccarat.entity.BaccaratTable;
import com.sportbet.casino.baccarat.service.impl.BaccaratServiceImpl;
import com.sportbet.casino.baccarat.vo.BaccaratOrderVO;
import com.sportbet.casino.baccarat.vo.BaccaratRoundVO;
import com.sportbet.casino.baccarat.vo.BaccaratTableVO;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.risk.domain.dto.RiskEvaluateDTO;
import com.sportbet.risk.domain.vo.RiskEvaluateVO;
import com.sportbet.risk.service.RiskEngineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Admin Baccarat", description = "百家乐运营后台")
@RestController
@RequestMapping("/api/admin/baccarat")
@PreAuthorize("hasRole('OPERATOR') or hasRole('ADMIN')")
public class BaccaratAdminController {

    private final BaccaratServiceImpl baccaratService;
    private final RiskEngineService riskEngineService;

    public BaccaratAdminController(BaccaratServiceImpl baccaratService,
                                   RiskEngineService riskEngineService) {
        this.baccaratService = baccaratService;
        this.riskEngineService = riskEngineService;
    }

    @Operation(summary = "桌台列表")
    @GetMapping("/tables")
    public Result<PageResult<BaccaratTableVO>> tables(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(baccaratService.listAllTables(pageNum, pageSize));
    }

    @Operation(summary = "创建桌台")
    @PostMapping("/tables")
    public Result<BaccaratTableVO> createTable(@Valid @RequestBody BaccaratAdminTableSaveDTO request) {
        BaccaratTable table = baccaratService.saveTable(request);
        return Result.success(BaccaratTableVO.builder()
                .tableId(table.getId())
                .tableCode(table.getTableCode())
                .tableName(table.getTableName())
                .tableType(table.getTableType())
                .status(table.getStatus())
                .build());
    }

    @Operation(summary = "更新桌台")
    @PutMapping("/tables/{id}")
    public Result<BaccaratTableVO> updateTable(@PathVariable Long id,
                                               @Valid @RequestBody BaccaratAdminTableSaveDTO request) {
        request.setId(id);
        BaccaratTable table = baccaratService.saveTable(request);
        return Result.success(BaccaratTableVO.builder()
                .tableId(table.getId())
                .tableCode(table.getTableCode())
                .tableName(table.getTableName())
                .tableType(table.getTableType())
                .status(table.getStatus())
                .build());
    }

    @Operation(summary = "关闭桌台")
    @DeleteMapping("/tables/{id}")
    public Result<Void> closeTable(@PathVariable Long id) {
        baccaratService.closeTable(id);
        return Result.success(null);
    }

    @Operation(summary = "局列表")
    @GetMapping("/rounds")
    public Result<List<BaccaratRoundVO>> rounds(@RequestParam Long tableId,
                                                @RequestParam(defaultValue = "20") int limit) {
        return Result.success(baccaratService.listRecentRounds(tableId, limit));
    }

    @Operation(summary = "订单列表")
    @GetMapping("/orders")
    public Result<PageResult<BaccaratOrderVO>> orders(BaccaratOrderQueryDTO query) {
        return Result.success(baccaratService.listAllOrders(query));
    }

    @Operation(summary = "运营统计")
    @GetMapping("/statistics")
    public Result<List<BaccaratStatistics>> statistics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return Result.success(baccaratService.listStatistics(startDate, endDate));
    }

    @Operation(summary = "风控试算")
    @PostMapping("/risk/evaluate")
    public Result<RiskEvaluateVO> evaluateRisk(@Valid @RequestBody RiskEvaluateDTO request) {
        request.setBizType("CASINO_BET");
        return Result.success(riskEngineService.evaluate(request));
    }
}
