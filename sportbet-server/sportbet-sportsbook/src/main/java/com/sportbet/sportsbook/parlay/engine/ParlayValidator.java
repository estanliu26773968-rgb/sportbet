package com.sportbet.sportsbook.parlay.engine;

import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.sportsbook.parlay.support.ParlayValidatedLeg;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ParlayValidator {

    private ParlayValidator() {
    }

    public static void validateLegCount(int legCount, int minLegs, int maxLegs) {
        if (legCount < minLegs) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "串关至少需要" + minLegs + "场");
        }
        if (legCount > maxLegs) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, "串关最多支持" + maxLegs + "场");
        }
    }

    public static void validateSameMatchRule(List<ParlayValidatedLeg> legs, boolean allowSameMatch) {
        if (allowSameMatch || legs == null) {
            return;
        }
        Set<Long> matchIds = new HashSet<>();
        for (ParlayValidatedLeg leg : legs) {
            Long matchId = leg.odds().getMatchId();
            if (!matchIds.add(matchId)) {
                throw new BizException(ResultCodeEnum.PARAM_ERROR, "同一场赛事不允许串关多选");
            }
        }
    }

    public static void validateNoDuplicateOdds(List<ParlayValidatedLeg> legs) {
        Set<Long> oddsIds = new HashSet<>();
        for (ParlayValidatedLeg leg : legs) {
            if (!oddsIds.add(leg.odds().getId())) {
                throw new BizException(ResultCodeEnum.PARAM_ERROR, "串关选项重复");
            }
        }
    }
}
