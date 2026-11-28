package com.floatchat.backend.repository;

import com.floatchat.backend.model.ArgoProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ArgoProfileRepository extends JpaRepository<ArgoProfile, Long> {

    List<ArgoProfile> findByArgoFloatIdOrderByProfileDateDesc(Long floatId);

    Optional<ArgoProfile> findByArgoFloatIdAndCycleNumber(Long floatId, Integer cycleNumber);

    /** Measurements are removed by the FK's ON DELETE CASCADE. */
    @Modifying
    @Query("DELETE FROM ArgoProfile p WHERE p.dataset.id = :datasetId")
    int deleteByDatasetId(@Param("datasetId") Long datasetId);
}
