package com.sportbet.lobby.controller;

import com.sportbet.common.result.Result;
import com.sportbet.lobby.domain.vo.LobbyCategoryVO;
import com.sportbet.lobby.domain.vo.LobbyProviderVO;
import com.sportbet.lobby.domain.vo.LobbyRecommendVO;
import com.sportbet.lobby.service.LobbyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "Lobby", description = "娱乐城大厅")
@RestController
@RequestMapping("/api/lobby")
public class LobbyController {

    private final LobbyService lobbyService;

    public LobbyController(LobbyService lobbyService) {
        this.lobbyService = lobbyService;
    }

    @Operation(summary = "大厅分类列表")
    @GetMapping("/categories")
    public Result<List<LobbyCategoryVO>> categories() {
        return Result.success(lobbyService.listCategories());
    }

    @Operation(summary = "大厅平台/彩种列表")
    @GetMapping("/providers")
    public Result<List<LobbyProviderVO>> providers(@RequestParam(required = false) String categoryCode) {
        return Result.success(lobbyService.listProviders(categoryCode));
    }

    @Operation(summary = "首页推荐（轮播/热门彩种/赛事/游戏）")
    @GetMapping("/recommend")
    public Result<Map<String, List<LobbyRecommendVO>>> recommend() {
        return Result.success(lobbyService.listRecommend());
    }
}
