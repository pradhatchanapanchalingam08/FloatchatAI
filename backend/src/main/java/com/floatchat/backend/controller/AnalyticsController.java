package com.floatchat.backend.controller;

import com.floatchat.backend.dto.AnalyticsDto.Explore;
import com.floatchat.backend.dto.AnalyticsDto.Filter;
import com.floatchat.backend.dto.AnalyticsDto.FilterOptions;
import com.floatchat.backend.service.ExplorerService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** Filters (region, ocean, float ID, date, depth) and every visualization dataset in one call. */
@RestController
@RequestMapping("/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final ExplorerService explorer;

    @GetMapping("/options")
    public ResponseEntity<FilterOptions> options() {
        return ResponseEntity.ok(explorer.options());
    }

    @GetMapping("/explore")
    public ResponseEntity<Explore> explore(
            @RequestParam(required = false) String region,
            @RequestParam(required = false) String ocean,
            @RequestParam(required = false) String floatId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Double minDepth,
            @RequestParam(required = false) Double maxDepth) {
        return ResponseEntity.ok(explorer.explore(new Filter(region, ocean, floatId, from, to, minDepth, maxDepth)));
    }
}
