package com.floatchat.backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

/**
 * Reference table describing a named ocean region (bounding box) used both for
 * map rendering and for resolving natural-language locations mentioned in chat
 * queries (e.g. "near Chennai" -> Near Chennai Coast region).
 */
@Entity
@Table(name = "ocean_regions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OceanRegion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    @Column(name = "ocean_basin", nullable = false, length = 40)
    private String oceanBasin;

    @Column(name = "min_lat", nullable = false)
    private Double minLat;

    @Column(name = "max_lat", nullable = false)
    private Double maxLat;

    @Column(name = "min_lon", nullable = false)
    private Double minLon;

    @Column(name = "max_lon", nullable = false)
    private Double maxLon;

    @Column(name = "center_lat", nullable = false)
    private Double centerLat;

    @Column(name = "center_lon", nullable = false)
    private Double centerLon;
}
