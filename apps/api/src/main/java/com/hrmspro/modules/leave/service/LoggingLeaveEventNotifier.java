package com.hrmspro.modules.leave.service;

import com.hrmspro.modules.leave.domain.LeaveRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingLeaveEventNotifier implements LeaveEventNotifier {

    private static final Logger log = LoggerFactory.getLogger(LoggingLeaveEventNotifier.class);

    @Override
    public void notifySubmitted(LeaveRequest request) {
        log.info(
            "Leave request {} submitted by employee {} ({} to {})",
            request.getId(),
            request.getEmployee().getEmployeeCode(),
            request.getStartDate(),
            request.getEndDate()
        );
    }

    @Override
    public void notifyApproved(LeaveRequest request) {
        log.info(
            "Leave request {} approved for employee {} by {}",
            request.getId(),
            request.getEmployee().getEmployeeCode(),
            request.getReviewedBy() != null ? request.getReviewedBy().getEmail() : "system"
        );
    }

    @Override
    public void notifyRejected(LeaveRequest request) {
        log.info(
            "Leave request {} rejected for employee {} by {}",
            request.getId(),
            request.getEmployee().getEmployeeCode(),
            request.getReviewedBy() != null ? request.getReviewedBy().getEmail() : "system"
        );
    }

    @Override
    public void notifyCancelled(LeaveRequest request) {
        log.info(
            "Leave request {} cancelled for employee {}",
            request.getId(),
            request.getEmployee().getEmployeeCode()
        );
    }
}
