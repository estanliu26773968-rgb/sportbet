package com.sportbet.api.snapshot;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Exposes Maven / Docker build metadata for snapshot health & CI version lock.
 */
@Component
public class SnapshotBuildInfo {

    private final Optional<BuildProperties> buildProperties;
    private final String gitCommit;
    private final String buildVersion;

    public SnapshotBuildInfo(
            Optional<BuildProperties> buildProperties,
            @Value("${sportbet.snapshot.git-commit:local}") String gitCommit,
            @Value("${sportbet.snapshot.build-version:}") String buildVersionOverride) {
        this.buildProperties = buildProperties;
        this.gitCommit = gitCommit;
        if (buildVersionOverride != null && !buildVersionOverride.isBlank()) {
            this.buildVersion = buildVersionOverride;
        } else {
            this.buildVersion = buildProperties
                    .map(bp -> bp.getVersion() + "+" + bp.getTime())
                    .orElse("1.0.0-SNAPSHOT+local");
        }
    }

    public String getBuildVersion() {
        return buildVersion;
    }

    public String getGitCommit() {
        return gitCommit;
    }

    public String getArtifact() {
        return buildProperties.map(BuildProperties::getArtifact).orElse("sportbet-api");
    }
}
