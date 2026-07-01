package com.sportbet.risk.exposure.service;

public interface ExposureReconcileService {

    /**
     * Compare Redis market exposure hashes with MySQL market_exposure rows (all shards).
     */
    int reconcileAllMarkets(boolean autoFix);

    /**
     * Reconcile a single hash shard: oddsId % totalShards == shardId.
     */
    int reconcileShard(int shardId, int totalShards, boolean autoFix);
}
