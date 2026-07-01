package com.sportbet.platform.controller;

import com.sportbet.common.result.Result;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.platform.campaign.domain.dto.CampaignSaveDTO;
import com.sportbet.platform.campaign.domain.dto.CampaignTriggerDTO;
import com.sportbet.platform.campaign.domain.vo.CampaignExecutionVO;
import com.sportbet.platform.campaign.domain.vo.CampaignVO;
import com.sportbet.platform.campaign.service.CampaignEngineService;
import com.sportbet.platform.feature.domain.dto.FeatureToggleSaveDTO;
import com.sportbet.platform.feature.domain.vo.FeatureToggleVO;
import com.sportbet.platform.feature.service.FeatureToggleService;
import com.sportbet.platform.i18n.service.I18nService;
import com.sportbet.platform.settlement.domain.vo.SettlementBatchVO;
import com.sportbet.platform.settlement.service.SettlementEngineService;
import com.sportbet.platform.tenant.domain.entity.SysTenantEntity;
import com.sportbet.platform.tenant.service.TenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Tag(name = "Platform", description = "SaaS平台化管理")
@RestController
@RequestMapping("/api/admin/platform")
public class AdminPlatformController {

    private final TenantService tenantService;
    private final FeatureToggleService featureToggleService;
    private final CampaignEngineService campaignEngineService;
    private final SettlementEngineService settlementEngineService;
    private final I18nService i18nService;

    public AdminPlatformController(TenantService tenantService, FeatureToggleService featureToggleService,
                                   CampaignEngineService campaignEngineService,
                                   SettlementEngineService settlementEngineService, I18nService i18nService) {
        this.tenantService = tenantService;
        this.featureToggleService = featureToggleService;
        this.campaignEngineService = campaignEngineService;
        this.settlementEngineService = settlementEngineService;
        this.i18nService = i18nService;
    }

    @Operation(summary = "租户列表")
    @GetMapping("/tenants")
    public Result<List<SysTenantEntity>> listTenants() {
        return Result.success(tenantService.listActive());
    }

    @Operation(summary = "功能开关列表")
    @GetMapping("/feature-toggles")
    public Result<List<FeatureToggleVO>> listFeatureToggles(@RequestParam(required = false) Long tenantId) {
        return Result.success(featureToggleService.listByTenant(tenantId));
    }

    @Operation(summary = "保存功能开关")
    @PostMapping("/feature-toggles/save")
    public Result<Void> saveFeatureToggle(@RequestBody FeatureToggleSaveDTO dto) {
        featureToggleService.save(dto);
        return Result.success();
    }

    @Operation(summary = "检查功能开关")
    @GetMapping("/feature-toggles/check")
    public Result<Boolean> checkFeature(@RequestParam String featureKey,
                                        @RequestParam(required = false) Long userId) {
        return Result.success(featureToggleService.isEnabled(featureKey, userId, null, null, null));
    }

    @Operation(summary = "活动引擎列表")
    @GetMapping("/campaigns")
    public Result<List<CampaignVO>> listCampaigns() {
        return Result.success(campaignEngineService.listActive());
    }

    @Operation(summary = "保存活动规则")
    @PostMapping("/campaigns/save")
    public Result<Void> saveCampaign(@RequestBody CampaignSaveDTO dto) {
        campaignEngineService.save(dto);
        return Result.success();
    }

    @Operation(summary = "触发活动引擎（测试/事件驱动）")
    @PostMapping("/campaigns/trigger")
    public Result<List<CampaignExecutionVO>> triggerCampaign(@RequestBody CampaignTriggerDTO dto) {
        return Result.success(campaignEngineService.evaluateAndExecute(dto));
    }

    @Operation(summary = "执行统一结算")
    @PostMapping("/settlement/run")
    public Result<SettlementBatchVO> runSettlement(@RequestParam String settleType,
                                                   @RequestParam(required = false) String settleDate) {
        LocalDate date = settleDate != null ? LocalDate.parse(settleDate) : LocalDate.now().minusDays(1);
        return Result.success(settlementEngineService.runDailySettlement(TenantContext.getTenantId(), settleType, date));
    }

    @Operation(summary = "结算批次列表")
    @GetMapping("/settlement/batches")
    public Result<List<SettlementBatchVO>> listSettlementBatches(@RequestParam String settleType) {
        return Result.success(settlementEngineService.listBatches(TenantContext.getTenantId(), settleType));
    }

    @Operation(summary = "多语言消息")
    @GetMapping("/i18n/messages")
    public Result<Map<String, String>> i18nMessages(@RequestParam String module,
                                                    @RequestParam(required = false) String locale) {
        return Result.success(i18nService.getModuleMessages(module, locale));
    }
}
