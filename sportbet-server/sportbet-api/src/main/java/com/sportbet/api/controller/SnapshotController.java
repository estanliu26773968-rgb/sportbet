package com.sportbet.api.controller;



import com.sportbet.api.snapshot.BetLifecycleEventVO;

import com.sportbet.api.snapshot.SnapshotHealthVO;

import com.sportbet.api.snapshot.SnapshotService;

import com.sportbet.api.snapshot.UserStateQueryDTO;

import com.sportbet.api.snapshot.UserStateSnapshotVO;

import com.sportbet.common.result.Result;

import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.security.core.Authentication;

import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.web.bind.annotation.GetMapping;

import org.springframework.web.bind.annotation.PathVariable;

import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.RestController;



import java.util.List;



@Tag(name = "Snapshot", description = "跨端一致性快照 SSOT")

@RestController

@RequestMapping("/api/snapshot")

public class SnapshotController {



    private final SnapshotService snapshotService;



    public SnapshotController(SnapshotService snapshotService) {

        this.snapshotService = snapshotService;

    }



    @Operation(summary = "Snapshot 子系统健康检查", description = "CI 门禁：schema/build 版本 + ssotReady")

    @GetMapping("/health")

    public Result<SnapshotHealthVO> health() {

        return Result.success(snapshotService.health());

    }



    @Operation(summary = "用户状态快照 SSOT", description = "Web/App 跨端对账唯一断言源")

    @GetMapping("/user-state")

    @PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")

    public Result<UserStateSnapshotVO> userState(UserStateQueryDTO query) {

        return Result.success(snapshotService.getUserState(currentUserId(), query));

    }



    @Operation(summary = "注单生命周期事件链", description = "按 orderNo 返回 BET_PLACED → WALLET_DEBIT → SETTLED")

    @GetMapping("/bet-trace/{orderNo}")

    @PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")

    public Result<List<BetLifecycleEventVO>> betTrace(@PathVariable String orderNo, UserStateQueryDTO query) {

        return Result.success(snapshotService.getBetTrace(currentUserId(), orderNo, query));

    }



    private Long currentUserId() {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        return Long.parseLong(authentication.getPrincipal().toString());

    }

}

