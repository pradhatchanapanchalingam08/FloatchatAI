package com.floatchat.backend.integration;

import com.floatchat.backend.dto.AnalyticsDto.Filter;
import com.floatchat.backend.dto.DatasetDto;
import com.floatchat.backend.dto.ReportDto;
import com.floatchat.backend.dto.ReportRequestDTO;
import com.floatchat.backend.exception.ResourceNotFoundException;
import com.floatchat.backend.model.*;
import com.floatchat.backend.repository.*;
import com.floatchat.backend.service.DatasetService;
import com.floatchat.backend.service.ExplorerService;
import com.floatchat.backend.service.FloatService;
import com.floatchat.backend.service.ReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.io.FileInputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Executes every dynamic JPQL query, the CSV import/delete cycle and PDF generation against a real
 * (H2) database. These code paths are only validated at run time by Hibernate, so they are tested here.
 * Fixture: 1 float, 2 profiles (Jan/Feb 2025), 2 depth levels each. Surface T = 20 + month, 100 m T = 10 + month.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DataLayerIntegrationTest {

    @Autowired OceanRegionRepository regions;
    @Autowired ArgoFloatRepository floats;
    @Autowired ArgoProfileRepository profiles;
    @Autowired MeasurementRepository measurements;
    @Autowired UserRepository users;
    @Autowired AnalyticsRepository analytics;
    @Autowired ExplorerService explorer;
    @Autowired FloatService floatService;
    @Autowired DatasetService datasetService;
    @Autowired ReportService reportService;

    private static final Filter NONE = new Filter(null, null, null, null, null, null, null);

    @BeforeEach
    void fixture() {
        OceanRegion r = regions.save(OceanRegion.builder().name("Test Sea").oceanBasin("Test Ocean")
                .minLat(0.0).maxLat(10.0).minLon(0.0).maxLon(10.0).centerLat(5.0).centerLon(5.0).build());
        ArgoFloat f = floats.save(ArgoFloat.builder().wmoId("1111111").region(r).status(ArgoFloat.FloatStatus.ACTIVE)
                .deployDate(LocalDate.of(2024, 1, 1)).lastLat(5.0).lastLon(5.0)
                .lastReportAt(LocalDateTime.of(2025, 2, 15, 0, 0)).projectName("test").build());
        for (int month = 1; month <= 2; month++) {
            ArgoProfile p = profiles.save(ArgoProfile.builder().argoFloat(f).cycleNumber(month)
                    .profileDate(LocalDate.of(2025, month, 15)).latitude(5.0).longitude(5.0).build());
            measurements.save(Measurement.builder().profile(p).depthM(0.0).pressureDbar(0.0).temperatureC(20.0 + month).salinityPsu(34.0).build());
            measurements.save(Measurement.builder().profile(p).depthM(100.0).pressureDbar(101.9).temperatureC(10.0 + month).salinityPsu(35.0).build());
        }
    }

    @Test
    void summaryAndFilters() {
        var s = analytics.summary(NONE);
        assertThat(s.measurementCount()).isEqualTo(4);
        assertThat(s.floatCount()).isEqualTo(1);
        assertThat(s.avgTemperature()).isEqualTo(16.5);
        assertThat(s.minTemperature()).isEqualTo(11.0);
        assertThat(s.lastDate()).isEqualTo(LocalDate.of(2025, 2, 15));

        assertThat(analytics.summary(new Filter("Test Sea", null, null, null, null, null, null)).measurementCount()).isEqualTo(4);
        assertThat(analytics.summary(new Filter("Nope", null, null, null, null, null, null)).measurementCount()).isZero();
        assertThat(analytics.summary(new Filter(null, "Test Ocean", "1111111", null, null, null, null)).measurementCount()).isEqualTo(4);
        assertThat(analytics.summary(new Filter(null, null, null, LocalDate.of(2025, 2, 1), null, null, null)).measurementCount()).isEqualTo(2);
        assertThat(analytics.summary(new Filter(null, null, null, null, LocalDate.of(2025, 1, 31), null, null)).measurementCount()).isEqualTo(2);
        assertThat(analytics.summary(new Filter(null, null, null, null, null, null, 50.0)).measurementCount()).isEqualTo(2);
        assertThat(analytics.summary(new Filter(null, null, null, null, null, 50.0, null)).measurementCount()).isEqualTo(2);
    }

    @Test
    void groupedQueries() {
        var monthly = analytics.monthly(NONE);
        assertThat(monthly).extracting("label").containsExactly("2025-01", "2025-02");
        assertThat(monthly.get(0).temperature()).isEqualTo(16.0);          // (21 + 11) / 2

        var depth = analytics.depthProfile(NONE);
        assertThat(depth).hasSize(2);
        assertThat(depth.get(0).temperature()).isEqualTo(21.5);
        assertThat(depth.get(1).temperature()).isEqualTo(11.5);

        assertThat(analytics.heatmap(NONE)).hasSize(4);
        assertThat(analytics.tsScatter(NONE, 100)).hasSize(4);

        var pts = analytics.latestFloatPoints(NONE);
        assertThat(pts).hasSize(1);
        assertThat(pts.get(0).date()).isEqualTo(LocalDate.of(2025, 2, 15));
        assertThat(pts.get(0).status()).isEqualTo("ACTIVE");
        assertThat(pts.get(0).temperature()).isEqualTo(17.0);                  // Feb mean: (22 + 12) / 2
    }

    @Test
    void referenceQueries() {
        assertThat(analytics.latestProfileDate()).isEqualTo(LocalDate.of(2025, 2, 15));
        var opts = analytics.filterOptions();
        assertThat(opts.regions()).contains("Test Sea");
        assertThat(opts.oceans()).contains("Test Ocean");
        assertThat(opts.floatIds()).contains("1111111");
        assertThat(opts.maxDepth()).isEqualTo(100.0);
        assertThat(analytics.floatsByRegion()).containsEntry("Test Sea", 1L);
    }

    @Test
    void explorerAndFloatServices() {
        var res = explorer.explore(new Filter("", "", "", null, null, null, null));   // blank strings are treated as "no filter"
        assertThat(res.summary().measurementCount()).isEqualTo(4);
        assertThat(res.insights()).isNotEmpty();

        assertThat(floatService.search("Test Sea", null, "ACTIVE", "1111")).hasSize(1);
        assertThat(floatService.search(null, null, "RETRIEVED", null)).isEmpty();
        var detail = floatService.detail("1111111");
        assertThat(detail.getRecentMeasurements()).hasSize(2);
        assertThat(detail.getRecentMeasurements().get(0).getDepthM()).isEqualTo(0.0);   // ordered by depth
        assertThat(detail.getHistory()).hasSize(2);
        assertThatThrownBy(() -> floatService.detail("0000000")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void csvImportIsValidatedIdempotentAndDeletable() throws Exception {
        String csv = "wmo_id,cycle,date,latitude,longitude,depth_m,temperature_c,salinity_psu\n"
                + "2222222,1,2025-03-01,5.5,5.5,10,25.0,34.1\n"
                + "2222222,1,2025-03-01,5.5,5.5,100,15.0,35.0\n"
                + "2222222,2,2025-03-11,5.6,5.6,10,99.0,34.1\n"          // invalid: temperature out of range
                + "2222222,3,2025-03-21,5.7,5.7,10,25.5,34.2\n";
        var file = new MockMultipartFile("file", "t.csv", "text/csv", csv.getBytes());

        DatasetDto first = datasetService.importCsv(file, "unit-test", "admin@test");
        assertThat(first.rowsImported()).isEqualTo(3);
        assertThat(first.rowsRejected()).isEqualTo(1);
        assertThat(first.sampleErrors()).hasSize(1).first().asString().contains("temperature_c");
        assertThat(floatService.detail("2222222").getFloatInfo().getRegionName()).isEqualTo("Test Sea");   // auto-assigned by bounding box

        DatasetDto again = datasetService.importCsv(file, "unit-test-again", "admin@test");   // re-upload: nothing duplicated
        assertThat(again.rowsImported()).isZero();
        assertThat(measurements.count()).isEqualTo(4 + 3);

        assertThatThrownBy(() -> datasetService.importCsv(new MockMultipartFile("file", "bad.csv", "text/csv", "wmo_id,date\n1,2".getBytes()), "bad", "a"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Missing required");

        datasetService.delete(first.id(), "admin@test");
        assertThatThrownBy(() -> floatService.detail("2222222")).isInstanceOf(ResourceNotFoundException.class);
        assertThat(measurements.count()).isEqualTo(4);                                   // fixture rows untouched
    }

    @Test
    void reportIsGeneratedAsPdfAndOnlyOwnerOrAdminCanOpenIt() throws Exception {
        User owner = users.save(User.builder().fullName("Owner").email("owner@test.in").passwordHash("x").role(Role.RESEARCHER).build());
        User other = users.save(User.builder().fullName("Other").email("other@test.in").passwordHash("x").role(Role.STUDENT).build());
        User admin = users.save(User.builder().fullName("Adm").email("adm@test.in").passwordHash("x").role(Role.ADMIN).build());

        ReportRequestDTO req = new ReportRequestDTO();
        req.setTitle("Unit report");
        req.setRegionName("Test Sea");
        ReportDto dto = reportService.generate(req, owner);

        var file = reportService.open(dto.id(), owner).file();
        byte[] head = new byte[4];
        try (FileInputStream in = new FileInputStream(file)) { assertThat(in.read(head)).isEqualTo(4); }
        assertThat(new String(head)).isEqualTo("%PDF");
        assertThat(file.length()).isGreaterThan(2000);

        assertThat(reportService.open(dto.id(), admin).file()).isEqualTo(file);
        assertThatThrownBy(() -> reportService.open(dto.id(), other)).isInstanceOf(ResourceNotFoundException.class);

        ReportRequestDTO empty = new ReportRequestDTO();
        empty.setTitle("Nothing");
        empty.setRegionName("Nope");
        assertThatThrownBy(() -> reportService.generate(empty, owner)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("No measurements");
    }
}
