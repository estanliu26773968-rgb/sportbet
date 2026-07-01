package com.sportbet.sportsbook.simulator;

import com.sportbet.common.result.Result;
import com.sportbet.sportsbook.domain.dto.simulator.SimulatorFinishDTO;
import com.sportbet.sportsbook.domain.dto.simulator.SimulatorOddsDTO;
import com.sportbet.sportsbook.domain.dto.simulator.SimulatorScoreDTO;
import com.sportbet.sportsbook.domain.vo.MatchSimulatorStateVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "MatchSimulator", description = "比赛模拟器（dev/test，无JWT）")
@RestController
@RequestMapping({"/dev/sportsbook/simulator", "/third/sportsbook/simulator"})
@RequiredArgsConstructor
@ConditionalOnProperty(name = "sportbet.sportsbook.simulator-enabled", havingValue = "true", matchIfMissing = true)
public class MatchSimulatorController {

    private final MatchSimulatorService matchSimulatorService;

    @Operation(summary = "查询模拟状态")
    @GetMapping("/match/{matchId}/state")
    public Result<MatchSimulatorStateVO> state(@PathVariable Long matchId) {
        return Result.success(matchSimulatorService.getState(matchId));
    }

    @Operation(summary = "开球：NOT_STARTED → LIVE，生成滚球赔率")
    @PostMapping("/match/{matchId}/kickoff")
    public Result<MatchSimulatorStateVO> kickoff(@PathVariable Long matchId,
                                                 @Valid @RequestBody(required = false) SimulatorScoreDTO score) {
        SimulatorScoreDTO body = score != null ? score : defaultScore();
        return Result.success(matchSimulatorService.kickoff(matchId, body));
    }

    @Operation(summary = "更新比分（LIVE）")
    @PostMapping("/match/{matchId}/score")
    public Result<MatchSimulatorStateVO> score(@PathVariable Long matchId,
                                               @Valid @RequestBody SimulatorScoreDTO request) {
        return Result.success(matchSimulatorService.updateScore(matchId, request));
    }

    @Operation(summary = "更新赔率并 bump version")
    @PostMapping("/match/{matchId}/odds")
    public Result<MatchSimulatorStateVO> odds(@PathVariable Long matchId,
                                              @Valid @RequestBody SimulatorOddsDTO request) {
        return Result.success(matchSimulatorService.updateOdds(matchId, request));
    }

    @Operation(summary = "结束比赛并触发结算")
    @PostMapping("/match/{matchId}/finish")
    public Result<MatchSimulatorStateVO> finish(@PathVariable Long matchId,
                                                @Valid @RequestBody SimulatorFinishDTO request) {
        return Result.success(matchSimulatorService.finish(matchId, request));
    }

    @Operation(summary = "重置为 NOT_STARTED")
    @PostMapping("/match/{matchId}/reset")
    public Result<MatchSimulatorStateVO> reset(@PathVariable Long matchId) {
        return Result.success(matchSimulatorService.reset(matchId));
    }

    private static SimulatorScoreDTO defaultScore() {
        SimulatorScoreDTO dto = new SimulatorScoreDTO();
        dto.setHomeScore(0);
        dto.setAwayScore(0);
        return dto;
    }
}
