package com.hrmspro.modules.recruitment.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.recruitment")
public class RecruitmentProperties {

    private String resumeStorageDir = "./data/recruitment-resumes";
    private long maxResumeSizeBytes = 10L * 1024L * 1024L;
    private String companyDisplayName = "HRMS Pro";
    private String defaultCurrency = "INR";
    private String timezone = "Asia/Kolkata";
    private boolean allowHrOfferApproval = false;
    private boolean allowManagerCompensationView = false;
    private int candidateRetentionDays = 730;

    public String getResumeStorageDir() {
        return resumeStorageDir;
    }

    public void setResumeStorageDir(String resumeStorageDir) {
        this.resumeStorageDir = resumeStorageDir;
    }

    public long getMaxResumeSizeBytes() {
        return maxResumeSizeBytes;
    }

    public void setMaxResumeSizeBytes(long maxResumeSizeBytes) {
        this.maxResumeSizeBytes = maxResumeSizeBytes;
    }

    public String getCompanyDisplayName() {
        return companyDisplayName;
    }

    public void setCompanyDisplayName(String companyDisplayName) {
        this.companyDisplayName = companyDisplayName;
    }

    public String getDefaultCurrency() {
        return defaultCurrency;
    }

    public void setDefaultCurrency(String defaultCurrency) {
        this.defaultCurrency = defaultCurrency;
    }

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public boolean isAllowHrOfferApproval() {
        return allowHrOfferApproval;
    }

    public void setAllowHrOfferApproval(boolean allowHrOfferApproval) {
        this.allowHrOfferApproval = allowHrOfferApproval;
    }

    public boolean isAllowManagerCompensationView() {
        return allowManagerCompensationView;
    }

    public void setAllowManagerCompensationView(boolean allowManagerCompensationView) {
        this.allowManagerCompensationView = allowManagerCompensationView;
    }

    public int getCandidateRetentionDays() {
        return candidateRetentionDays;
    }

    public void setCandidateRetentionDays(int candidateRetentionDays) {
        this.candidateRetentionDays = candidateRetentionDays;
    }
}
