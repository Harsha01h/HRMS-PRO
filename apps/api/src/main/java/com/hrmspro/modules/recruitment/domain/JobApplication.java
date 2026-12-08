package com.hrmspro.modules.recruitment.domain;

import com.hrmspro.modules.employee.domain.Employee;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "recruitment_applications",
    indexes = {
        @Index(name = "idx_app_candidate", columnList = "candidate_id"),
        @Index(name = "idx_app_job", columnList = "job_opening_id"),
        @Index(name = "idx_app_stage", columnList = "current_stage")
    }
)
public class JobApplication {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private Candidate candidate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_opening_id", nullable = false)
    private JobOpening jobOpening;

    @Column(nullable = false)
    private LocalDate applicationDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_stage", nullable = false, length = 32)
    private RecruitmentStage currentStage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_recruiter_id")
    private Employee assignedRecruiter;

    @Column(length = 1000)
    private String screeningNotes;

    @Column(length = 500)
    private String rejectionReason;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hired_employee_id", unique = true)
    private Employee hiredEmployee;

    private OffsetDateTime hiredAt;

    @Column(nullable = false)
    private OffsetDateTime createdAt;

    @Column(nullable = false)
    private OffsetDateTime updatedAt;

    @Version
    private long version;

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        if (id == null) {
            id = UUID.randomUUID();
        }
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Candidate getCandidate() {
        return candidate;
    }

    public void setCandidate(Candidate candidate) {
        this.candidate = candidate;
    }

    public JobOpening getJobOpening() {
        return jobOpening;
    }

    public void setJobOpening(JobOpening jobOpening) {
        this.jobOpening = jobOpening;
    }

    public LocalDate getApplicationDate() {
        return applicationDate;
    }

    public void setApplicationDate(LocalDate applicationDate) {
        this.applicationDate = applicationDate;
    }

    public RecruitmentStage getCurrentStage() {
        return currentStage;
    }

    public void setCurrentStage(RecruitmentStage currentStage) {
        this.currentStage = currentStage;
    }

    public Employee getAssignedRecruiter() {
        return assignedRecruiter;
    }

    public void setAssignedRecruiter(Employee assignedRecruiter) {
        this.assignedRecruiter = assignedRecruiter;
    }

    public String getScreeningNotes() {
        return screeningNotes;
    }

    public void setScreeningNotes(String screeningNotes) {
        this.screeningNotes = screeningNotes;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public Employee getHiredEmployee() {
        return hiredEmployee;
    }

    public void setHiredEmployee(Employee hiredEmployee) {
        this.hiredEmployee = hiredEmployee;
    }

    public OffsetDateTime getHiredAt() {
        return hiredAt;
    }

    public void setHiredAt(OffsetDateTime hiredAt) {
        this.hiredAt = hiredAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public long getVersion() {
        return version;
    }
}
