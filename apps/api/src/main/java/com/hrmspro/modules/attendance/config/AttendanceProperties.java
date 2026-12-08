package com.hrmspro.modules.attendance.config;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.attendance")
public class AttendanceProperties {

    private String timezone = "Asia/Kolkata";
    private LocalTime workStartTime = LocalTime.of(9, 30);
    private LocalTime workEndTime = LocalTime.of(18, 30);
    private int gracePeriodMinutes = 15;
    private int minFullDayMinutes = 480;
    private int minHalfDayMinutes = 240;
    private Set<DayOfWeek> weeklyOffDays = new LinkedHashSet<>(Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY));

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public LocalTime getWorkStartTime() {
        return workStartTime;
    }

    public void setWorkStartTime(LocalTime workStartTime) {
        this.workStartTime = workStartTime;
    }

    public LocalTime getWorkEndTime() {
        return workEndTime;
    }

    public void setWorkEndTime(LocalTime workEndTime) {
        this.workEndTime = workEndTime;
    }

    public int getGracePeriodMinutes() {
        return gracePeriodMinutes;
    }

    public void setGracePeriodMinutes(int gracePeriodMinutes) {
        this.gracePeriodMinutes = gracePeriodMinutes;
    }

    public int getMinFullDayMinutes() {
        return minFullDayMinutes;
    }

    public void setMinFullDayMinutes(int minFullDayMinutes) {
        this.minFullDayMinutes = minFullDayMinutes;
    }

    public int getMinHalfDayMinutes() {
        return minHalfDayMinutes;
    }

    public void setMinHalfDayMinutes(int minHalfDayMinutes) {
        this.minHalfDayMinutes = minHalfDayMinutes;
    }

    public Set<DayOfWeek> getWeeklyOffDays() {
        return weeklyOffDays;
    }

    public void setWeeklyOffDays(Set<DayOfWeek> weeklyOffDays) {
        this.weeklyOffDays = weeklyOffDays != null ? new LinkedHashSet<>(weeklyOffDays) : new LinkedHashSet<>();
    }
}
