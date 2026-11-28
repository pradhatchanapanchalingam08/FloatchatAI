package com.floatchat.backend.repository;

import com.floatchat.backend.model.OceanRegion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OceanRegionRepository extends JpaRepository<OceanRegion, Long> {
    Optional<OceanRegion> findByNameIgnoreCase(String name);
    List<OceanRegion> findByOceanBasinIgnoreCase(String basin);
}
