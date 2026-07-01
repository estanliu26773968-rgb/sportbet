package com.sportbet.api.snapshot;

/**
 * Snapshot SSOT contract — CI asserts against these values.
 */
public final class SnapshotConstants {

    /** JSON payload schema version (eventTrace, meta fields). */
    public static final String SCHEMA_VERSION = "1.1";

    /** Snapshot API semantic version. */
    public static final String API_VERSION = "1.0";

    public static final String SOURCE_SSOT = "server-ssot";

    private SnapshotConstants() {
    }
}
