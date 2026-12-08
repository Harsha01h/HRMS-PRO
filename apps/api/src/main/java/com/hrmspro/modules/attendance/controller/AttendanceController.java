package com.hrmspro.modules.attendance.controller;

import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.attendance.dto.AttendancePolicyRequest;
import com.hrmspro.modules.attendance.dto.AttendancePolicyResponse;
import com.hrmspro.modules.attendance.dto.AttendanceRecordResponse;
import com.hrmspro.modules.attendance.dto.AttendanceReportResponse;
import com.hrmspro.modules.attendance.dto.AttendanceSummaryResponse;
import com.hrmspro.modules.attendance.dto.CheckInRequest;
import com.hrmspro.modules.attendance.dto.CheckOutRequest;
import com.hrmspro.modules.attendance.dto.CorrectAttendanceRequest;
import com.hrmspro.modules.attendance.dto.TodayAttendanceResponse;
import com.hrmspro.modules.attendance.service.AttendanceService;
import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/attendance")
@SecurityRequirement(name = "bearerAuth")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping("/check-in")
    @PreAuthorize("isAuthenticated()")
    public AttendanceRecordResponse checkIn(
        @Valid @RequestBody(required = false) CheckInRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return attendanceService.checkIn(request, principal);
    }

    @PostMapping("/check-out")
    @PreAuthorize("isAuthenticated()")
    public AttendanceRecordResponse checkOut(
        @Valid @RequestBody(required = false) CheckOutRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return attendanceService.checkOut(request, principal);
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public PageResponse<AttendanceRecordResponse> getMyAttendance(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(required = false) Integer year,
        @RequestParam(required = false) Integer month,
        @RequestParam(required = false) AttendanceStatus status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(defaultValue = "attendanceDate") String sortBy,
        @RequestParam(defaultValue = "desc") String sortDir,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return attendanceService.getMyAttendance(
            startDate,
            endDate,
            year,
            month,
            status,
            page,
            size,
            sortBy,
            sortDir,
            principal
        );
    }

    @GetMapping("/my/today")
    @PreAuthorize("isAuthenticated()")
    public TodayAttendanceResponse getMyToday(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return attendanceService.getMyToday(principal);
    }

    @GetMapping("/policy")
    @PreAuthorize("isAuthenticated()")
    public AttendancePolicyResponse getPolicy() {
        return attendanceService.getPolicy();
    }

    @PutMapping("/policy")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public AttendancePolicyResponse updatePolicy(@Valid @RequestBody AttendancePolicyRequest request) {
        return attendanceService.updatePolicy(request);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public PageResponse<AttendanceRecordResponse> listAttendance(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) UUID employeeId,
        @RequestParam(required = false) AttendanceStatus status,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(required = false) Integer year,
        @RequestParam(required = false) Integer month,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(defaultValue = "attendanceDate") String sortBy,
        @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return attendanceService.listAttendance(
            search,
            departmentId,
            employeeId,
            status,
            startDate,
            endDate,
            year,
            month,
            page,
            size,
            sortBy,
            sortDir
        );
    }

    @GetMapping("/summary")
    @PreAuthorize("isAuthenticated()")
    public AttendanceSummaryResponse getSummary(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(required = false) Integer year,
        @RequestParam(required = false) Integer month,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) UUID employeeId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return attendanceService.getSummary(
            startDate,
            endDate,
            year,
            month,
            departmentId,
            employeeId,
            principal
        );
    }

    @GetMapping("/reports")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public AttendanceReportResponse getReports(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(required = false) Integer year,
        @RequestParam(required = false) Integer month,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        return attendanceService.getReports(
            startDate,
            endDate,
            year,
            month,
            departmentId,
            search,
            page,
            size
        );
    }

    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("isAuthenticated()")
    public PageResponse<AttendanceRecordResponse> getEmployeeAttendance(
        @PathVariable UUID employeeId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(required = false) Integer year,
        @RequestParam(required = false) Integer month,
        @RequestParam(required = false) AttendanceStatus status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(defaultValue = "attendanceDate") String sortBy,
        @RequestParam(defaultValue = "desc") String sortDir,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return attendanceService.getEmployeeAttendance(
            employeeId,
            startDate,
            endDate,
            year,
            month,
            status,
            page,
            size,
            sortBy,
            sortDir,
            principal
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public AttendanceRecordResponse getAttendanceById(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return attendanceService.getAttendanceById(id, principal);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public AttendanceRecordResponse correctAttendance(
        @PathVariable UUID id,
        @Valid @RequestBody CorrectAttendanceRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return attendanceService.correctAttendance(id, request, principal);
    }
}
