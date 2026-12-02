package com.instanttutor.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
import java.util.UUID;

@Getter @Setter
@Entity @Table(name="tutor_availability")
public class TutorAvailability {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(optional=false) @JoinColumn(name="tutor_id")
    private Tutor tutor;
    @Column(nullable=false) private Instant startTime;
    @Column(nullable=false) private Instant endTime;
    private boolean available = true;
}

