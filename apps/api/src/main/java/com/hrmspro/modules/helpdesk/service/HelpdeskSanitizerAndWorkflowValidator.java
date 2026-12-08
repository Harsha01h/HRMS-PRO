package com.hrmspro.modules.helpdesk.service;

import com.hrmspro.modules.helpdesk.domain.TicketStatus;
import com.hrmspro.shared.exception.ApiException;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class HelpdeskSanitizerAndWorkflowValidator {

    private static final Pattern SCRIPT_TAG = Pattern.compile("(?is)<\\s*(script|iframe|object|embed|svg)[^>]*>.*?<\\s*/\\s*\\1\\s*>");
    private static final Pattern ANY_TAG = Pattern.compile("<[^>]+>");
    private static final Pattern JS_URI = Pattern.compile("(?i)javascript\\s*:");
    private static final Map<TicketStatus, Set<TicketStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(TicketStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(
            TicketStatus.OPEN,
            EnumSet.of(TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.WAITING_FOR_EMPLOYEE, TicketStatus.RESOLVED, TicketStatus.CANCELLED)
        );
        ALLOWED_TRANSITIONS.put(
            TicketStatus.ASSIGNED,
            EnumSet.of(TicketStatus.IN_PROGRESS, TicketStatus.WAITING_FOR_EMPLOYEE, TicketStatus.RESOLVED, TicketStatus.CANCELLED)
        );
        ALLOWED_TRANSITIONS.put(
            TicketStatus.IN_PROGRESS,
            EnumSet.of(TicketStatus.ASSIGNED, TicketStatus.WAITING_FOR_EMPLOYEE, TicketStatus.RESOLVED)
        );
        ALLOWED_TRANSITIONS.put(
            TicketStatus.WAITING_FOR_EMPLOYEE,
            EnumSet.of(TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED, TicketStatus.CANCELLED)
        );
        ALLOWED_TRANSITIONS.put(
            TicketStatus.RESOLVED,
            EnumSet.of(TicketStatus.CLOSED, TicketStatus.REOPENED)
        );
        ALLOWED_TRANSITIONS.put(
            TicketStatus.REOPENED,
            EnumSet.of(TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.WAITING_FOR_EMPLOYEE, TicketStatus.RESOLVED)
        );
        ALLOWED_TRANSITIONS.put(TicketStatus.CLOSED, EnumSet.noneOf(TicketStatus.class));
        ALLOWED_TRANSITIONS.put(TicketStatus.CANCELLED, EnumSet.noneOf(TicketStatus.class));
    }

    public String sanitizePlainText(String raw) {
        if (raw == null) {
            return "";
        }
        String cleaned = SCRIPT_TAG.matcher(raw).replaceAll("");
        cleaned = ANY_TAG.matcher(cleaned).replaceAll("");
        cleaned = JS_URI.matcher(cleaned).replaceAll("");
        return cleaned.trim();
    }

    public void validateTransition(TicketStatus current, TicketStatus target) {
        if (current == target) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Ticket is already in status " + target + ".");
        }
        Set<TicketStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(current, EnumSet.noneOf(TicketStatus.class));
        if (!allowed.contains(target)) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Invalid ticket status transition from " + current + " to " + target + "."
            );
        }
    }
}
