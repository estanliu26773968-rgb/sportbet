package com.sportbet.api.snapshot;

import com.sportbet.common.result.PageResult;
import com.sportbet.sportsbook.domain.dto.MatchQueryDTO;
import com.sportbet.sportsbook.domain.dto.OrderQueryDTO;
import com.sportbet.sportsbook.domain.vo.BetOrderVO;
import com.sportbet.sportsbook.domain.vo.MatchVO;
import com.sportbet.sportsbook.domain.vo.OddsVO;
import com.sportbet.user.domain.vo.ProfileVO;
import com.sportbet.user.domain.vo.UserVO;
import com.sportbet.user.service.UserService;
import com.sportbet.sportsbook.service.SportsbookService;
import com.sportbet.wallet.domain.dto.BalanceQueryDTO;
import com.sportbet.wallet.domain.dto.LedgerQueryDTO;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.vo.BalanceVO;
import com.sportbet.wallet.domain.vo.LedgerVO;
import com.sportbet.wallet.service.WalletAccountService;
import com.sportbet.wallet.service.WalletLedgerQueryService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class SnapshotService {

    private final UserService userService;
    private final WalletAccountService walletAccountService;
    private final WalletLedgerQueryService walletLedgerQueryService;
    private final SportsbookService sportsbookService;
    private final BetEventTraceService betEventTraceService;
    private final SnapshotBuildInfo snapshotBuildInfo;

    public SnapshotService(UserService userService,
                           WalletAccountService walletAccountService,
                           WalletLedgerQueryService walletLedgerQueryService,
                           SportsbookService sportsbookService,
                           BetEventTraceService betEventTraceService,
                           SnapshotBuildInfo snapshotBuildInfo) {
        this.userService = userService;
        this.walletAccountService = walletAccountService;
        this.walletLedgerQueryService = walletLedgerQueryService;
        this.sportsbookService = sportsbookService;
        this.betEventTraceService = betEventTraceService;
        this.snapshotBuildInfo = snapshotBuildInfo;
    }

    public SnapshotHealthVO health() {
        SnapshotHealthVO vo = new SnapshotHealthVO();
        vo.setStatus("UP");
        vo.setSchemaVersion(SnapshotConstants.SCHEMA_VERSION);
        vo.setApiVersion(SnapshotConstants.API_VERSION);
        vo.setBuildVersion(snapshotBuildInfo.getBuildVersion());
        vo.setGitCommit(snapshotBuildInfo.getGitCommit());
        vo.setArtifact(snapshotBuildInfo.getArtifact());
        vo.setSsotReady(true);
        vo.setCheckedAt(LocalDateTime.now());
        return vo;
    }

    public UserStateSnapshotVO getUserState(Long userId, UserStateQueryDTO query) {
        ProfileVO profile = userService.getProfile(userId);
        UserVO info = userService.getUserInfo(userId);

        BalanceQueryDTO balanceQuery = new BalanceQueryDTO();
        balanceQuery.setUserId(userId);
        balanceQuery.setAccountType(AccountType.FIAT);
        balanceQuery.setCurrency("CNY");
        BalanceVO fiatBalance = walletAccountService.queryBalance(balanceQuery);

        LedgerQueryDTO ledgerQuery = new LedgerQueryDTO();
        ledgerQuery.setUserId(userId);
        ledgerQuery.setPage(1);
        ledgerQuery.setSize(query.getLedgerSize());
        PageResult<LedgerVO> ledgerPage = walletLedgerQueryService.queryLedgers(ledgerQuery);

        MatchQueryDTO matchQuery = new MatchQueryDTO();
        matchQuery.setPageNum(1);
        matchQuery.setPageSize(query.getMatchPageSize());
        PageResult<MatchVO> matchPage = sportsbookService.listMatches(matchQuery);

        OrderQueryDTO orderQuery = new OrderQueryDTO();
        orderQuery.setPageNum(1);
        orderQuery.setPageSize(query.getBetPageSize());
        PageResult<BetOrderVO> orderPage = sportsbookService.listOrders(userId, orderQuery);

        List<Long> oddsMatchIds = query.parseOddsMatchIds();
        if (oddsMatchIds.isEmpty()) {
            oddsMatchIds = matchPage.getRecords().stream()
                    .limit(5)
                    .map(MatchVO::getMatchId)
                    .collect(Collectors.toList());
        }

        Map<String, List<OddsVO>> oddsByMatch = new LinkedHashMap<>();
        for (Long matchId : oddsMatchIds) {
            oddsByMatch.put(String.valueOf(matchId), sportsbookService.getOdds(matchId));
        }

        UserStateSnapshotVO snapshot = new UserStateSnapshotVO();
        snapshot.setSnapshotId(UUID.randomUUID().toString());
        snapshot.setGeneratedAt(LocalDateTime.now());
        snapshot.setSchemaVersion(SnapshotConstants.SCHEMA_VERSION);
        snapshot.setSource(SnapshotConstants.SOURCE_SSOT);
        snapshot.setApiVersion(SnapshotConstants.API_VERSION);
        snapshot.setBuildVersion(snapshotBuildInfo.getBuildVersion());
        snapshot.setGitCommit(snapshotBuildInfo.getGitCommit());

        UserStateSnapshotVO.SnapshotUserVO user = new UserStateSnapshotVO.SnapshotUserVO();
        user.setUserId(userId);
        user.setUsername(info != null ? info.getUsername() : null);
        user.setProfile(profile);
        user.setInfo(info);
        snapshot.setUser(user);

        UserStateSnapshotVO.SnapshotWalletVO wallet = new UserStateSnapshotVO.SnapshotWalletVO();
        wallet.setFiat(fiatBalance);
        snapshot.setWallet(wallet);

        snapshot.setLedger(toPage(ledgerPage));
        snapshot.setBets(toPage(orderPage));
        snapshot.setActiveMatches(toPage(matchPage));
        snapshot.setOddsByMatch(oddsByMatch);
        snapshot.setEventTrace(betEventTraceService.buildTrace(
                orderPage.getRecords(),
                ledgerPage.getRecords()));
        return snapshot;
    }

    public List<BetLifecycleEventVO> getBetTrace(Long userId, String orderNo, UserStateQueryDTO query) {
        UserStateSnapshotVO state = getUserState(userId, query);
        return betEventTraceService.traceForOrder(state.getEventTrace(), orderNo);
    }

    private static <T> UserStateSnapshotVO.SnapshotPageVO<T> toPage(PageResult<T> page) {
        UserStateSnapshotVO.SnapshotPageVO<T> vo = new UserStateSnapshotVO.SnapshotPageVO<>();
        vo.setTotal(page.getTotal());
        vo.setRecords(page.getRecords());
        return vo;
    }
}
