package com.sportbet.api.snapshot;

import com.sportbet.sportsbook.domain.vo.BetOrderVO;
import com.sportbet.sportsbook.domain.vo.MatchVO;
import com.sportbet.sportsbook.domain.vo.OddsVO;
import com.sportbet.user.domain.vo.ProfileVO;
import com.sportbet.user.domain.vo.UserVO;
import com.sportbet.wallet.domain.vo.BalanceVO;
import com.sportbet.wallet.domain.vo.LedgerVO;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class UserStateSnapshotVO {

    private String snapshotId;
    private LocalDateTime generatedAt;
    private String schemaVersion;
    private String source;
    private String apiVersion;
    private String buildVersion;
    private String gitCommit;
    private SnapshotUserVO user;
    private SnapshotWalletVO wallet;
    private SnapshotPageVO<LedgerVO> ledger;
    private SnapshotPageVO<BetOrderVO> bets;
    private SnapshotPageVO<MatchVO> activeMatches;
    private Map<String, List<OddsVO>> oddsByMatch;
    private List<BetLifecycleEventVO> eventTrace;

    public String getSnapshotId() {
        return snapshotId;
    }

    public void setSnapshotId(String snapshotId) {
        this.snapshotId = snapshotId;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }

    public String getSchemaVersion() {
        return schemaVersion;
    }

    public void setSchemaVersion(String schemaVersion) {
        this.schemaVersion = schemaVersion;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getApiVersion() {
        return apiVersion;
    }

    public void setApiVersion(String apiVersion) {
        this.apiVersion = apiVersion;
    }

    public String getBuildVersion() {
        return buildVersion;
    }

    public void setBuildVersion(String buildVersion) {
        this.buildVersion = buildVersion;
    }

    public String getGitCommit() {
        return gitCommit;
    }

    public void setGitCommit(String gitCommit) {
        this.gitCommit = gitCommit;
    }

    public SnapshotUserVO getUser() {
        return user;
    }

    public void setUser(SnapshotUserVO user) {
        this.user = user;
    }

    public SnapshotWalletVO getWallet() {
        return wallet;
    }

    public void setWallet(SnapshotWalletVO wallet) {
        this.wallet = wallet;
    }

    public SnapshotPageVO<LedgerVO> getLedger() {
        return ledger;
    }

    public void setLedger(SnapshotPageVO<LedgerVO> ledger) {
        this.ledger = ledger;
    }

    public SnapshotPageVO<BetOrderVO> getBets() {
        return bets;
    }

    public void setBets(SnapshotPageVO<BetOrderVO> bets) {
        this.bets = bets;
    }

    public SnapshotPageVO<MatchVO> getActiveMatches() {
        return activeMatches;
    }

    public void setActiveMatches(SnapshotPageVO<MatchVO> activeMatches) {
        this.activeMatches = activeMatches;
    }

    public Map<String, List<OddsVO>> getOddsByMatch() {
        return oddsByMatch;
    }

    public void setOddsByMatch(Map<String, List<OddsVO>> oddsByMatch) {
        this.oddsByMatch = oddsByMatch;
    }

    public List<BetLifecycleEventVO> getEventTrace() {
        return eventTrace;
    }

    public void setEventTrace(List<BetLifecycleEventVO> eventTrace) {
        this.eventTrace = eventTrace;
    }

    public static class SnapshotUserVO {
        private Long userId;
        private String username;
        private ProfileVO profile;
        private UserVO info;

        public Long getUserId() {
            return userId;
        }

        public void setUserId(Long userId) {
            this.userId = userId;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public ProfileVO getProfile() {
            return profile;
        }

        public void setProfile(ProfileVO profile) {
            this.profile = profile;
        }

        public UserVO getInfo() {
            return info;
        }

        public void setInfo(UserVO info) {
            this.info = info;
        }
    }

    public static class SnapshotWalletVO {
        private BalanceVO fiat;

        public BalanceVO getFiat() {
            return fiat;
        }

        public void setFiat(BalanceVO fiat) {
            this.fiat = fiat;
        }
    }

    public static class SnapshotPageVO<T> {
        private Long total;
        private List<T> records;

        public Long getTotal() {
            return total;
        }

        public void setTotal(Long total) {
            this.total = total;
        }

        public List<T> getRecords() {
            return records;
        }

        public void setRecords(List<T> records) {
            this.records = records;
        }
    }
}
