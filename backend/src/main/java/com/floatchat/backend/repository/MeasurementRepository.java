package com.floatchat.backend.repository;

import com.floatchat.backend.model.Measurement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MeasurementRepository extends JpaRepository<Measurement, Long> {
    List<Measurement> findByProfileIdOrderByDepthM(Long profileId);

    /** Explicit delete so behaviour does not depend on the database's ON DELETE CASCADE. */
    @Modifying
    @Query("DELETE FROM Measurement m WHERE m.profile.id IN (SELECT p.id FROM ArgoProfile p WHERE p.dataset.id = :datasetId)")
    int deleteByDatasetId(@Param("datasetId") Long datasetId);
}
