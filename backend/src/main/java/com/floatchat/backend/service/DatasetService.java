package com.floatchat.backend.service;

import com.floatchat.backend.dto.DatasetDto;
import com.floatchat.backend.exception.ResourceNotFoundException;
import com.floatchat.backend.model.*;
import com.floatchat.backend.repository.*;
import com.floatchat.backend.util.CsvRowParser;
import com.floatchat.backend.util.CsvRowParser.Row;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

/**
 * Admin dataset manager. Imports ARGO levels from CSV, validates every row, groups rows into
 * float -> profile -> measurements, auto-assigns the ocean region from the profile position, and
 * records the batch so it can be reviewed or removed later. This is the single write path for new
 * data: the Argovis connector script simply produces this CSV format.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DatasetService {

    private static final int MAX_ERRORS_KEPT = 10;

    private final DatasetRepository datasetRepository;
    private final ArgoFloatRepository floatRepository;
    private final ArgoProfileRepository profileRepository;
    private final MeasurementRepository measurementRepository;
    private final OceanRegionRepository regionRepository;
    private final AuditService audit;

    @PersistenceContext
    private EntityManager em;

    @Transactional(readOnly = true)
    public List<DatasetDto> list() {
        return datasetRepository.findAllByOrderByCreatedAtDesc().stream().map(d -> toDto(d, List.of())).toList();
    }

    @Transactional
    public DatasetDto importCsv(MultipartFile file, String name, String actor) throws IOException {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Please choose a CSV file to upload.");
        String datasetName = (name == null || name.isBlank()) ? file.getOriginalFilename() : name.trim();

        Map<String, List<Row>> groups = new LinkedHashMap<>();
        List<String> errors = new ArrayList<>();
        int total = 0, rejected = 0;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            CsvRowParser.Header header = CsvRowParser.parseHeader(reader.readLine());
            String line;
            int lineNo = 1;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) continue;
                total++;
                try {
                    Row row = CsvRowParser.parseRow(header, line);
                    groups.computeIfAbsent(row.wmoId() + "|" + row.cycle(), k -> new ArrayList<>()).add(row);
                } catch (IllegalArgumentException e) {
                    rejected++;
                    if (errors.size() < MAX_ERRORS_KEPT) errors.add("Line " + lineNo + ": " + e.getMessage());
                }
            }
        }
        if (groups.isEmpty()) {
            throw new IllegalArgumentException("No valid rows were found (" + rejected + " rejected). First problem: "
                    + (errors.isEmpty() ? "file has no data rows" : errors.get(0)));
        }

        Dataset dataset = datasetRepository.save(Dataset.builder().name(datasetName).source("CSV_UPLOAD")
                .status("COMPLETED").uploadedBy(actor).build());
        List<OceanRegion> regions = regionRepository.findAll();

        int imported = 0, skippedDuplicates = 0, processed = 0;
        for (List<Row> rows : groups.values()) {
            Row first = rows.get(0);
            ArgoFloat f = floatRepository.findByWmoId(first.wmoId()).orElse(null);
            if (f == null) {
                f = floatRepository.save(ArgoFloat.builder().wmoId(first.wmoId()).region(locate(regions, first.lat(), first.lon()))
                        .status(ArgoFloat.FloatStatus.ACTIVE).deployDate(first.date()).lastLat(first.lat()).lastLon(first.lon())
                        .lastReportAt(first.date().atStartOfDay()).projectName("Imported: " + datasetName).build());
            }
            if (profileRepository.findByArgoFloatIdAndCycleNumber(f.getId(), first.cycle()).isPresent()) {
                skippedDuplicates += rows.size();   // idempotent re-imports: never duplicate a profile
                continue;
            }
            ArgoProfile profile = profileRepository.save(ArgoProfile.builder().argoFloat(f)
                    .dataset(em.getReference(Dataset.class, dataset.getId()))
                    .cycleNumber(first.cycle()).profileDate(first.date()).latitude(first.lat()).longitude(first.lon()).build());
            List<Measurement> batch = new ArrayList<>(rows.size());
            for (Row r : rows) {
                batch.add(Measurement.builder().profile(profile).depthM(r.depth()).pressureDbar(r.pressure())
                        .temperatureC(r.temperature()).salinityPsu(r.salinity()).build());
            }
            measurementRepository.saveAll(batch);
            imported += batch.size();

            if (!first.date().atStartOfDay().isBefore(f.getLastReportAt())) {
                f.setLastReportAt(first.date().atStartOfDay());
                f.setLastLat(first.lat());
                f.setLastLon(first.lon());
                floatRepository.save(f);
            }
            if (++processed % 200 == 0) { em.flush(); em.clear(); }
        }

        dataset = datasetRepository.findById(dataset.getId()).orElseThrow();
        dataset.setRowsImported(imported);
        dataset.setRowsRejected(rejected + skippedDuplicates);
        dataset.setMessage(String.format("%d of %d rows imported; %d invalid; %d skipped as duplicates of existing profiles.",
                imported, total, rejected, skippedDuplicates));
        datasetRepository.save(dataset);
        audit.record(actor, "DATASET_IMPORTED", "\"" + datasetName + "\": " + dataset.getMessage());
        return toDto(dataset, errors);
    }

    @Transactional
    public void delete(Long id, String actor) {
        Dataset d = datasetRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Dataset not found: " + id));
        measurementRepository.deleteByDatasetId(id);
        int profiles = profileRepository.deleteByDatasetId(id);
        em.flush();
        int floats = floatRepository.deleteOrphans();
        datasetRepository.delete(d);
        audit.record(actor, "DATASET_DELETED", "\"" + d.getName() + "\" (" + profiles + " profiles, " + floats + " orphan floats removed)");
    }

    /** Smallest bounding box containing the point wins (so "Near Chennai Coast" beats "Bay of Bengal"). */
    static OceanRegion locate(List<OceanRegion> regions, double lat, double lon) {
        return regions.stream()
                .filter(r -> lat >= r.getMinLat() && lat <= r.getMaxLat() && lon >= r.getMinLon() && lon <= r.getMaxLon())
                .min(Comparator.comparingDouble(r -> (r.getMaxLat() - r.getMinLat()) * (r.getMaxLon() - r.getMinLon())))
                .orElse(null);
    }

    private static DatasetDto toDto(Dataset d, List<String> errors) {
        return new DatasetDto(d.getId(), d.getName(), d.getSource(), d.getStatus(), d.getRowsImported(), d.getRowsRejected(),
                d.getMessage(), d.getUploadedBy(), d.getCreatedAt(), errors);
    }
}
