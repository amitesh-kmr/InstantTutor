package com.instanttutor.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.UUID;

@Getter @Setter
@Entity @Table(name="tutors")
public class Tutor {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @OneToOne(optional=false) @JoinColumn(name="user_id")
    private User user;
    @Column(nullable=false) private String subject;
    @Column(nullable=false) private BigDecimal hourlyRate;
    private double latitude;
    private double longitude;
    private int radiusKm = 10;
    private boolean active = true;
    private boolean approved;
    private BigDecimal rating = BigDecimal.ZERO;
}

