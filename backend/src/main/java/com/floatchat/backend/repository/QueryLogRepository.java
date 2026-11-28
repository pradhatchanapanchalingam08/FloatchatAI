package com.floatchat.backend.repository;

import com.floatchat.backend.model.QueryLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface QueryLogRepository extends JpaRepository<QueryLog, Long> {
    List<QueryLog> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    List<QueryLog> findTop10ByOrderByCreatedAtDesc();

    List<QueryLog> findByCreatedAtAfter(LocalDateTime since);

    @Query("SELECT q.detectedIntent, COUNT(q) FROM QueryLog q GROUP BY q.detectedIntent ORDER BY COUNT(q) DESC")
    List<Object[]> countByIntent();
}
