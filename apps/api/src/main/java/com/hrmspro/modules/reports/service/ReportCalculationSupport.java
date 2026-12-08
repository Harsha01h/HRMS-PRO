package com.hrmspro.modules.reports.service;

import com.hrmspro.modules.reports.domain.ReportGranularity;
import com.hrmspro.modules.reports.dto.ExecutiveReportDtos;
import com.hrmspro.shared.exception.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;

public final class ReportCalculationSupport {

    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private ReportCalculationSupport() {
    }

    public static DateWindow resolveWindow(LocalDate startDate, LocalDate endDate, LocalDate today) {
        LocalDate resolvedEnd = endDate != null ? endDate : today;
        LocalDate resolvedStart = startDate != null ? startDate : resolvedEnd.minusMonths(11).withDayOfMonth(1);
        if (resolvedStart.isAfter(resolvedEnd)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "startDate must not be after endDate.");
        }
        long spanDays = Math.max(0L, ChronoUnit.DAYS.between(resolvedStart, resolvedEnd));
        LocalDate prevEnd = resolvedStart.minusDays(1);
        LocalDate prevStart = prevEnd.minusDays(spanDays);
        return new DateWindow(resolvedStart, resolvedEnd, prevStart, prevEnd);
    }

    public static String bucketKey(LocalDate date, ReportGranularity granularity) {
        if (granularity == ReportGranularity.YEARLY) {
            return String.valueOf(date.getYear());
        }
        return YearMonth.from(date).toString();
    }

    static String bucketKey(int year, int month, ReportGranularity granularity) {
        if (granularity == ReportGranularity.YEARLY) {
            return String.valueOf(year);
        }
        return String.format("%04d-%02d", year, month);
    }

    static double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    static BigDecimal money(BigDecimal value) {
        return (value != null ? value : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    public static double pct(long numerator, long denominator) {
        if (denominator <= 0L) {
            return 0.0;
        }
        return round2((numerator * 100.0) / denominator);
    }

    public static double pct(BigDecimal numerator, BigDecimal denominator) {
        if (denominator == null || denominator.compareTo(BigDecimal.ZERO) <= 0) {
            return 0.0;
        }
        BigDecimal num = numerator != null ? numerator : BigDecimal.ZERO;
        return num.multiply(BigDecimal.valueOf(100))
            .divide(denominator, 2, RoundingMode.HALF_UP)
            .doubleValue();
    }

    static List<ExecutiveReportDtos.LabelCountItem> toLabelCounts(Map<String, Long> counts, long total) {
        return counts.entrySet().stream()
            .map(e -> new ExecutiveReportDtos.LabelCountItem(e.getKey(), e.getValue(), pct(e.getValue(), total)))
            .toList();
    }

    static ExecutiveReportDtos.PeriodDelta periodDelta(
        LocalDate prevStart,
        LocalDate prevEnd,
        double current,
        double previous
    ) {
        double absDelta = round2(current - previous);
        Double pctChange = previous > 0.0 ? round2(((current - previous) * 100.0) / previous) : null;
        return new ExecutiveReportDtos.PeriodDelta(prevStart, prevEnd, round2(current), round2(previous), absDelta, pctChange);
    }

    public static ExecutiveReportDtos.MoneyDelta moneyDelta(
        LocalDate prevStart,
        LocalDate prevEnd,
        BigDecimal current,
        BigDecimal previous
    ) {
        BigDecimal cur = money(current);
        BigDecimal prev = money(previous);
        BigDecimal absDelta = cur.subtract(prev).setScale(2, RoundingMode.HALF_UP);
        Double pctChange = prev.compareTo(BigDecimal.ZERO) > 0
            ? absDelta.multiply(BigDecimal.valueOf(100)).divide(prev, 2, RoundingMode.HALF_UP).doubleValue()
            : null;
        return new ExecutiveReportDtos.MoneyDelta(prevStart, prevEnd, cur, prev, absDelta, pctChange);
    }

    public record DateWindow(LocalDate start, LocalDate end, LocalDate prevStart, LocalDate prevEnd) {
    }
}
