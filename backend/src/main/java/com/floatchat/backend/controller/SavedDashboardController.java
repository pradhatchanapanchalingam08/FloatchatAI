package com.floatchat.backend.controller;

import com.floatchat.backend.dto.SavedDashboardDTO;
import com.floatchat.backend.model.User;
import com.floatchat.backend.service.SavedDashboardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/dashboards/saved")
@RequiredArgsConstructor
public class SavedDashboardController {

    private final SavedDashboardService service;

    @GetMapping
    public ResponseEntity<List<SavedDashboardDTO>> list(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(service.listForUser(user.getId()));
    }

    @PostMapping
    public ResponseEntity<SavedDashboardDTO> save(@Valid @RequestBody SavedDashboardDTO dto,
                                                   @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(service.save(dto, user));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal User user) {
        service.delete(id, user.getId());
        return ResponseEntity.noContent().build();
    }
}
