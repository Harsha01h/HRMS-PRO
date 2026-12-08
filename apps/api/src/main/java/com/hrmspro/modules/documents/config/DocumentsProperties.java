package com.hrmspro.modules.documents.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.documents")
public class DocumentsProperties {

    private String storageDir = "./data/documents";
    private long maxFileSizeBytes = 10L * 1024L * 1024L;
    private String timezone = "Asia/Kolkata";
    private List<Integer> reminderDays = new ArrayList<>(List.of(60, 30, 7));
    private boolean notifyHrOnExpiry = true;
    private int retentionDaysAfterArchive = 2555;
    private boolean allowPermanentDeletionBySuperAdmin = true;

    public String getStorageDir() {
        return storageDir;
    }

    public void setStorageDir(String storageDir) {
        this.storageDir = storageDir;
    }

    public long getMaxFileSizeBytes() {
        return maxFileSizeBytes;
    }

    public void setMaxFileSizeBytes(long maxFileSizeBytes) {
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public List<Integer> getReminderDays() {
        return reminderDays;
    }

    public void setReminderDays(List<Integer> reminderDays) {
        this.reminderDays = reminderDays;
    }

    public boolean isNotifyHrOnExpiry() {
        return notifyHrOnExpiry;
    }

    public void setNotifyHrOnExpiry(boolean notifyHrOnExpiry) {
        this.notifyHrOnExpiry = notifyHrOnExpiry;
    }

    public int getRetentionDaysAfterArchive() {
        return retentionDaysAfterArchive;
    }

    public void setRetentionDaysAfterArchive(int retentionDaysAfterArchive) {
        this.retentionDaysAfterArchive = retentionDaysAfterArchive;
    }

    public boolean isAllowPermanentDeletionBySuperAdmin() {
        return allowPermanentDeletionBySuperAdmin;
    }

    public void setAllowPermanentDeletionBySuperAdmin(boolean allowPermanentDeletionBySuperAdmin) {
        this.allowPermanentDeletionBySuperAdmin = allowPermanentDeletionBySuperAdmin;
    }
}
