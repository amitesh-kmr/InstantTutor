package com.instanttutor.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter @Setter
@Entity @Table(name="bookings")
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(optional=false) @JoinColumn(name="parent_id")
    private User parent;
    @Column(nullable=false) private String childName;
    @Column(nullable=false) private String subject;
    private double latitude;
    private double longitude;
    @Column(nullable=false) private Instant startTime;
    @Column(nullable=false) private Instant endTime;
    @ManyToOne @JoinColumn(name="tutor_id")
    private Tutor tutor;
    @Enumerated(EnumType.STRING) @Column(nullable=false)
    private BookingStatus status = BookingStatus.REQUESTED;
    @Column(unique=true) private String idempotencyKey;
    private String paymentIntentId;
    private BigDecimal amount;
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();
}

