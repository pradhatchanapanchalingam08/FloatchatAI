package com.floatchat.backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * A single depth-level reading within an ARGO profile: temperature, salinity
 * and pressure at a given depth.
 */
@Entity
@Table(name = "measurements")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Measurement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false)
    private ArgoProfile profile;

    @Column(name = "depth_m", nullable = false)
    private Double depthM;

    @Column(name = "pressure_dbar", nullable = false)
    private Double pressureDbar;

    @Column(name = "temperature_c", nullable = false)
    private Double temperatureC;

    @Column(name = "salinity_psu", nullable = false)
    private Double salinityPsu;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
