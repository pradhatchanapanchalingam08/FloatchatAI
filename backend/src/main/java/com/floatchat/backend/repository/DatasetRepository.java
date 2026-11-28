package com.floatchat.backend.repository;

import com.floatchat.backend.model.Dataset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DatasetRepository extends JpaRepository<Dataset, Long> {
    List<Dataset> findAllByOrderByCreatedAtDesc();
}
