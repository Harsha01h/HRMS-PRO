package com.hrmspro.modules.recruitment.domain;

import com.hrmspro.modules.employee.domain.Employee;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "recruitment_interview_feedback",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_feedback_interview_interviewer", columnNames = {"interview_id", "interviewer_id"})
    }
)
public class InterviewFeedback {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "interview_id", nullable = false)
    private Interview interview;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "interviewer_id", nullable = false)
    private Employee interviewer;

    @Column(nullable = false)
    private int technicalRating;

    @Column(nullable = false)
    private int communicationRating;

    @Column(nullable = false)
    private int relevantExperienceRating;

    @Column(nullable = false)
    private int roleSuitabilityRating;

    @Column(nullable = false)
    private int overallRating;

    @Column(length = 1000)
    private String strengths;

    @Column(length = 1000)
    private String improvementAreas;

    @Column(length = 2000)
    private String comments;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private HiringRecommendation recommendation;

    @Column(nullable = false)
    private OffsetDateTime submittedAt;

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (submittedAt == null) {
            submittedAt = OffsetDateTime.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Interview getInterview() {
        return interview;
    }

    public void setInterview(Interview interview) {
        this.interview = interview;
    }

    public Employee getInterviewer() {
        return interviewer;
    }

    public void setInterviewer(Employee interviewer) {
        this.interviewer = interviewer;
    }

    public int getTechnicalRating() {
        return technicalRating;
    }

    public void setTechnicalRating(int technicalRating) {
        this.technicalRating = technicalRating;
    }

    public int getCommunicationRating() {
        return communicationRating;
    }

    public void setCommunicationRating(int communicationRating) {
        this.communicationRating = communicationRating;
    }

    public int getRelevantExperienceRating() {
        return relevantExperienceRating;
    }

    public void setRelevantExperienceRating(int relevantExperienceRating) {
        this.relevantExperienceRating = relevantExperienceRating;
    }

    public int getRoleSuitabilityRating() {
        return roleSuitabilityRating;
    }

    public void setRoleSuitabilityRating(int roleSuitabilityRating) {
        this.roleSuitabilityRating = roleSuitabilityRating;
    }

    public int getOverallRating() {
        return overallRating;
    }

    public void setOverallRating(int overallRating) {
        this.overallRating = overallRating;
    }

    public String getStrengths() {
        return strengths;
    }

    public void setStrengths(String strengths) {
        this.strengths = strengths;
    }

    public String getImprovementAreas() {
        return improvementAreas;
    }

    public void setImprovementAreas(String improvementAreas) {
        this.improvementAreas = improvementAreas;
    }

    public String getComments() {
        return comments;
    }

    public void setComments(String comments) {
        this.comments = comments;
    }

    public HiringRecommendation getRecommendation() {
        return recommendation;
    }

    public void setRecommendation(HiringRecommendation recommendation) {
        this.recommendation = recommendation;
    }

    public OffsetDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(OffsetDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }
}
