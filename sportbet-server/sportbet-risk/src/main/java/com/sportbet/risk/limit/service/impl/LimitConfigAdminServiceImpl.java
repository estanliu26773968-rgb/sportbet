package com.sportbet.risk.limit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.risk.limit.domain.entity.LeagueLimitConfigEntity;
import com.sportbet.risk.limit.domain.entity.MarketLimitConfigEntity;
import com.sportbet.risk.limit.domain.entity.MatchLimitConfigEntity;
import com.sportbet.risk.limit.domain.entity.UserLimitConfigEntity;
import com.sportbet.risk.limit.domain.entity.VipTierLimitConfigEntity;
import com.sportbet.risk.limit.mapper.LeagueLimitConfigMapper;
import com.sportbet.risk.limit.mapper.MarketLimitConfigMapper;
import com.sportbet.risk.limit.mapper.MatchLimitConfigMapper;
import com.sportbet.risk.limit.mapper.UserLimitConfigMapper;
import com.sportbet.risk.limit.mapper.VipTierLimitConfigMapper;
import com.sportbet.risk.limit.service.LimitConfigAdminService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class LimitConfigAdminServiceImpl implements LimitConfigAdminService {

    private final UserLimitConfigMapper userLimitConfigMapper;
    private final MatchLimitConfigMapper matchLimitConfigMapper;
    private final MarketLimitConfigMapper marketLimitConfigMapper;
    private final LeagueLimitConfigMapper leagueLimitConfigMapper;
    private final VipTierLimitConfigMapper vipTierLimitConfigMapper;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public LimitConfigAdminServiceImpl(UserLimitConfigMapper userLimitConfigMapper,
                                       MatchLimitConfigMapper matchLimitConfigMapper,
                                       MarketLimitConfigMapper marketLimitConfigMapper,
                                       LeagueLimitConfigMapper leagueLimitConfigMapper,
                                       VipTierLimitConfigMapper vipTierLimitConfigMapper,
                                       SnowflakeIdGenerator snowflakeIdGenerator) {
        this.userLimitConfigMapper = userLimitConfigMapper;
        this.matchLimitConfigMapper = matchLimitConfigMapper;
        this.marketLimitConfigMapper = marketLimitConfigMapper;
        this.leagueLimitConfigMapper = leagueLimitConfigMapper;
        this.vipTierLimitConfigMapper = vipTierLimitConfigMapper;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @Override
    public List<UserLimitConfigEntity> listUserLimits(Long userId, String currency) {
        LambdaQueryWrapper<UserLimitConfigEntity> wrapper = new LambdaQueryWrapper<UserLimitConfigEntity>()
                .eq(UserLimitConfigEntity::getTenantId, TenantContext.getTenantId());
        if (userId != null) {
            wrapper.eq(UserLimitConfigEntity::getUserId, userId);
        }
        if (StringUtils.hasText(currency)) {
            wrapper.eq(UserLimitConfigEntity::getCurrency, currency);
        }
        wrapper.orderByDesc(UserLimitConfigEntity::getUpdatedAt);
        return userLimitConfigMapper.selectList(wrapper);
    }

    @Override
    public UserLimitConfigEntity saveUserLimit(UserLimitConfigEntity entity) {
        validateUserLimit(entity);
        return saveEntity(entity, userLimitConfigMapper);
    }

    @Override
    public void deleteUserLimit(Long id) {
        deleteById(id, userLimitConfigMapper);
    }

    @Override
    public List<MatchLimitConfigEntity> listMatchLimits(Long matchId) {
        LambdaQueryWrapper<MatchLimitConfigEntity> wrapper = new LambdaQueryWrapper<MatchLimitConfigEntity>()
                .eq(MatchLimitConfigEntity::getTenantId, TenantContext.getTenantId());
        if (matchId != null) {
            wrapper.eq(MatchLimitConfigEntity::getMatchId, matchId);
        }
        wrapper.orderByDesc(MatchLimitConfigEntity::getUpdatedAt);
        return matchLimitConfigMapper.selectList(wrapper);
    }

    @Override
    public MatchLimitConfigEntity saveMatchLimit(MatchLimitConfigEntity entity) {
        if (entity.getMatchId() == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "赛事ID不能为空");
        }
        return saveEntity(entity, matchLimitConfigMapper);
    }

    @Override
    public void deleteMatchLimit(Long id) {
        deleteById(id, matchLimitConfigMapper);
    }

    @Override
    public List<MarketLimitConfigEntity> listMarketLimits(Long oddsId) {
        LambdaQueryWrapper<MarketLimitConfigEntity> wrapper = new LambdaQueryWrapper<MarketLimitConfigEntity>()
                .eq(MarketLimitConfigEntity::getTenantId, TenantContext.getTenantId());
        if (oddsId != null) {
            wrapper.eq(MarketLimitConfigEntity::getOddsId, oddsId);
        }
        wrapper.orderByDesc(MarketLimitConfigEntity::getUpdatedAt);
        return marketLimitConfigMapper.selectList(wrapper);
    }

    @Override
    public MarketLimitConfigEntity saveMarketLimit(MarketLimitConfigEntity entity) {
        if (entity.getOddsId() == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "盘口ID不能为空");
        }
        return saveEntity(entity, marketLimitConfigMapper);
    }

    @Override
    public void deleteMarketLimit(Long id) {
        deleteById(id, marketLimitConfigMapper);
    }

    @Override
    public List<LeagueLimitConfigEntity> listLeagueLimits(Long leagueId) {
        LambdaQueryWrapper<LeagueLimitConfigEntity> wrapper = new LambdaQueryWrapper<LeagueLimitConfigEntity>()
                .eq(LeagueLimitConfigEntity::getTenantId, TenantContext.getTenantId());
        if (leagueId != null) {
            wrapper.eq(LeagueLimitConfigEntity::getLeagueId, leagueId);
        }
        wrapper.orderByDesc(LeagueLimitConfigEntity::getUpdatedAt);
        return leagueLimitConfigMapper.selectList(wrapper);
    }

    @Override
    public LeagueLimitConfigEntity saveLeagueLimit(LeagueLimitConfigEntity entity) {
        if (entity.getLeagueId() == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "联赛ID不能为空");
        }
        return saveEntity(entity, leagueLimitConfigMapper);
    }

    @Override
    public void deleteLeagueLimit(Long id) {
        deleteById(id, leagueLimitConfigMapper);
    }

    @Override
    public List<VipTierLimitConfigEntity> listVipTierLimits(String vipTier) {
        LambdaQueryWrapper<VipTierLimitConfigEntity> wrapper = new LambdaQueryWrapper<VipTierLimitConfigEntity>()
                .eq(VipTierLimitConfigEntity::getTenantId, TenantContext.getTenantId());
        if (StringUtils.hasText(vipTier)) {
            wrapper.eq(VipTierLimitConfigEntity::getVipTier, vipTier.trim().toUpperCase());
        }
        wrapper.orderByAsc(VipTierLimitConfigEntity::getVipTier);
        return vipTierLimitConfigMapper.selectList(wrapper);
    }

    @Override
    public VipTierLimitConfigEntity saveVipTierLimit(VipTierLimitConfigEntity entity) {
        if (!StringUtils.hasText(entity.getVipTier())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "VIP等级不能为空");
        }
        entity.setVipTier(entity.getVipTier().trim().toUpperCase());
        return saveEntity(entity, vipTierLimitConfigMapper);
    }

    @Override
    public void deleteVipTierLimit(Long id) {
        deleteById(id, vipTierLimitConfigMapper);
    }

    private void validateUserLimit(UserLimitConfigEntity entity) {
        if (entity.getUserId() == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "用户ID不能为空");
        }
        if (!StringUtils.hasText(entity.getCurrency())) {
            entity.setCurrency("CNY");
        }
    }

    private <T> T saveEntity(T entity, com.baomidou.mybatisplus.core.mapper.BaseMapper<T> mapper) {
        LocalDateTime now = LocalDateTime.now();
        long tenantId = TenantContext.getTenantId();

        if (entity instanceof UserLimitConfigEntity user) {
            applyTenantAndTimestamps(user, tenantId, now);
            if (user.getId() == null) {
                user.setId(snowflakeIdGenerator.nextId());
                if (user.getStatus() == null) {
                    user.setStatus(1);
                }
                mapper.insert(entity);
            } else {
                mapper.updateById(entity);
            }
        } else if (entity instanceof MatchLimitConfigEntity match) {
            applyTenantAndTimestamps(match, tenantId, now);
            if (match.getId() == null) {
                match.setId(snowflakeIdGenerator.nextId());
                if (match.getStatus() == null) {
                    match.setStatus(1);
                }
                mapper.insert(entity);
            } else {
                mapper.updateById(entity);
            }
        } else if (entity instanceof MarketLimitConfigEntity market) {
            applyTenantAndTimestamps(market, tenantId, now);
            if (market.getId() == null) {
                market.setId(snowflakeIdGenerator.nextId());
                if (market.getStatus() == null) {
                    market.setStatus(1);
                }
                mapper.insert(entity);
            } else {
                mapper.updateById(entity);
            }
        } else if (entity instanceof LeagueLimitConfigEntity league) {
            applyTenantAndTimestamps(league, tenantId, now);
            if (league.getId() == null) {
                league.setId(snowflakeIdGenerator.nextId());
                if (league.getStatus() == null) {
                    league.setStatus(1);
                }
                mapper.insert(entity);
            } else {
                mapper.updateById(entity);
            }
        } else if (entity instanceof VipTierLimitConfigEntity vip) {
            applyTenantAndTimestamps(vip, tenantId, now);
            if (vip.getId() == null) {
                vip.setId(snowflakeIdGenerator.nextId());
                if (vip.getStatus() == null) {
                    vip.setStatus(1);
                }
                mapper.insert(entity);
            } else {
                mapper.updateById(entity);
            }
        }
        return entity;
    }

    private void applyTenantAndTimestamps(Object entity, long tenantId, LocalDateTime now) {
        if (entity instanceof UserLimitConfigEntity user) {
            if (user.getTenantId() == null) {
                user.setTenantId(tenantId);
            }
            if (user.getCreatedAt() == null) {
                user.setCreatedAt(now);
            }
            user.setUpdatedAt(now);
        } else if (entity instanceof MatchLimitConfigEntity match) {
            if (match.getTenantId() == null) {
                match.setTenantId(tenantId);
            }
            if (match.getCreatedAt() == null) {
                match.setCreatedAt(now);
            }
            match.setUpdatedAt(now);
        } else if (entity instanceof MarketLimitConfigEntity market) {
            if (market.getTenantId() == null) {
                market.setTenantId(tenantId);
            }
            if (market.getCreatedAt() == null) {
                market.setCreatedAt(now);
            }
            market.setUpdatedAt(now);
        } else if (entity instanceof LeagueLimitConfigEntity league) {
            if (league.getTenantId() == null) {
                league.setTenantId(tenantId);
            }
            if (league.getCreatedAt() == null) {
                league.setCreatedAt(now);
            }
            league.setUpdatedAt(now);
        } else if (entity instanceof VipTierLimitConfigEntity vip) {
            if (vip.getTenantId() == null) {
                vip.setTenantId(tenantId);
            }
            if (vip.getCreatedAt() == null) {
                vip.setCreatedAt(now);
            }
            vip.setUpdatedAt(now);
        }
    }

    private <T> void deleteById(Long id, com.baomidou.mybatisplus.core.mapper.BaseMapper<T> mapper) {
        if (id == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "ID不能为空");
        }
        if (mapper.deleteById(id) == 0) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "限额配置不存在");
        }
    }

}
