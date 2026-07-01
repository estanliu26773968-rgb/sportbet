package com.sportbet.risk.limit.service;

import com.sportbet.risk.limit.domain.entity.LeagueLimitConfigEntity;
import com.sportbet.risk.limit.domain.entity.MarketLimitConfigEntity;
import com.sportbet.risk.limit.domain.entity.MatchLimitConfigEntity;
import com.sportbet.risk.limit.domain.entity.UserLimitConfigEntity;
import com.sportbet.risk.limit.domain.entity.VipTierLimitConfigEntity;

import java.util.List;

public interface LimitConfigAdminService {

    List<UserLimitConfigEntity> listUserLimits(Long userId, String currency);

    UserLimitConfigEntity saveUserLimit(UserLimitConfigEntity entity);

    void deleteUserLimit(Long id);

    List<MatchLimitConfigEntity> listMatchLimits(Long matchId);

    MatchLimitConfigEntity saveMatchLimit(MatchLimitConfigEntity entity);

    void deleteMatchLimit(Long id);

    List<MarketLimitConfigEntity> listMarketLimits(Long oddsId);

    MarketLimitConfigEntity saveMarketLimit(MarketLimitConfigEntity entity);

    void deleteMarketLimit(Long id);

    List<LeagueLimitConfigEntity> listLeagueLimits(Long leagueId);

    LeagueLimitConfigEntity saveLeagueLimit(LeagueLimitConfigEntity entity);

    void deleteLeagueLimit(Long id);

    List<VipTierLimitConfigEntity> listVipTierLimits(String vipTier);

    VipTierLimitConfigEntity saveVipTierLimit(VipTierLimitConfigEntity entity);

    void deleteVipTierLimit(Long id);
}
