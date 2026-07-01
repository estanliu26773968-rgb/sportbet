package com.sportbet.risk.exposure.service;

public interface ProductionConsistencyService {

    /**
     * Enforce wallet / exposure / settlement invariants; auto-fix on mismatch.
     */
    ConsistencyReport enforceInvariants(boolean autoFix);

    record ConsistencyReport(
            int walletMismatchesFixed,
            int exposureStateFixed,
            int settledExposureFixed,
            int redisReconcileFixed,
            boolean allConsistent) {
    }
}
