package com.hrmspro.modules.payroll;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hrmspro.modules.attendance.domain.AttendancePolicy;
import com.hrmspro.modules.attendance.domain.AttendanceRecord;
import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.domain.LeaveStatus;
import com.hrmspro.modules.leave.domain.LeaveType;
import com.hrmspro.modules.payroll.domain.CalculationBase;
import com.hrmspro.modules.payroll.domain.CalculationType;
import com.hrmspro.modules.payroll.domain.ComponentType;
import com.hrmspro.modules.payroll.domain.EmployeeSalary;
import com.hrmspro.modules.payroll.domain.PayrollAdjustment;
import com.hrmspro.modules.payroll.domain.PayrollPolicy;
import com.hrmspro.modules.payroll.domain.PayrollRecord;
import com.hrmspro.modules.payroll.domain.PayrollRecordStatus;
import com.hrmspro.modules.payroll.domain.ProrationBasis;
import com.hrmspro.modules.payroll.domain.SalaryComponent;
import com.hrmspro.modules.payroll.domain.SalaryStructure;
import com.hrmspro.modules.payroll.domain.SalaryStructureComponent;
import com.hrmspro.modules.payroll.service.PayrollCalculationService;
import com.hrmspro.shared.exception.ApiException;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PayrollCalculationServiceTest {

    private final PayrollCalculationService engine = new PayrollCalculationService();

    @Test
    void calculatesStandardMonthlyPayrollWithSeparateEmployerContribution() {
        Employee emp = makeEmployee("EMP-100", LocalDate.of(2025, 1, 1), null);
        SalaryStructure structure = makeStandardStructure();
        EmployeeSalary salary = makeSalary(emp, structure, "50000.00", LocalDate.of(2026, 1, 1), null);
        PayrollPolicy policy = makePolicy(ProrationBasis.CALENDAR_DAYS, false);
        AttendancePolicy attPolicy = makeAttendancePolicy();

        PayrollRecord record = new PayrollRecord();
        engine.computeAndPopulateRecord(
            record,
            emp,
            YearMonth.of(2026, 4), // 30 days
            policy,
            attPolicy,
            List.of(salary),
            List.of(),
            List.of()
        );

        // Basic = 25000, HRA = 10000, Special = 15000 -> Gross = 50000
        // PF_EMP = 12% of 25000 = 3000, PT = 200 -> Deductions = 3200
        // PF_EMPR = 3000 (not subtracted from Net Pay)
        assertThat(record.getStatus()).isEqualTo(PayrollRecordStatus.CALCULATED);
        assertThat(record.getPayableDays()).isEqualByComparingTo("30.00");
        assertThat(record.getTotalEarnings()).isEqualByComparingTo("50000.00");
        assertThat(record.getTotalDeductions()).isEqualByComparingTo("3200.00");
        assertThat(record.getEmployerContributions()).isEqualByComparingTo("3000.00");
        assertThat(record.getNetPay()).isEqualByComparingTo("46800.00");
    }

    @Test
    void handlesLeapYearFebruaryAndWorkingDaysBasisDeterministically() {
        Employee emp = makeEmployee("EMP-101", LocalDate.of(2023, 1, 1), null);
        SalaryStructure structure = makeStandardStructure();
        EmployeeSalary salary = makeSalary(emp, structure, "58000.00", LocalDate.of(2023, 1, 1), null);

        PayrollPolicy leapCalPolicy = makePolicy(ProrationBasis.CALENDAR_DAYS, false);
        AttendancePolicy attPolicy = makeAttendancePolicy();

        PayrollRecord leapRecord = new PayrollRecord();
        engine.computeAndPopulateRecord(
            leapRecord,
            emp,
            YearMonth.of(2024, 2), // 29 calendar days
            leapCalPolicy,
            attPolicy,
            List.of(salary),
            List.of(),
            List.of()
        );
        assertThat(leapRecord.getTotalDaysInBasis()).isEqualByComparingTo("29.00");
        assertThat(leapRecord.getPayableDays()).isEqualByComparingTo("29.00");
        assertThat(leapRecord.getTotalEarnings()).isEqualByComparingTo("58000.00");

        PayrollPolicy workDaysPolicy = makePolicy(ProrationBasis.WORKING_DAYS, false);
        // April 2026 has 30 days, 4 Saturdays + 4 Sundays = 8 weekly offs -> 22 working days
        PayrollRecord workRecord = new PayrollRecord();
        LeaveType lopType = makeLeaveType("UNPAID", false, true);
        LeaveRequest twoDaysLop = makeApprovedLeave(emp, lopType, LocalDate.of(2026, 4, 6), LocalDate.of(2026, 4, 7), "2.0", false);
        engine.computeAndPopulateRecord(
            workRecord,
            emp,
            YearMonth.of(2026, 4),
            workDaysPolicy,
            attPolicy,
            List.of(makeSalary(emp, structure, "44000.00", LocalDate.of(2025, 1, 1), null)),
            List.of(),
            List.of(twoDaysLop)
        );
        assertThat(workRecord.getTotalDaysInBasis()).isEqualByComparingTo("22.00");
        assertThat(workRecord.getPayableDays()).isEqualByComparingTo("20.00");
        assertThat(workRecord.getTotalEarnings()).isEqualByComparingTo("40000.00");
    }

    @Test
    void handlesMidMonthJoiningAndMidMonthExitProration() {
        SalaryStructure structure = makeStandardStructure();
        PayrollPolicy policy = makePolicy(ProrationBasis.CALENDAR_DAYS, false);
        AttendancePolicy attPolicy = makeAttendancePolicy();

        // Joins on April 16 in 30-day month -> 15 payable days -> 50% earnings
        Employee joiner = makeEmployee("EMP-JOIN", LocalDate.of(2026, 4, 16), null);
        PayrollRecord joinRec = new PayrollRecord();
        engine.computeAndPopulateRecord(
            joinRec,
            joiner,
            YearMonth.of(2026, 4),
            policy,
            attPolicy,
            List.of(makeSalary(joiner, structure, "60000.00", LocalDate.of(2026, 4, 16), null)),
            List.of(),
            List.of()
        );
        assertThat(joinRec.getPayableDays()).isEqualByComparingTo("15.00");
        assertThat(joinRec.getTotalEarnings()).isEqualByComparingTo("30000.00");

        // Exits on April 10 in 30-day month -> 10 payable days -> 1/3 of earnings
        Employee leaver = makeEmployee("EMP-EXIT", LocalDate.of(2024, 1, 1), LocalDate.of(2026, 4, 10));
        PayrollRecord exitRec = new PayrollRecord();
        engine.computeAndPopulateRecord(
            exitRec,
            leaver,
            YearMonth.of(2026, 4),
            policy,
            attPolicy,
            List.of(makeSalary(leaver, structure, "60000.00", LocalDate.of(2025, 1, 1), LocalDate.of(2026, 4, 10))),
            List.of(),
            List.of()
        );
        assertThat(exitRec.getPayableDays()).isEqualByComparingTo("10.00");
        assertThat(exitRec.getTotalEarnings()).isEqualByComparingTo("20000.00");
    }

    @Test
    void calculatesMidMonthSalaryRevisionSplitAccurately() {
        Employee emp = makeEmployee("EMP-REV", LocalDate.of(2025, 1, 1), null);
        SalaryStructure structure = makeStandardStructure();
        EmployeeSalary seg1 = makeSalary(emp, structure, "40000.00", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 4, 15));
        EmployeeSalary seg2 = makeSalary(emp, structure, "80000.00", LocalDate.of(2026, 4, 16), null);

        PayrollRecord rec = new PayrollRecord();
        engine.computeAndPopulateRecord(
            rec,
            emp,
            YearMonth.of(2026, 4), // 15 days at 40k + 15 days at 80k = 20k + 40k = 60k
            makePolicy(ProrationBasis.CALENDAR_DAYS, false),
            makeAttendancePolicy(),
            List.of(seg1, seg2),
            List.of(),
            List.of()
        );

        assertThat(rec.getPayableDays()).isEqualByComparingTo("30.00");
        assertThat(rec.getTotalEarnings()).isEqualByComparingTo("60000.00");
    }

    @Test
    void integratesPaidUnpaidHalfDayLeaveWithoutDoubleCountingLop() {
        Employee emp = makeEmployee("EMP-LOP", LocalDate.of(2025, 1, 1), null);
        SalaryStructure structure = makeStandardStructure();
        EmployeeSalary salary = makeSalary(emp, structure, "30000.00", LocalDate.of(2026, 1, 1), null);

        LeaveType paidLeave = makeLeaveType("EARNED", true, true);
        LeaveType unpaidLeave = makeLeaveType("UNPAID", false, true);

        LeaveRequest paid = makeApprovedLeave(emp, paidLeave, LocalDate.of(2026, 4, 2), LocalDate.of(2026, 4, 3), "2.0", false);
        LeaveRequest unpaidFull = makeApprovedLeave(emp, unpaidLeave, LocalDate.of(2026, 4, 6), LocalDate.of(2026, 4, 6), "1.0", false);
        LeaveRequest unpaidHalf = makeApprovedLeave(emp, unpaidLeave, LocalDate.of(2026, 4, 8), LocalDate.of(2026, 4, 8), "0.5", true);

        // Mark ABSENT on Apr 6 too -> must NOT double-count Apr 6 (1 day total, not 2!)
        AttendanceRecord absentOverlap = makeAttendance(emp, LocalDate.of(2026, 4, 6), AttendanceStatus.ABSENT);
        // Mark HALF_DAY on Apr 8 matching half-day unpaid leave -> 0.5 attended + 0.5 unpaid = 0.5 LOP total!
        AttendanceRecord halfDayAtt = makeAttendance(emp, LocalDate.of(2026, 4, 8), AttendanceStatus.HALF_DAY);
        // Standalone unexcused absent on Apr 10 -> +1.0 LOP
        AttendanceRecord plainAbsent = makeAttendance(emp, LocalDate.of(2026, 4, 10), AttendanceStatus.ABSENT);

        PayrollRecord rec = new PayrollRecord();
        engine.computeAndPopulateRecord(
            rec,
            emp,
            YearMonth.of(2026, 4), // Total LOP = 1.0 (Apr 6) + 0.5 (Apr 8) + 1.0 (Apr 10) = 2.5 days
            makePolicy(ProrationBasis.CALENDAR_DAYS, false),
            makeAttendancePolicy(),
            List.of(salary),
            List.of(absentOverlap, halfDayAtt, plainAbsent),
            List.of(paid, unpaidFull, unpaidHalf)
        );

        assertThat(rec.getPaidLeaveDays()).isEqualByComparingTo("2.00");
        assertThat(rec.getUnpaidLeaveDays()).isEqualByComparingTo("1.50");
        assertThat(rec.getAbsentDays()).isEqualByComparingTo("1.00");
        assertThat(rec.getLopDays()).isEqualByComparingTo("2.50");
        assertThat(rec.getPayableDays()).isEqualByComparingTo("27.50");
        assertThat(rec.getLopDeductionAmount()).isEqualByComparingTo("0.00");
        assertThat(rec.getTotalEarnings()).isEqualByComparingTo("27500.00");
    }

    @Test
    void flagsMissingSalaryAndNegativeNetPay() {
        Employee emp = makeEmployee("EMP-MISS", LocalDate.of(2025, 1, 1), null);
        PayrollPolicy policy = makePolicy(ProrationBasis.CALENDAR_DAYS, false);
        AttendancePolicy attPolicy = makeAttendancePolicy();

        PayrollRecord missingRec = new PayrollRecord();
        engine.computeAndPopulateRecord(missingRec, emp, YearMonth.of(2026, 4), policy, attPolicy, List.of(), List.of(), List.of());
        assertThat(missingRec.getStatus()).isEqualTo(PayrollRecordStatus.FLAGGED);
        assertThat(missingRec.getWarningMessage()).contains("No active salary");

        // Negative net pay via manual deduction adjustment
        SalaryStructure structure = makeStandardStructure();
        EmployeeSalary sal = makeSalary(emp, structure, "10000.00", LocalDate.of(2026, 1, 1), null);
        PayrollRecord negRec = new PayrollRecord();
        PayrollAdjustment largeDeduction = new PayrollAdjustment();
        largeDeduction.setAdjustmentType(ComponentType.DEDUCTION);
        largeDeduction.setLabel("Advance Recovery");
        largeDeduction.setAmount(new BigDecimal("15000.00"));
        largeDeduction.setReason("Salary advance full recovery");
        negRec.getAdjustments().add(largeDeduction);

        engine.computeAndPopulateRecord(negRec, emp, YearMonth.of(2026, 4), policy, attPolicy, List.of(sal), List.of(), List.of());
        assertThat(negRec.getStatus()).isEqualTo(PayrollRecordStatus.FLAGGED);
        assertThat(negRec.getNetPay()).isLessThan(BigDecimal.ZERO);
        assertThat(negRec.getWarningMessage()).contains("Negative net pay");
    }

    @Test
    void rejectsCyclicBasicDependency() {
        SalaryComponent badBasic = new SalaryComponent();
        badBasic.setId(UUID.randomUUID());
        badBasic.setCode("BASIC");
        badBasic.setName("Basic");
        badBasic.setComponentType(ComponentType.EARNING);
        badBasic.setCalculationType(CalculationType.PERCENTAGE);
        badBasic.setCalculationBase(CalculationBase.BASIC);
        badBasic.setDefaultValue(new BigDecimal("50.00"));

        SalaryStructure bad = new SalaryStructure();
        SalaryStructureComponent sc = new SalaryStructureComponent();
        sc.setSalaryComponent(badBasic);
        sc.setAmountOrPercentage(new BigDecimal("50.00"));
        bad.getComponents().add(sc);

        assertThatThrownBy(() -> engine.previewStructure(bad, new BigDecimal("50000.00")))
            .isInstanceOf(ApiException.class)
            .hasMessageContaining("Cyclic");
    }

    @Test
    void deduplicatesBagElementsSoSharedStructuresNeverMultiplyComponents() {
        Employee emp = makeEmployee("EMP-BAG", LocalDate.of(2025, 1, 1), null);
        SalaryStructure s = makeStandardStructure();
        // Simulate Hibernate PersistentBag Cartesian duplication by duplicating list entries.
        s.getComponents().addAll(List.copyOf(s.getComponents()));
        s.getComponents().addAll(List.copyOf(s.getComponents()));
        EmployeeSalary sal = makeSalary(emp, s, "65000.00", LocalDate.of(2026, 1, 1), null);

        PayrollRecord rec = new PayrollRecord();
        engine.computeAndPopulateRecord(
            rec,
            emp,
            YearMonth.of(2026, 12),
            makePolicy(ProrationBasis.CALENDAR_DAYS, false),
            makeAttendancePolicy(),
            List.of(sal),
            List.of(),
            List.of()
        );

        assertThat(rec.getTotalEarnings()).isEqualByComparingTo("65000.00");
        assertThat(rec.getTotalDeductions()).isEqualByComparingTo("4100.00");
        assertThat(rec.getNetPay()).isEqualByComparingTo("60900.00");
    }

    private Employee makeEmployee(String code, LocalDate doj, LocalDate doe) {
        Department dept = new Department();
        dept.setId(UUID.randomUUID());
        dept.setDepartmentName("Engineering");
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setEmployeeCode(code);
        e.setFirstName("Test");
        e.setLastName("User");
        e.setDepartment(dept);
        e.setDesignation("Engineer");
        e.setEmploymentStatus(EmploymentStatus.ACTIVE);
        e.setDateOfJoining(doj);
        e.setDateOfExit(doe);
        return e;
    }

    private SalaryStructure makeStandardStructure() {
        SalaryStructure s = new SalaryStructure();
        s.setId(UUID.randomUUID());
        s.setCode("STD");
        s.setName("Standard Structure");
        s.setActive(true);
        s.getComponents().add(line(s, comp("BASIC", "Basic Salary", ComponentType.EARNING, CalculationType.PERCENTAGE, CalculationBase.MONTHLY_GROSS, "50.00", true, 1)));
        s.getComponents().add(line(s, comp("HRA", "HRA", ComponentType.EARNING, CalculationType.PERCENTAGE, CalculationBase.BASIC, "40.00", true, 2)));
        s.getComponents().add(line(s, comp("SPECIAL", "Special Allowance", ComponentType.EARNING, CalculationType.PERCENTAGE, CalculationBase.MONTHLY_GROSS, "30.00", true, 3)));
        s.getComponents().add(line(s, comp("PF_EMP", "PF Employee", ComponentType.DEDUCTION, CalculationType.PERCENTAGE, CalculationBase.BASIC, "12.00", true, 4)));
        s.getComponents().add(line(s, comp("PT", "Professional Tax", ComponentType.DEDUCTION, CalculationType.FIXED, CalculationBase.NONE, "200.00", false, 5)));
        s.getComponents().add(line(s, comp("PF_EMPR", "PF Employer", ComponentType.EMPLOYER_CONTRIBUTION, CalculationType.PERCENTAGE, CalculationBase.BASIC, "12.00", true, 6)));
        return s;
    }

    private SalaryComponent comp(String code, String name, ComponentType type, CalculationType ct, CalculationBase cb, String val, boolean proratable, int order) {
        SalaryComponent c = new SalaryComponent();
        c.setId(UUID.randomUUID());
        c.setCode(code);
        c.setName(name);
        c.setComponentType(type);
        c.setCalculationType(ct);
        c.setCalculationBase(cb);
        c.setDefaultValue(new BigDecimal(val));
        c.setProratable(proratable);
        c.setDisplayOrder(order);
        c.setActive(true);
        return c;
    }

    private SalaryStructureComponent line(SalaryStructure s, SalaryComponent c) {
        SalaryStructureComponent sc = new SalaryStructureComponent();
        sc.setId(UUID.randomUUID());
        sc.setSalaryStructure(s);
        sc.setSalaryComponent(c);
        sc.setAmountOrPercentage(c.getDefaultValue());
        sc.setProratable(c.isProratable());
        sc.setDisplayOrder(c.getDisplayOrder());
        return sc;
    }

    private EmployeeSalary makeSalary(Employee emp, SalaryStructure s, String gross, LocalDate from, LocalDate to) {
        EmployeeSalary es = new EmployeeSalary();
        es.setId(UUID.randomUUID());
        es.setEmployee(emp);
        es.setSalaryStructure(s);
        es.setMonthlyGross(new BigDecimal(gross));
        es.setEffectiveFrom(from);
        es.setEffectiveTo(to);
        es.setCurrencyCode("INR");
        return es;
    }

    private PayrollPolicy makePolicy(ProrationBasis basis, boolean missingAbsent) {
        PayrollPolicy p = new PayrollPolicy();
        p.setCode("DEFAULT");
        p.setCurrencyCode("INR");
        p.setProrationBasis(basis);
        p.setTreatMissingAttendanceAsAbsent(missingAbsent);
        p.setAutoPublishPayslipsOnFinalize(true);
        p.setEnableLateDeduction(false);
        p.setLateThresholdDays(3);
        p.setLatePenaltyFractionPerUnit(new BigDecimal("0.50"));
        p.setEnableOvertimePay(false);
        p.setOvertimeMultiplier(new BigDecimal("1.50"));
        p.setCompanyDisplayName("HRMS Pro");
        return p;
    }

    private AttendancePolicy makeAttendancePolicy() {
        AttendancePolicy ap = new AttendancePolicy();
        ap.setMinFullDayMinutes(480);
        ap.setWeeklyOffDays(Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY));
        return ap;
    }

    private LeaveType makeLeaveType(String code, boolean paid, boolean halfDayAllowed) {
        LeaveType lt = new LeaveType();
        lt.setId(UUID.randomUUID());
        lt.setCode(code);
        lt.setName(code);
        lt.setPaid(paid);
        lt.setHalfDayAllowed(halfDayAllowed);
        lt.setActive(true);
        return lt;
    }

    private LeaveRequest makeApprovedLeave(Employee e, LeaveType lt, LocalDate start, LocalDate end, String days, boolean halfDay) {
        LeaveRequest lr = new LeaveRequest();
        lr.setId(UUID.randomUUID());
        lr.setEmployee(e);
        lr.setLeaveType(lt);
        lr.setStartDate(start);
        lr.setEndDate(end);
        lr.setTotalDays(new BigDecimal(days));
        lr.setHalfDay(halfDay);
        lr.setStatus(LeaveStatus.APPROVED);
        return lr;
    }

    private AttendanceRecord makeAttendance(Employee e, LocalDate date, AttendanceStatus status) {
        AttendanceRecord ar = new AttendanceRecord();
        ar.setId(UUID.randomUUID());
        ar.setEmployee(e);
        ar.setAttendanceDate(date);
        ar.setStatus(status);
        return ar;
    }
}
