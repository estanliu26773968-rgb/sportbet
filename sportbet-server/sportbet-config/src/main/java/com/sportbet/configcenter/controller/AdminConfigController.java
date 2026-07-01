package com.sportbet.configcenter.controller;

import com.sportbet.common.result.Result;
import com.sportbet.configcenter.domain.dto.ConfigSaveDTO;
import com.sportbet.configcenter.domain.dto.GrayRuleSaveDTO;
import com.sportbet.configcenter.domain.vo.ConfigVO;
import com.sportbet.configcenter.domain.vo.GrayRuleVO;
import com.sportbet.configcenter.service.ConfigCenterService;
import com.sportbet.configcenter.service.GrayReleaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "AdminConfig", description = "统一配置中心")
@RestController
@RequestMapping("/api/admin/config")
public class AdminConfigController {

    private final ConfigCenterService configCenterService;
    private final GrayReleaseService grayReleaseService;

    public AdminConfigController(ConfigCenterService configCenterService, GrayReleaseService grayReleaseService) {
        this.configCenterService = configCenterService;
        this.grayReleaseService = grayReleaseService;
    }

    @Operation(summary = "配置列表")
    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('OPERATOR')")
    public Result<List<ConfigVO>> list(@RequestParam(required = false) String env) {
        return Result.success(configCenterService.listAll(env));
    }

    @Operation(summary = "保存配置")
    @PostMapping("/save")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public Result<Void> save(@RequestBody ConfigSaveDTO dto) {
        configCenterService.save(dto);
        return Result.success();
    }

    @Operation(summary = "刷新配置缓存")
    @PostMapping("/refresh")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public Result<Void> refresh() {
        configCenterService.refreshCache();
        return Result.success();
    }

    @Operation(summary = "灰度规则列表")
    @GetMapping("/gray/list")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public Result<List<GrayRuleVO>> grayList() {
        return Result.success(grayReleaseService.listRules());
    }

    @Operation(summary = "保存灰度规则")
    @PostMapping("/gray/save")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public Result<Void> graySave(@RequestBody GrayRuleSaveDTO dto) {
        grayReleaseService.saveRule(dto);
        return Result.success();
    }
}
