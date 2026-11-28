package com.floatchat.backend.controller;

import com.floatchat.backend.dto.CreateUserRequest;
import com.floatchat.backend.dto.DatasetDto;
import com.floatchat.backend.dto.UserSummaryDTO;
import com.floatchat.backend.model.AuditLog;
import com.floatchat.backend.model.Role;
import com.floatchat.backend.model.User;
import com.floatchat.backend.service.AdminService;
import com.floatchat.backend.service.DatasetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/** Admin console API: users, datasets, analytics, audit logs. Requires ROLE_ADMIN. */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final DatasetService datasetService;

    @GetMapping("/users")
    public ResponseEntity<List<UserSummaryDTO>> users() {
        return ResponseEntity.ok(adminService.listUsers());
    }

    @PostMapping("/users")
    public ResponseEntity<UserSummaryDTO> createUser(@Valid @RequestBody CreateUserRequest req, @AuthenticationPrincipal User actor) {
        return ResponseEntity.ok(adminService.createUser(req, actor.getEmail()));
    }

    @PatchMapping("/users/{id}/role")
    public ResponseEntity<UserSummaryDTO> role(@PathVariable Long id, @RequestParam Role role, @AuthenticationPrincipal User actor) {
        return ResponseEntity.ok(adminService.updateUserRole(id, role, actor));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<UserSummaryDTO> status(@PathVariable Long id, @RequestParam boolean active, @AuthenticationPrincipal User actor) {
        return ResponseEntity.ok(adminService.setUserActive(id, active, actor));
    }

    @GetMapping("/datasets")
    public ResponseEntity<List<DatasetDto>> datasets() {
        return ResponseEntity.ok(datasetService.list());
    }

    @PostMapping(value = "/datasets/upload", consumes = "multipart/form-data")
    public ResponseEntity<DatasetDto> upload(@RequestParam("file") MultipartFile file,
                                             @RequestParam(value = "name", required = false) String name,
                                             @AuthenticationPrincipal User actor) throws IOException {
        return ResponseEntity.ok(datasetService.importCsv(file, name, actor.getEmail()));
    }

    @DeleteMapping("/datasets/{id}")
    public ResponseEntity<Void> deleteDataset(@PathVariable Long id, @AuthenticationPrincipal User actor) {
        datasetService.delete(id, actor.getEmail());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/analytics")
    public ResponseEntity<Map<String, Object>> analytics() {
        return ResponseEntity.ok(adminService.analytics());
    }

    @GetMapping("/logs")
    public ResponseEntity<List<AuditLog>> logs(@RequestParam(defaultValue = "100") int limit) {
        return ResponseEntity.ok(adminService.recentLogs(limit));
    }
}
