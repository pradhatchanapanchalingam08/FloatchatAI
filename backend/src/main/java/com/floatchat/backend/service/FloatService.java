package com.floatchat.backend.service;

import com.floatchat.backend.dto.AnalyticsDto;
import com.floatchat.backend.dto.FloatDTO;
import com.floatchat.backend.dto.FloatDetailDTO;
import com.floatchat.backend.dto.MeasurementDTO;
import com.floatchat.backend.exception.ResourceNotFoundException;
import com.floatchat.backend.model.ArgoFloat;
import com.floatchat.backend.model.ArgoProfile;
import com.floatchat.backend.repository.AnalyticsRepository;
import com.floatchat.backend.repository.ArgoFloatRepository;
import com.floatchat.backend.repository.ArgoProfileRepository;
import com.floatchat.backend.repository.MeasurementRepository;
import jakarta.persistence.criteria.JoinType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Float discovery for the map and filter panel. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FloatService {

    private final ArgoFloatRepository floatRepository;
    private final ArgoProfileRepository profileRepository;
    private final MeasurementRepository measurementRepository;
    private final AnalyticsRepository analytics;

    public List<FloatDTO> search(String region, String ocean, String status, String query) {
        Specification<ArgoFloat> spec = (root, q, cb) -> cb.conjunction();
        if (has(region)) spec = spec.and((r, q, cb) -> cb.equal(r.join("region", JoinType.LEFT).get("name"), region));
        if (has(ocean)) spec = spec.and((r, q, cb) -> cb.equal(r.join("region", JoinType.LEFT).get("oceanBasin"), ocean));
        if (has(status)) {
            ArgoFloat.FloatStatus st = ArgoFloat.FloatStatus.valueOf(status.trim().toUpperCase());
            spec = spec.and((r, q, cb) -> cb.equal(r.get("status"), st));
        }
        if (has(query)) spec = spec.and((r, q, cb) -> cb.like(r.get("wmoId"), "%" + query.trim() + "%"));
        return floatRepository.findAll(spec).stream().map(this::toDto).toList();
    }

    public FloatDetailDTO detail(String wmoId) {
        ArgoFloat f = floatRepository.findByWmoId(wmoId)
                .orElseThrow(() -> new ResourceNotFoundException("Float not found: " + wmoId));
        List<ArgoProfile> profiles = profileRepository.findByArgoFloatIdOrderByProfileDateDesc(f.getId());

        List<MeasurementDTO> latest = profiles.isEmpty() ? List.of()
                : measurementRepository.findByProfileIdOrderByDepthM(profiles.get(0).getId()).stream()
                .map(m -> MeasurementDTO.builder()
                        .wmoId(f.getWmoId())
                        .profileDate(profiles.get(0).getProfileDate())
                        .latitude(profiles.get(0).getLatitude())
                        .longitude(profiles.get(0).getLongitude())
                        .depthM(m.getDepthM()).pressureDbar(m.getPressureDbar())
                        .temperatureC(m.getTemperatureC()).salinityPsu(m.getSalinityPsu()).build())
                .toList();

        var history = analytics.monthly(new AnalyticsDto.Filter(null, null, wmoId, null, null, null, null));
        return FloatDetailDTO.builder().floatInfo(toDto(f)).recentMeasurements(latest).history(history).build();
    }

    private static boolean has(String s) { return s != null && !s.isBlank(); }

    private FloatDTO toDto(ArgoFloat f) {
        return FloatDTO.builder()
                .id(f.getId()).wmoId(f.getWmoId())
                .regionName(Optional.ofNullable(f.getRegion()).map(r -> r.getName()).orElse("Unassigned"))
                .status(f.getStatus().name()).deployDate(f.getDeployDate())
                .lastLat(f.getLastLat()).lastLon(f.getLastLon())
                .lastReportAt(f.getLastReportAt()).projectName(f.getProjectName()).build();
    }
}
