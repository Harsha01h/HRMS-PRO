package com.hrmspro.modules.helpdesk.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "helpdesk_ticket_sequences")
public class TicketSequence {

    @Id
    @Column(name = "seq_year")
    private Integer seqYear;

    @Column(name = "next_seq", nullable = false)
    private long nextSeq = 1L;

    public Integer getSeqYear() {
        return seqYear;
    }

    public void setSeqYear(Integer seqYear) {
        this.seqYear = seqYear;
    }

    public long getNextSeq() {
        return nextSeq;
    }

    public void setNextSeq(long nextSeq) {
        this.nextSeq = nextSeq;
    }
}
