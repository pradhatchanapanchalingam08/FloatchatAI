package com.floatchat.backend.controller;

import com.floatchat.backend.dto.ReportDto;
import com.floatchat.backend.dto.ReportRequestDTO;
import com.floatchat.backend.model.User;
import com.floatchat.backend.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** One-click PDF reports. Download is authenticated and limited to the owner (or an admin). */
@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @PostMapping("/generate")
    public ResponseEntity<ReportDto> generate(@Valid @RequestBody ReportRequestDTO request, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(reportService.generate(request, user));
    }

    @GetMapping
    public ResponseEntity<List<ReportDto>> mine(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(reportService.listFor(user));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<FileSystemResource> download(@PathVariable Long id, @AuthenticationPrincipal User user) {
        var rf = reportService.open(id, user);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + rf.downloadName() + "\"")
                .body(new FileSystemResource(rf.file()));
    }
}
