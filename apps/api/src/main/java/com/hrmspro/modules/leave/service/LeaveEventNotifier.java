package com.hrmspro.modules.leave.service;

import com.hrmspro.modules.leave.domain.LeaveRequest;

public interface LeaveEventNotifier {

    void notifySubmitted(LeaveRequest request);

    void notifyApproved(LeaveRequest request);

    void notifyRejected(LeaveRequest request);

    void notifyCancelled(LeaveRequest request);
}
