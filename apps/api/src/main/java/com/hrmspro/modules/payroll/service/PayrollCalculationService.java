package com.hrmspro.modules.payroll.service;

import com.hrmspro.modules.attendance.domain.AttendancePolicy;
import com.hrmspro.modules.attendance.domain.AttendanceRecord;
import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.payroll.domain.CalculationBase;
import com.hrmspro.modules.payroll.domain.CalculationType;
import com.hrmspro.modules.payroll.domain.ComponentType;
import com.hrmspro.modules.payroll.domain.EmployeeSalary;
import com.hrmspro.modules.payroll.domain.PayrollAdjustment;
import com.hrmspro.modules.payroll.domain.PayrollPolicy;
import com.hrmspro.modules.payroll.domain.PayrollRecord;
import com.hrmspro.modules.payroll.domain.PayrollRecordComponent;
import com.hrmspro.modules.payroll.domain.PayrollRecordStatus;
import com.hrmspro.modules.payroll.domain.ProrationBasis;
import com.hrmspro.modules.payroll.domain.SalaryComponent;
import com.hrmspro.modules.payroll.domain.SalaryStructure;
import com.hrmspro.modules.payroll.domain.SalaryStructureComponent;
import com.hrmspro.modules.payroll.dto.StructurePreviewResponse;
import com.hrmspro.shared.exception.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class PayrollCalculationService {

    public static final BigDecimal HUNDRED = new BigDecimal("100");
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final int INTERMEDIATE_SCALE = 6;
    private static final int MONEY_SCALE = 2;

    public StructurePreviewResponse previewStructure(SalaryStructure structure, BigDecimal monthlyGross) {
        BigDecimal gross = roundMoney(monthlyGross);
        Map<String, BigDecimal> monthlyAmounts = resolveMonthlyComponentAmounts(structure, gross);

        BigDecimal earnings = ZERO;
        BigDecimal deductions = ZERO;
        BigDecimal employerContribs = ZERO;
        List<StructurePreviewResponse.Line> lines = new ArrayList<>();

        List<SalaryStructureComponent> ordered = uniqueOrderedComponents(structure);

        for (SalaryStructureComponent sc : ordered) {
            SalaryComponent comp = sc.getSalaryComponent();
            CalculationType calcType = effectiveCalculationType(sc);
            CalculationBase calcBase = effectiveCalculationBase(sc);
            BigDecimal amount = monthlyAmounts.getOrDefault(comp.getCode(), ZERO);

            if (comp.getComponentType() == ComponentType.EARNING) {
                earnings = earnings.add(amount);
            } else if (comp.getComponentType() == ComponentType.DEDUCTION) {
                deductions = deductions.add(amount);
            } else if (comp.getComponentType() == ComponentType.EMPLOYER_CONTRIBUTION) {
                employerContribs = employerContribs.add(amount);
            }

            lines.add(new StructurePreviewResponse.Line(
                comp.getCode(),
                comp.getName(),
                comp.getComponentType(),
                calcType,
                calcBase,
                roundMoney(sc.getAmountOrPercentage()),
                amount
            ));
        }

        return new StructurePreviewResponse(
            structure.getId(),
            structure.getCode(),
            structure.getName(),
            gross,
            roundMoney(earnings),
            roundMoney(deductions),
            roundMoney(employerContribs),
            roundMoney(earnings.subtract(deductions)),
            lines
        );
    }

    public Map<String, BigDecimal> resolveMonthlyComponentAmounts(SalaryStructure structure, BigDecimal monthlyGross) {
        Map<String, BigDecimal> amounts = new LinkedHashMap<>();
        List<SalaryStructureComponent> basicDependent = new ArrayList<>();

        for (SalaryStructureComponent sc : uniqueOrderedComponents(structure)) {
            SalaryComponent comp = sc.getSalaryComponent();
            CalculationType calcType = effectiveCalculationType(sc);
            CalculationBase calcBase = effectiveCalculationBase(sc);

            if (calcType == CalculationType.FIXED) {
                amounts.put(comp.getCode(), roundMoney(sc.getAmountOrPercentage()));
            } else if (calcBase == CalculationBase.MONTHLY_GROSS) {
                BigDecimal val = monthlyGross.multiply(sc.getAmountOrPercentage())
                    .divide(HUNDRED, MONEY_SCALE, RoundingMode.HALF_UP);
                amounts.put(comp.getCode(), val);
            } else if (calcBase == CalculationBase.BASIC) {
                if ("BASIC".equalsIgnoreCase(comp.getCode())) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Cyclic calculation: BASIC component cannot depend on BASIC.");
                }
                basicDependent.add(sc);
            } else {
                amounts.put(comp.getCode(), ZERO);
            }
        }

        if (!basicDependent.isEmpty()) {
            BigDecimal basicAmount = amounts.entrySet().stream()
                .filter(e -> "BASIC".equalsIgnoreCase(e.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElseThrow(() -> new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Salary structure contains percentage-of-BASIC components without a BASIC component."
                ));

            for (SalaryStructureComponent sc : basicDependent) {
                SalaryComponent comp = sc.getSalaryComponent();
                BigDecimal val = basicAmount.multiply(sc.getAmountOrPercentage())
                    .divide(HUNDRED, MONEY_SCALE, RoundingMode.HALF_UP);
                amounts.put(comp.getCode(), val);
            }
        }

        return amounts;
    }

    public void computeAndPopulateRecord(
        PayrollRecord record,
        Employee employee,
        YearMonth yearMonth,
        PayrollPolicy policy,
        AttendancePolicy attendancePolicy,
        List<EmployeeSalary> salarySegments,
        List<AttendanceRecord> attendanceRecords,
        List<LeaveRequest> approvedLeaves
    ) {
        LocalDate monthStart = yearMonth.atDay(1);
        LocalDate monthEnd = yearMonth.atEndOfMonth();

        LocalDate activeStart = employee.getDateOfJoining().isAfter(monthStart) ? employee.getDateOfJoining() : monthStart;
        LocalDate activeEnd = monthEnd;
        if (employee.getDateOfExit() != null && employee.getDateOfExit().isBefore(activeEnd)) {
            activeEnd = employee.getDateOfExit();
        }

        record.setEmployeeCodeSnapshot(employee.getEmployeeCode());
        record.setEmployeeNameSnapshot(employee.getFirstName() + " " + employee.getLastName());
        record.setDepartmentNameSnapshot(employee.getDepartment() != null ? employee.getDepartment().getDepartmentName() : "Unassigned");
        record.setDesignationSnapshot(employee.getDesignation());
        record.setCurrencyCode(policy.getCurrencyCode());
        record.setPeriodStart(monthStart);
        record.setPeriodEnd(monthEnd);
        record.setCalculatedAt(OffsetDateTime.now());
        record.getComponentLines().clear();

        Set<DayOfWeek> weeklyOffs = attendancePolicy.getWeeklyOffDays();
        ProrationBasis prorationBasis = policy.getProrationBasis();

        int scheduledWorkingDaysInt = countWorkingDays(monthStart, monthEnd, weeklyOffs);
        BigDecimal scheduledWorkingDays = BigDecimal.valueOf(scheduledWorkingDaysInt).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalDaysInBasis = prorationBasis == ProrationBasis.CALENDAR_DAYS
            ? BigDecimal.valueOf(yearMonth.lengthOfMonth()).setScale(2, RoundingMode.HALF_UP)
            : BigDecimal.valueOf(Math.max(1, scheduledWorkingDaysInt)).setScale(2, RoundingMode.HALF_UP);

        record.setScheduledWorkingDays(scheduledWorkingDays);
        record.setTotalDaysInBasis(totalDaysInBasis);

        if (activeStart.isAfter(activeEnd) || salarySegments.isEmpty()) {
            populateMissingSalaryRecord(record, "No active salary configuration covers this payroll period.");
            return;
        }

        Map<LocalDate, AttendanceRecord> attendanceByDate = new HashMap<>();
        for (AttendanceRecord ar : attendanceRecords) {
            attendanceByDate.put(ar.getAttendanceDate(), ar);
        }

        List<SalarySegmentSlice> slices = buildOrderedSlices(activeStart, activeEnd, salarySegments);
        if (slices.isEmpty()) {
            populateMissingSalaryRecord(record, "No active salary assignment matches the employee's tenure dates in this period.");
            return;
        }

        List<String> warnings = new ArrayList<>();
        if (slices.size() > 1) {
            warnings.add("Mid-month salary revision applied across " + slices.size() + " salary segments.");
        }
        if (employee.getDateOfJoining().isAfter(monthStart) && !employee.getDateOfJoining().isAfter(monthEnd)) {
            warnings.add("Mid-month join proration from " + employee.getDateOfJoining() + ".");
        }
        if (employee.getDateOfExit() != null && !employee.getDateOfExit().isAfter(monthEnd) && !employee.getDateOfExit().isBefore(monthStart)) {
            warnings.add("Mid-month exit proration up to " + employee.getDateOfExit() + ".");
        }

        BigDecimal totalAttended = BigDecimal.ZERO;
        BigDecimal totalPaidLeave = BigDecimal.ZERO;
        BigDecimal totalUnpaidLeave = BigDecimal.ZERO;
        BigDecimal totalAbsent = BigDecimal.ZERO;
        BigDecimal totalLop = BigDecimal.ZERO;
        BigDecimal totalPayable = BigDecimal.ZERO;
        int totalLateCount = 0;
        long totalOvertimeMinutes = 0;

        // Aggregate per-component calculated amounts across revision segments.
        Map<String, ComponentAccumulator> componentAccumulators = new LinkedHashMap<>();
        BigDecimal proratedGrossSum = BigDecimal.ZERO;
        EmployeeSalary latestSegment = slices.get(slices.size() - 1).salary();

        for (SalarySegmentSlice slice : slices) {
            EmployeeSalary salary = slice.salary();
            SalaryStructure structure = salary.getSalaryStructure();
            Map<String, BigDecimal> monthlyAmounts = resolveMonthlyComponentAmounts(structure, salary.getMonthlyGross());

            BigDecimal segPayable = BigDecimal.ZERO;
            BigDecimal segActiveDaysInBasis = BigDecimal.ZERO;
            int segLateCount = 0;

            LocalDate cursor = slice.startDate();
            while (!cursor.isAfter(slice.endDate())) {
                DayClassification day = classifyDay(cursor, weeklyOffs, attendanceByDate.get(cursor), approvedLeaves, policy.isTreatMissingAttendanceAsAbsent());
                totalAttended = totalAttended.add(day.attendedDays());
                totalPaidLeave = totalPaidLeave.add(day.paidLeaveDays());
                totalUnpaidLeave = totalUnpaidLeave.add(day.unpaidLeaveDays());
                totalAbsent = totalAbsent.add(day.absentDays());
                totalLop = totalLop.add(day.lopDays());
                if (day.lateRecord()) {
                    segLateCount++;
                    totalLateCount++;
                }
                if (policy.isEnableOvertimePay() && day.workingMinutes() > attendancePolicy.getMinFullDayMinutes()) {
                    totalOvertimeMinutes += (day.workingMinutes() - attendancePolicy.getMinFullDayMinutes());
                }

                boolean countsTowardBasis = prorationBasis == ProrationBasis.CALENDAR_DAYS || !weeklyOffs.contains(cursor.getDayOfWeek());
                if (countsTowardBasis) {
                    segActiveDaysInBasis = segActiveDaysInBasis.add(BigDecimal.ONE);
                    BigDecimal dayPayable = BigDecimal.ONE.subtract(day.lopDays()).max(BigDecimal.ZERO);
                    segPayable = segPayable.add(dayPayable);
                }
                cursor = cursor.plusDays(1);
            }

            if (policy.isEnableLateDeduction() && policy.getLateThresholdDays() > 0 && segLateCount >= policy.getLateThresholdDays()) {
                int units = segLateCount / policy.getLateThresholdDays();
                BigDecimal extraLateLop = policy.getLatePenaltyFractionPerUnit().multiply(BigDecimal.valueOf(units));
                BigDecimal appliedExtra = extraLateLop.min(segPayable);
                segPayable = segPayable.subtract(appliedExtra);
                totalLop = totalLop.add(appliedExtra);
            }

            totalPayable = totalPayable.add(segPayable);

            BigDecimal proratedSegmentGross = salary.getMonthlyGross()
                .multiply(segPayable)
                .divide(totalDaysInBasis, 8, RoundingMode.HALF_UP);
            proratedGrossSum = proratedGrossSum.add(proratedSegmentGross);

            List<SalaryStructureComponent> orderedComponents = uniqueOrderedComponents(structure);

            for (SalaryStructureComponent sc : orderedComponents) {
                SalaryComponent comp = sc.getSalaryComponent();
                BigDecimal monthlyAmt = monthlyAmounts.getOrDefault(comp.getCode(), ZERO);
                BigDecimal numeratorDays = sc.isProratable() ? segPayable : segActiveDaysInBasis;
                // Multiply before dividing so repeating fractions like 10/30 or 27.5/30 remain exact.
                BigDecimal segAmt = monthlyAmt
                    .multiply(numeratorDays)
                    .divide(totalDaysInBasis, 8, RoundingMode.HALF_UP);

                componentAccumulators.compute(comp.getCode(), (k, existing) -> {
                    if (existing == null) {
                        return new ComponentAccumulator(
                            comp,
                            effectiveCalculationType(sc),
                            effectiveCalculationBase(sc),
                            roundMoney(sc.getAmountOrPercentage()),
                            roundMoney(monthlyAmt),
                            segAmt,
                            sc.isProratable(),
                            sc.getDisplayOrder()
                        );
                    }
                    existing.addAmount(segAmt, roundMoney(monthlyAmt));
                    return existing;
                });
            }
        }

        if (policy.isEnableOvertimePay() && totalOvertimeMinutes > 0 && latestSegment != null) {
            BigDecimal stdDailyMinutes = BigDecimal.valueOf(Math.max(1, attendancePolicy.getMinFullDayMinutes()));
            BigDecimal dailyRate = latestSegment.getMonthlyGross().divide(totalDaysInBasis, INTERMEDIATE_SCALE, RoundingMode.HALF_UP);
            BigDecimal overtimePay = dailyRate
                .multiply(BigDecimal.valueOf(totalOvertimeMinutes))
                .divide(stdDailyMinutes, INTERMEDIATE_SCALE, RoundingMode.HALF_UP)
                .multiply(policy.getOvertimeMultiplier());
            componentAccumulators.put("OVERTIME", new ComponentAccumulator(
                null,
                CalculationType.FIXED,
                CalculationBase.NONE,
                policy.getOvertimeMultiplier(),
                roundMoney(overtimePay),
                overtimePay,
                false,
                999
            ));
        }

        BigDecimal earningsSum = ZERO;
        BigDecimal deductionsSum = ZERO;
        BigDecimal employerContribSum = ZERO;

        for (ComponentAccumulator acc : componentAccumulators.values()) {
            BigDecimal rounded = roundMoney(acc.accumulatedAmount);
            PayrollRecordComponent line = new PayrollRecordComponent();
            line.setPayrollRecord(record);
            line.setSalaryComponent(acc.salaryComponent);
            line.setComponentCode(acc.componentCode());
            line.setComponentName(acc.componentName());
            line.setComponentType(acc.componentType());
            line.setCalculationType(acc.calculationType);
            line.setCalculationBase(acc.calculationBase);
            line.setConfiguredValue(acc.configuredValue);
            line.setBaseMonthlyAmount(acc.baseMonthlyAmount);
            line.setCalculatedAmount(rounded);
            line.setProrated(acc.prorated);
            line.setDisplayOrder(acc.displayOrder);
            record.getComponentLines().add(line);

            if (line.getComponentType() == ComponentType.EARNING) {
                earningsSum = earningsSum.add(rounded);
            } else if (line.getComponentType() == ComponentType.DEDUCTION) {
                deductionsSum = deductionsSum.add(rounded);
            } else if (line.getComponentType() == ComponentType.EMPLOYER_CONTRIBUTION) {
                employerContribSum = employerContribSum.add(rounded);
            }
        }

        BigDecimal manualEarnings = ZERO;
        BigDecimal manualDeductions = ZERO;
        for (PayrollAdjustment adj : record.getAdjustments()) {
            if (adj.getAdjustmentType() == ComponentType.EARNING) {
                manualEarnings = manualEarnings.add(roundMoney(adj.getAmount()));
            } else if (adj.getAdjustmentType() == ComponentType.DEDUCTION) {
                manualDeductions = manualDeductions.add(roundMoney(adj.getAmount()));
            }
        }

        BigDecimal netPay = roundMoney(
            earningsSum.add(manualEarnings).subtract(deductionsSum).subtract(manualDeductions)
        );

        record.setSalaryStructureNameSnapshot(latestSegment.getSalaryStructure().getName());
        record.setMonthlyGrossConfigured(roundMoney(latestSegment.getMonthlyGross()));
        record.setAttendedDays(roundMoney(totalAttended));
        record.setPaidLeaveDays(roundMoney(totalPaidLeave));
        record.setUnpaidLeaveDays(roundMoney(totalUnpaidLeave));
        record.setAbsentDays(roundMoney(totalAbsent));
        record.setLopDays(roundMoney(totalLop));
        record.setPayableDays(roundMoney(totalPayable));
        record.setProratedGross(roundMoney(proratedGrossSum));
        // LOP is applied strictly once via payableDays proration; never subtract a second LOP deduction.
        record.setLopDeductionAmount(ZERO);
        record.setTotalEarnings(roundMoney(earningsSum.add(manualEarnings)));
        record.setTotalDeductions(roundMoney(deductionsSum.add(manualDeductions)));
        record.setManualEarningsAdjustment(roundMoney(manualEarnings));
        record.setManualDeductionsAdjustment(roundMoney(manualDeductions));
        record.setEmployerContributions(roundMoney(employerContribSum));
        record.setNetPay(netPay);

        if (netPay.compareTo(BigDecimal.ZERO) < 0) {
            warnings.add("Negative net pay (" + policy.getCurrencyCode() + " " + netPay + ") requires review before finalization.");
            record.setStatus(PayrollRecordStatus.FLAGGED);
        } else {
            record.setStatus(PayrollRecordStatus.CALCULATED);
        }

        record.setWarningMessage(warnings.isEmpty() ? null : String.join(" ", warnings));
        record.setCalculationNotes(buildNotes(prorationBasis, totalPayable, totalDaysInBasis, totalLop, totalLateCount, policy));
    }

    public void recalculateAdjustmentsOnly(PayrollRecord record, PayrollPolicy policy) {
        BigDecimal componentEarnings = ZERO;
        BigDecimal componentDeductions = ZERO;
        for (PayrollRecordComponent line : record.getComponentLines()) {
            if (line.getComponentType() == ComponentType.EARNING) {
                componentEarnings = componentEarnings.add(line.getCalculatedAmount());
            } else if (line.getComponentType() == ComponentType.DEDUCTION) {
                componentDeductions = componentDeductions.add(line.getCalculatedAmount());
            }
        }
        BigDecimal manualEarnings = ZERO;
        BigDecimal manualDeductions = ZERO;
        for (PayrollAdjustment adj : record.getAdjustments()) {
            if (adj.getAdjustmentType() == ComponentType.EARNING) {
                manualEarnings = manualEarnings.add(roundMoney(adj.getAmount()));
            } else if (adj.getAdjustmentType() == ComponentType.DEDUCTION) {
                manualDeductions = manualDeductions.add(roundMoney(adj.getAmount()));
            }
        }
        BigDecimal netPay = roundMoney(
            componentEarnings.add(manualEarnings).subtract(componentDeductions).subtract(manualDeductions)
        );
        record.setManualEarningsAdjustment(roundMoney(manualEarnings));
        record.setManualDeductionsAdjustment(roundMoney(manualDeductions));
        record.setTotalEarnings(roundMoney(componentEarnings.add(manualEarnings)));
        record.setTotalDeductions(roundMoney(componentDeductions.add(manualDeductions)));
        record.setNetPay(netPay);
        if (netPay.compareTo(BigDecimal.ZERO) < 0) {
            record.setStatus(PayrollRecordStatus.FLAGGED);
            record.setWarningMessage("Negative net pay (" + policy.getCurrencyCode() + " " + netPay + ") requires review before finalization.");
        } else if (record.getMonthlyGrossConfigured().compareTo(BigDecimal.ZERO) > 0) {
            record.setStatus(PayrollRecordStatus.CALCULATED);
            if (record.getWarningMessage() != null && record.getWarningMessage().startsWith("Negative net pay")) {
                record.setWarningMessage(null);
            }
        }
    }

    private void populateMissingSalaryRecord(PayrollRecord record, String message) {
        record.setSalaryStructureNameSnapshot("Not Configured");
        record.setMonthlyGrossConfigured(ZERO);
        record.setAttendedDays(ZERO);
        record.setPaidLeaveDays(ZERO);
        record.setUnpaidLeaveDays(ZERO);
        record.setAbsentDays(ZERO);
        record.setLopDays(ZERO);
        record.setPayableDays(ZERO);
        record.setProratedGross(ZERO);
        record.setTotalEarnings(ZERO);
        record.setTotalDeductions(ZERO);
        record.setLopDeductionAmount(ZERO);
        record.setManualEarningsAdjustment(ZERO);
        record.setManualDeductionsAdjustment(ZERO);
        record.setEmployerContributions(ZERO);
        record.setNetPay(ZERO);
        record.setStatus(PayrollRecordStatus.FLAGGED);
        record.setWarningMessage(message);
        record.setCalculationNotes(message);
    }

    private DayClassification classifyDay(
        LocalDate date,
        Set<DayOfWeek> weeklyOffs,
        AttendanceRecord attendance,
        List<LeaveRequest> approvedLeaves,
        boolean treatMissingAsAbsent
    ) {
        BigDecimal paidLeave = BigDecimal.ZERO;
        BigDecimal unpaidLeave = BigDecimal.ZERO;
        BigDecimal half = new BigDecimal("0.50");

        for (LeaveRequest lr : approvedLeaves) {
            if (!date.isBefore(lr.getStartDate()) && !date.isAfter(lr.getEndDate())) {
                BigDecimal portion = lr.isHalfDay() ? half : BigDecimal.ONE;
                if (lr.getLeaveType().isPaid()) {
                    paidLeave = paidLeave.add(portion).min(BigDecimal.ONE);
                } else {
                    unpaidLeave = unpaidLeave.add(portion).min(BigDecimal.ONE);
                }
            }
        }

        boolean isWeeklyOff = weeklyOffs.contains(date.getDayOfWeek());
        BigDecimal totalLeaveOnDay = paidLeave.add(unpaidLeave).min(BigDecimal.ONE);

        if (attendance != null) {
            AttendanceStatus status = attendance.getStatus();
            int mins = attendance.getTotalWorkingMinutes() != null ? attendance.getTotalWorkingMinutes() : 0;
            boolean late = status == AttendanceStatus.LATE;

            if (status == AttendanceStatus.PRESENT || status == AttendanceStatus.LATE) {
                BigDecimal attended = BigDecimal.ONE.subtract(totalLeaveOnDay).max(BigDecimal.ZERO);
                return new DayClassification(attended, paidLeave, unpaidLeave, BigDecimal.ZERO, unpaidLeave, late, mins);
            }
            if (status == AttendanceStatus.HALF_DAY) {
                BigDecimal attended = half;
                BigDecimal uncovered = BigDecimal.ONE.subtract(attended).subtract(totalLeaveOnDay).max(BigDecimal.ZERO);
                BigDecimal lop = unpaidLeave.add(uncovered).min(BigDecimal.ONE);
                return new DayClassification(attended, paidLeave, unpaidLeave, uncovered, lop, false, mins);
            }
            if (status == AttendanceStatus.HOLIDAY || status == AttendanceStatus.WEEKLY_OFF) {
                return new DayClassification(BigDecimal.ZERO, paidLeave, unpaidLeave, BigDecimal.ZERO, unpaidLeave, false, 0);
            }
            if (status == AttendanceStatus.ON_LEAVE) {
                return new DayClassification(BigDecimal.ZERO, paidLeave, unpaidLeave, BigDecimal.ZERO, unpaidLeave, false, 0);
            }
            // AttendanceStatus.ABSENT: approved leave takes precedence so unpaid leave is never double-counted with ABSENT.
            BigDecimal uncoveredAbsent = BigDecimal.ONE.subtract(totalLeaveOnDay).max(BigDecimal.ZERO);
            BigDecimal lop = unpaidLeave.add(uncoveredAbsent).min(BigDecimal.ONE);
            return new DayClassification(BigDecimal.ZERO, paidLeave, unpaidLeave, uncoveredAbsent, lop, false, 0);
        }

        if (totalLeaveOnDay.compareTo(BigDecimal.ZERO) > 0) {
            return new DayClassification(BigDecimal.ZERO, paidLeave, unpaidLeave, BigDecimal.ZERO, unpaidLeave, false, 0);
        }
        if (isWeeklyOff) {
            return new DayClassification(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false, 0);
        }
        if (treatMissingAsAbsent) {
            return new DayClassification(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ONE, false, 0);
        }
        return new DayClassification(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false, 0);
    }

    private List<SalarySegmentSlice> buildOrderedSlices(
        LocalDate activeStart,
        LocalDate activeEnd,
        List<EmployeeSalary> segments
    ) {
        List<SalarySegmentSlice> result = new ArrayList<>();
        List<EmployeeSalary> sorted = segments.stream()
            .sorted(Comparator.comparing(EmployeeSalary::getEffectiveFrom))
            .toList();

        for (EmployeeSalary es : sorted) {
            LocalDate start = es.getEffectiveFrom().isAfter(activeStart) ? es.getEffectiveFrom() : activeStart;
            LocalDate end = es.getEffectiveTo() != null && es.getEffectiveTo().isBefore(activeEnd)
                ? es.getEffectiveTo()
                : activeEnd;
            if (!start.isAfter(end)) {
                result.add(new SalarySegmentSlice(start, end, es));
            }
        }
        return result;
    }

    public int countWorkingDays(LocalDate start, LocalDate end, Set<DayOfWeek> weeklyOffs) {
        int count = 0;
        LocalDate d = start;
        while (!d.isAfter(end)) {
            if (!weeklyOffs.contains(d.getDayOfWeek())) {
                count++;
            }
            d = d.plusDays(1);
        }
        return count;
    }

    public CalculationType effectiveCalculationType(SalaryStructureComponent sc) {
        return sc.getOverrideCalculationType() != null
            ? sc.getOverrideCalculationType()
            : sc.getSalaryComponent().getCalculationType();
    }

    public CalculationBase effectiveCalculationBase(SalaryStructureComponent sc) {
        return sc.getOverrideCalculationBase() != null
            ? sc.getOverrideCalculationBase()
            : sc.getSalaryComponent().getCalculationBase();
    }

    private List<SalaryStructureComponent> uniqueOrderedComponents(SalaryStructure structure) {
        Map<String, SalaryStructureComponent> byCode = new LinkedHashMap<>();
        structure.getComponents().stream()
            .sorted(Comparator.comparingInt(SalaryStructureComponent::getDisplayOrder))
            .forEach(sc -> byCode.putIfAbsent(sc.getSalaryComponent().getCode().toUpperCase(), sc));
        return new ArrayList<>(byCode.values());
    }

    public static BigDecimal roundMoney(BigDecimal value) {
        return value == null ? ZERO : value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private String buildNotes(
        ProrationBasis basis,
        BigDecimal payableDays,
        BigDecimal totalDaysInBasis,
        BigDecimal lopDays,
        int lateCount,
        PayrollPolicy policy
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("Basis: ").append(basis.name())
            .append(", Payable: ").append(roundMoney(payableDays))
            .append("/").append(roundMoney(totalDaysInBasis))
            .append(", LOP: ").append(roundMoney(lopDays)).append(" day(s) applied via payable-day proration.");
        if (lateCount > 0) {
            sb.append(" Late days observed: ").append(lateCount)
                .append(policy.isEnableLateDeduction() ? " (late penalty enabled)." : " (no late pay deduction per policy).");
        }
        if (!policy.isTreatMissingAttendanceAsAbsent()) {
            sb.append(" Unrecorded days treated per attendance policy without silent absent deduction.");
        }
        return sb.toString();
    }

    private record SalarySegmentSlice(LocalDate startDate, LocalDate endDate, EmployeeSalary salary) {
    }

    private record DayClassification(
        BigDecimal attendedDays,
        BigDecimal paidLeaveDays,
        BigDecimal unpaidLeaveDays,
        BigDecimal absentDays,
        BigDecimal lopDays,
        boolean lateRecord,
        int workingMinutes
    ) {
    }

    private static final class ComponentAccumulator {
        private final SalaryComponent salaryComponent;
        private final CalculationType calculationType;
        private final CalculationBase calculationBase;
        private final BigDecimal configuredValue;
        private BigDecimal baseMonthlyAmount;
        private BigDecimal accumulatedAmount;
        private final boolean prorated;
        private final int displayOrder;

        private ComponentAccumulator(
            SalaryComponent salaryComponent,
            CalculationType calculationType,
            CalculationBase calculationBase,
            BigDecimal configuredValue,
            BigDecimal baseMonthlyAmount,
            BigDecimal accumulatedAmount,
            boolean prorated,
            int displayOrder
        ) {
            this.salaryComponent = salaryComponent;
            this.calculationType = calculationType;
            this.calculationBase = calculationBase;
            this.configuredValue = configuredValue;
            this.baseMonthlyAmount = baseMonthlyAmount;
            this.accumulatedAmount = accumulatedAmount;
            this.prorated = prorated;
            this.displayOrder = displayOrder;
        }

        void addAmount(BigDecimal delta, BigDecimal latestMonthly) {
            this.accumulatedAmount = this.accumulatedAmount.add(delta);
            this.baseMonthlyAmount = latestMonthly;
        }

        String componentCode() {
            return salaryComponent != null ? salaryComponent.getCode() : "OVERTIME";
        }

        String componentName() {
            return salaryComponent != null ? salaryComponent.getName() : "Overtime Pay";
        }

        ComponentType componentType() {
            return salaryComponent != null ? salaryComponent.getComponentType() : ComponentType.EARNING;
        }
    }
}
