package com.sportbet.risk.exposure.support;

import com.sportbet.risk.exposure.domain.dto.ExposureCheckRequest;
import com.sportbet.risk.exposure.domain.dto.ExposureLegDTO;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public final class ExposureLiabilityUtil {

    private ExposureLiabilityUtil() {
    }

    public static BigDecimal calcTotalLiability(BigDecimal stake, BigDecimal totalOdds) {
        if (stake == null || totalOdds == null) {
            return BigDecimal.ZERO;
        }
        if (totalOdds.compareTo(BigDecimal.ONE) <= 0) {
            return BigDecimal.ZERO;
        }
        return stake.multiply(totalOdds.subtract(BigDecimal.ONE)).setScale(4, RoundingMode.HALF_UP);
    }

    /**
     * Conservative parlay allocation: full total liability on each leg.
     */
    public static List<ExposureLegDTO> buildLegsWithFullAllocation(ExposureCheckRequest request) {
        List<ExposureLegDTO> legs = new ArrayList<>();
        BigDecimal allocated = request.getTotalLiability();
        if (request.getLegs() == null) {
            return legs;
        }
        for (ExposureLegDTO leg : request.getLegs()) {
            legs.add(ExposureLegDTO.builder()
                    .matchId(leg.getMatchId())
                    .oddsId(leg.getOddsId())
                    .marketType(leg.getMarketType())
                    .selection(leg.getSelection())
                    .odds(leg.getOdds())
                    .allocatedLiability(allocated)
                    .build());
        }
        return legs;
    }
}
