package com.hrmspro.modules.helpdesk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.helpdesk")
public class HelpdeskProperties {

    private String timezone = "Asia/Kolkata";
    private long maxAttachmentSizeBytes = 10L * 1024L * 1024L;
    private int reopenWindowDays = 7;
    private int autoCloseDaysAfterResolution = 0;
    private int approachingSlaMinutesThreshold = 60;
    private int duplicateSubmissionWindowSeconds = 60;
    private boolean allowSeniorManagerConfidentialAccess = false;

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public long getMaxAttachmentSizeBytes() {
        return maxAttachmentSizeBytes;
    }

    public void setMaxAttachmentSizeBytes(long maxAttachmentSizeBytes) {
        this.maxAttachmentSizeBytes = maxAttachmentSizeBytes;
    }

    public int getReopenWindowDays() {
        return reopenWindowDays;
    }

    public void setReopenWindowDays(int reopenWindowDays) {
        this.reopenWindowDays = reopenWindowDays;
    }

    public int getAutoCloseDaysAfterResolution() {
        return autoCloseDaysAfterResolution;
    }

    public void setAutoCloseDaysAfterResolution(int autoCloseDaysAfterResolution) {
        this.autoCloseDaysAfterResolution = autoCloseDaysAfterResolution;
    }

    public int getApproachingSlaMinutesThreshold() {
        return approachingSlaMinutesThreshold;
    }

    public void setApproachingSlaMinutesThreshold(int approachingSlaMinutesThreshold) {
        this.approachingSlaMinutesThreshold = approachingSlaMinutesThreshold;
    }

    public int getDuplicateSubmissionWindowSeconds() {
        return duplicateSubmissionWindowSeconds;
    }

    public void setDuplicateSubmissionWindowSeconds(int duplicateSubmissionWindowSeconds) {
        this.duplicateSubmissionWindowSeconds = duplicateSubmissionWindowSeconds;
    }

    public boolean isAllowSeniorManagerConfidentialAccess() {
        return allowSeniorManagerConfidentialAccess;
    }

    public void setAllowSeniorManagerConfidentialAccess(boolean allowSeniorManagerConfidentialAccess) {
        this.allowSeniorManagerConfidentialAccess = allowSeniorManagerConfidentialAccess;
    }
}
