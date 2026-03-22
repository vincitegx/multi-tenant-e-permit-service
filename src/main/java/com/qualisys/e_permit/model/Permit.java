package com.qualisys.e_permit.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "permits")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Permit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, name = "applicant_name")
    private String applicantName;

    @Column(name = "description")
    private String description;

    @Builder.Default
    @Column(nullable = false, name = "status")
    @Enumerated(EnumType.STRING)
    private PermitStatus status = PermitStatus.SUCCESS;

    @CreationTimestamp
    @Column(updatable = false, name = "created_at")
    private Instant createdAt;

    @BatchSize(size = 100)
    @OneToMany(mappedBy = "permit", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Payment> payments = new ArrayList<>();
}
