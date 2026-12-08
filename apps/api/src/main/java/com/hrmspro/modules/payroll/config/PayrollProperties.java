package com.hrmspro.modules.payroll.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.payroll")
public class PayrollProperties {

    private String currencyCode = "INR";
    private String timezone = "Asia/Kolkata";
    private String defaultProrationBasis = "CALENDAR_DAYS";
    private boolean treatMissingAttendanceAsAbsent = false;
    private boolean autoPublishPayslipsOnFinalize = true;
    private boolean enableLateDeduction = false;
    private boolean enableOvertimePay = false;
    private String companyDisplayName = "HRMS Pro";

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode;
    }

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public String getDefaultProrationBasis() {
        return defaultProrationBasis;
    }

    public void setDefaultProrationBasis(String defaultProrationBasis) {
        this.defaultProrationBasis = defaultProrationBasis;
    }

    public boolean isTreatMissingAttendanceAsAbsent() {
        return treatMissingAttendanceAsAbsent;
    }

    public void setTreatMissingAttendanceAsAbsent(boolean treatMissingAttendanceAsAbsent) {
        this.treatMissingAttendanceAsAbsent = treatMissingAttendanceAsAbsent;
    }

    public boolean isAutoPublishPayslipsOnFinalize() {
        return autoPublishPayslipsOnFinalize;
    }

    public void setAutoPublishPayslipsOnFinalize(boolean autoPublishPayslipsOnFinalize) {
        this.autoPublishPayslipsOnFinalize = autoPublishPayslipsOnFinalize;
    }

    public boolean isEnableLateDeduction() {
        return enableLateDeduction;
    }

    public void setEnableLateDeduction(boolean enableLateDeduction) {
        this.enableLateDeduction = enableLateDeduction;
    }

    public boolean isEnableOvertimePay() {
        return enableOvertimePay;
    }

    public void setEnableOvertimePay(boolean enableOvertimePay) {
        this.enableOvertimePay = enableOvertimePay;
    }

    public String getCompanyDisplayName() {
        return companyDisplayName;
    }

    public void setCompanyDisplayName(String companyDisplayName) {
        this.companyDisplayName = companyDisplayName;
    }
}
