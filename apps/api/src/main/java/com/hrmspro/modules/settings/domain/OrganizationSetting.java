package com.hrmspro.modules.settings.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "organization_settings")
public class OrganizationSetting {

    public static final String DEFAULT_KEY = "DEFAULT";

    @Id
    private UUID id;

    @Column(name = "setting_key", nullable = false, unique = true, length = 32)
    private String settingKey = DEFAULT_KEY;

    @Column(name = "company_name", nullable = false, length = 160)
    private String companyName = "HRMS Pro";

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "contact_email", length = 160)
    private String contactEmail = "hr@hrmspro.com";

    @Column(name = "contact_phone", length = 40)
    private String contactPhone = "+91 80 4000 1000";

    @Column(name = "website", length = 240)
    private String website = "https://hrmspro.local";

    @Column(name = "address", length = 500)
    private String address = "Bengaluru, India";

    @Column(name = "timezone", nullable = false, length = 64)
    private String timezone = "Asia/Kolkata";

    @Column(name = "currency_code", nullable = false, length = 8)
    private String currencyCode = "INR";

    @Column(name = "date_format", nullable = false, length = 32)
    private String dateFormat = "dd MMM yyyy";

    @Column(name = "financial_year_start_month", nullable = false)
    private int financialYearStartMonth = 4;

    @Column(name = "exclude_holidays_from_leave", nullable = false)
    private boolean excludeHolidaysFromLeave = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Version
    private long version;

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        if (id == null) id = UUID.randomUUID();
        if (settingKey == null || settingKey.isBlank()) settingKey = DEFAULT_KEY;
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getSettingKey() { return settingKey; }
    public void setSettingKey(String settingKey) { this.settingKey = settingKey; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }
    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }
    public String getDateFormat() { return dateFormat; }
    public void setDateFormat(String dateFormat) { this.dateFormat = dateFormat; }
    public int getFinancialYearStartMonth() { return financialYearStartMonth; }
    public void setFinancialYearStartMonth(int financialYearStartMonth) { this.financialYearStartMonth = financialYearStartMonth; }
    public boolean isExcludeHolidaysFromLeave() { return excludeHolidaysFromLeave; }
    public void setExcludeHolidaysFromLeave(boolean excludeHolidaysFromLeave) { this.excludeHolidaysFromLeave = excludeHolidaysFromLeave; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
