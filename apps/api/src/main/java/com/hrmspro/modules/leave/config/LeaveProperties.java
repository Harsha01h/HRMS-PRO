package com.hrmspro.modules.leave.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.leave")
public class LeaveProperties {

    private int maxPastDaysAllowed = 0;
    private int maxAdvanceDaysAllowed = 365;
    private boolean excludeConfiguredWeeklyOffs = false;
    private boolean allowCancelApprovedFutureOnly = false;

    public int getMaxPastDaysAllowed() {
        return maxPastDaysAllowed;
    }

    public void setMaxPastDaysAllowed(int maxPastDaysAllowed) {
        this.maxPastDaysAllowed = maxPastDaysAllowed;
    }

    public int getMaxAdvanceDaysAllowed() {
        return maxAdvanceDaysAllowed;
    }

    public void setMaxAdvanceDaysAllowed(int maxAdvanceDaysAllowed) {
        this.maxAdvanceDaysAllowed = maxAdvanceDaysAllowed;
    }

    public boolean isExcludeConfiguredWeeklyOffs() {
        return excludeConfiguredWeeklyOffs;
    }

    public void setExcludeConfiguredWeeklyOffs(boolean excludeConfiguredWeeklyOffs) {
        this.excludeConfiguredWeeklyOffs = excludeConfiguredWeeklyOffs;
    }

    public boolean isAllowCancelApprovedFutureOnly() {
        return allowCancelApprovedFutureOnly;
    }

    public void setAllowCancelApprovedFutureOnly(boolean allowCancelApprovedFutureOnly) {
        this.allowCancelApprovedFutureOnly = allowCancelApprovedFutureOnly;
    }
}
