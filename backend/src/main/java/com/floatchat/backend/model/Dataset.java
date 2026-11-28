package com.floatchat.backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** A batch of ARGO data imported through the admin dataset manager (CSV upload or a connector). */
@Entity
@Table(name = "datasets")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Dataset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, length = 40)
    private String source;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "rows_imported", nullable = false)
    private int rowsImported;

    @Column(name = "rows_rejected", nullable = false)
    private int rowsRejected;

    @Column(columnDefinition = "TEXT")
    private String message;

    @Column(name = "uploaded_by", length = 160)
    private String uploadedBy;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
