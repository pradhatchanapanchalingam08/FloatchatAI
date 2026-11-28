package com.floatchat.backend.repository;

import com.floatchat.backend.model.ArgoFloat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface ArgoFloatRepository extends JpaRepository<ArgoFloat, Long>, JpaSpecificationExecutor<ArgoFloat> {

    Optional<ArgoFloat> findByWmoId(String wmoId);

    long countByStatus(ArgoFloat.FloatStatus status);

    @Query("SELECT COUNT(DISTINCT f.region.id) FROM ArgoFloat f WHERE f.region IS NOT NULL")
    long countDistinctRegions();

    /** Floats left without any profile after a dataset is deleted. */
    @Modifying
    @Query("DELETE FROM ArgoFloat f WHERE NOT EXISTS (SELECT p.id FROM ArgoProfile p WHERE p.argoFloat = f)")
    int deleteOrphans();
}
