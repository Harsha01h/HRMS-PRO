package com.hrmspro.modules.reports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hrmspro.modules.reports.domain.ReportGranularity;
import com.hrmspro.modules.reports.service.ReportCalculationSupport;
import com.hrmspro.shared.exception.ApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ExecutiveReportCalculationUnitTest {

    @Test
    void validatesDateWindowsAndCalculatesComparisonSpans() {
        LocalDate today = LocalDate.of(2026, 6, 30);
        var win = ReportCalculationSupport.resolveWindow(LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30), today);

        assertThat(win.prevStart()).isEqualTo(LocalDate.of(2026, 5, 2));
        assertThat(win.prevEnd()).isEqualTo(LocalDate.of(2026, 5, 31));

        assertThatThrownBy(() ->
            ReportCalculationSupport.resolveWindow(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 6, 30), today)
        )
            .isInstanceOf(ApiException.class)
            .extracting(e -> ((ApiException) e).getStatus())
            .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void handlesZeroDenominatorsAndBigDecimalMoneyDeltasSafely() {
        assertThat(ReportCalculationSupport.pct(0L, 0L)).isEqualTo(0.0);
        assertThat(ReportCalculationSupport.pct(BigDecimal.TEN, BigDecimal.ZERO)).isEqualTo(0.0);
        assertThat(ReportCalculationSupport.pct(new BigDecimal("25"), new BigDecimal("200"))).isEqualTo(12.5);

        assertThat(ReportCalculationSupport.bucketKey(LocalDate.of(2026, 6, 15), ReportGranularity.MONTHLY))
            .isEqualTo("2026-06");
        assertThat(ReportCalculationSupport.bucketKey(LocalDate.of(2026, 6, 15), ReportGranularity.YEARLY))
            .isEqualTo("2026");

        var zeroPrev = ReportCalculationSupport.moneyDelta(
            LocalDate.of(2026, 5, 1),
            LocalDate.of(2026, 5, 31),
            new BigDecimal("150000.00"),
            BigDecimal.ZERO
        );
        assertThat(zeroPrev.absoluteDelta()).isEqualByComparingTo("150000.00");
        assertThat(zeroPrev.percentageChange()).isNull();
    }
}
