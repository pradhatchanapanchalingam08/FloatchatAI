package com.floatchat.backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * A physical ARGO float instrument. One float produces many {@link ArgoProfile}s
 * over its lifetime (one profile per dive/surface cycle, typically every ~10 days).
 */
@Entity
@Table(name = "argo_floats")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArgoFloat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wmo_id", nullable = false, unique = true, length = 20)
    private String wmoId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id")
    private OceanRegion region;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FloatStatus status;

    @Column(name = "deploy_date", nullable = false)
    private LocalDate deployDate;

    @Column(name = "last_lat", nullable = false)
    private Double lastLat;

    @Column(name = "last_lon", nullable = false)
    private Double lastLon;

    @Column(name = "last_report_at", nullable = false)
    private LocalDateTime lastReportAt;

    @Column(name = "project_name", length = 120)
    private String projectName;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public enum FloatStatus {
        ACTIVE, INACTIVE, RETRIEVED
    }
}
