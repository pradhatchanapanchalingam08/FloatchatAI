package com.floatchat.backend.controller;

import com.floatchat.backend.dto.FloatDTO;
import com.floatchat.backend.dto.FloatDetailDTO;
import com.floatchat.backend.service.FloatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** ARGO float metadata for the Leaflet map and the float search panel. */
@RestController
@RequestMapping("/floats")
@RequiredArgsConstructor
public class FloatController {

    private final FloatService floatService;

    @GetMapping
    public ResponseEntity<List<FloatDTO>> search(@RequestParam(required = false) String region,
                                                 @RequestParam(required = false) String ocean,
                                                 @RequestParam(required = false) String status,
                                                 @RequestParam(required = false, name = "q") String query) {
        return ResponseEntity.ok(floatService.search(region, ocean, status, query));
    }

    @GetMapping("/{wmoId}")
    public ResponseEntity<FloatDetailDTO> detail(@PathVariable String wmoId) {
        return ResponseEntity.ok(floatService.detail(wmoId));
    }
}
