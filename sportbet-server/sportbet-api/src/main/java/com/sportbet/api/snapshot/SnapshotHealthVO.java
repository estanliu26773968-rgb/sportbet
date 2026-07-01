package com.sportbet.api.snapshot;

import java.time.LocalDateTime;

/**
 * Public snapshot subsystem health — CI gate before assertions.
 */
public class SnapshotHealthVO {

    private String status;
    private String schemaVersion;
    private String apiVersion;
    private String buildVersion;
    private String gitCommit;
    private String artifact;
    private boolean ssotReady;
    private LocalDateTime checkedAt;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getSchemaVersion() {
        return schemaVersion;
    }

    public void setSchemaVersion(String schemaVersion) {
        this.schemaVersion = schemaVersion;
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

    public String getArtifact() {
        return artifact;
    }

    public void setArtifact(String artifact) {
        this.artifact = artifact;
    }

    public boolean isSsotReady() {
        return ssotReady;
    }

    public void setSsotReady(boolean ssotReady) {
        this.ssotReady = ssotReady;
    }

    public LocalDateTime getCheckedAt() {
        return checkedAt;
    }

    public void setCheckedAt(LocalDateTime checkedAt) {
        this.checkedAt = checkedAt;
    }
}
