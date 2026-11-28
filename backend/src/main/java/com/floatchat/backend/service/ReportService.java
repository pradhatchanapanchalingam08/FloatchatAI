package com.floatchat.backend.service;

import com.floatchat.backend.dto.AnalyticsDto.*;
import com.floatchat.backend.dto.ReportDto;
import com.floatchat.backend.dto.ReportRequestDTO;
import com.floatchat.backend.exception.ResourceNotFoundException;
import com.floatchat.backend.model.Report;
import com.floatchat.backend.model.Role;
import com.floatchat.backend.model.User;
import com.floatchat.backend.repository.AnalyticsRepository;
import com.floatchat.backend.repository.ReportRepository;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import com.itextpdf.text.pdf.draw.LineSeparator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * One-click PDF report: filters, key statistics, AI insights, temperature/salinity trend, depth profile,
 * float locations and a float table. Charts are drawn directly on the PDF canvas (vector, no browser needed).
 */
@Service
@RequiredArgsConstructor
public class ReportService {

    private static final BaseColor DEEP = new BaseColor(9, 42, 74);
    private static final BaseColor TEAL = new BaseColor(15, 156, 142);
    private static final BaseColor CORAL = new BaseColor(229, 80, 63);
    private static final BaseColor AMBER = new BaseColor(217, 156, 46);
    private static final BaseColor GRID = new BaseColor(220, 228, 232);

    private final AnalyticsRepository analytics;
    private final InsightGenerator insights;
    private final ReportRepository reportRepository;
    private final AuditService audit;

    @Value("${app.reports.storage-path}")
    private String storagePath;

    public record ReportFile(File file, String downloadName) {}

    @Transactional
    public ReportDto generate(ReportRequestDTO req, User user) {
        LocalDate latest = analytics.latestProfileDate();
        LocalDate to = req.getToDate() != null ? req.getToDate() : latest;
        LocalDate from = req.getFromDate() != null ? req.getFromDate() : (to == null ? null : to.minusYears(1));
        if (from != null && to != null && from.isAfter(to)) throw new IllegalArgumentException("'From' date must not be after 'To' date.");

        Filter f = ExplorerService.normalize(new Filter(req.getRegionName(), req.getOcean(), req.getFloatId(), from, to, req.getMinDepth(), req.getMaxDepth()));
        Summary summary = analytics.summary(f);
        if (summary.measurementCount() == 0) throw new IllegalArgumentException("No measurements match these filters, so a report cannot be generated.");
        List<MonthlyPoint> monthly = analytics.monthly(f);
        List<DepthPoint> depth = analytics.depthProfile(f);
        List<FloatPoint> floats = analytics.latestFloatPoints(f);
        List<String> notes = insights.generate(summary, monthly, depth);

        File dir = new File(storagePath);
        if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("Cannot create report directory");
        File file = new File(dir, "floatchat-report-" + System.currentTimeMillis() + ".pdf");
        try {
            build(file, req, f, summary, monthly, depth, floats, notes);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate the PDF report", e);
        }

        String filters = String.format(Locale.ROOT, "{\"region\":\"%s\",\"ocean\":\"%s\",\"floatId\":\"%s\",\"from\":\"%s\",\"to\":\"%s\"}",
                nv(f.region()), nv(f.ocean()), nv(f.floatId()), from, to);
        Report saved = reportRepository.save(Report.builder().user(user).title(req.getTitle().trim())
                .filtersJson(filters).filePath(file.getAbsolutePath()).build());
        audit.record(user.getEmail(), "REPORT_GENERATED", "Report #" + saved.getId() + " \"" + saved.getTitle() + "\"");
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<ReportDto> listFor(User user) {
        return reportRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream().map(ReportService::toDto).toList();
    }

    /** Owner-or-admin access to the stored PDF. */
    @Transactional(readOnly = true)
    public ReportFile open(Long id, User user) {
        Report r = reportRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Report not found: " + id));
        boolean owner = r.getUser() != null && r.getUser().getId().equals(user.getId());
        if (!owner && user.getRole() != Role.ADMIN) throw new ResourceNotFoundException("Report not found: " + id);
        File file = new File(r.getFilePath());
        if (!file.isFile()) throw new ResourceNotFoundException("The report file is no longer available.");
        String safe = r.getTitle().replaceAll("[^A-Za-z0-9._-]+", "_");
        return new ReportFile(file, safe + ".pdf");
    }

    private static ReportDto toDto(Report r) { return new ReportDto(r.getId(), r.getTitle(), r.getFiltersJson(), r.getCreatedAt()); }
    private static String nv(String s) { return s == null ? "" : s; }

    // ------------------------------------------------------------------ PDF

    private void build(File file, ReportRequestDTO req, Filter f, Summary s, List<MonthlyPoint> monthly,
                       List<DepthPoint> depth, List<FloatPoint> floats, List<String> notes) throws Exception {
        Document doc = new Document(PageSize.A4, 40, 40, 45, 45);
        PdfWriter writer = PdfWriter.getInstance(doc, new FileOutputStream(file));
        doc.open();

        Font h1 = new Font(Font.FontFamily.HELVETICA, 22, Font.BOLD, DEEP);
        Font h2 = new Font(Font.FontFamily.HELVETICA, 14, Font.BOLD, TEAL);
        Font body = new Font(Font.FontFamily.HELVETICA, 10.5f, Font.NORMAL, BaseColor.BLACK);
        Font small = new Font(Font.FontFamily.HELVETICA, 9, Font.NORMAL, BaseColor.DARK_GRAY);

        Paragraph title = new Paragraph(req.getTitle(), h1);
        title.setSpacingAfter(2f);
        doc.add(title);
        doc.add(new Paragraph("FloatChat Ocean Insight Report  |  generated " + LocalDate.now(), small));
        doc.add(new Chunk(new LineSeparator(1f, 100f, TEAL, Element.ALIGN_CENTER, -2)));
        doc.add(Chunk.NEWLINE);

        doc.add(new Paragraph("Selection", h2));
        PdfPTable ft = new PdfPTable(new float[]{1.2f, 3f});
        ft.setWidthPercentage(100);
        ft.setSpacingBefore(6f);
        row(ft, "Region", f.region() == null ? "All regions" : f.region(), body);
        row(ft, "Ocean", f.ocean() == null ? "All" : f.ocean(), body);
        row(ft, "Float", f.floatId() == null ? "All floats" : f.floatId(), body);
        row(ft, "Period", f.from() + "  to  " + f.to(), body);
        row(ft, "Depth", (f.minDepth() == null ? "0" : f.minDepth().toString()) + " - " + (f.maxDepth() == null ? "max" : f.maxDepth() + " m"), body);
        doc.add(ft);
        doc.add(Chunk.NEWLINE);

        doc.add(new Paragraph("Key statistics", h2));
        PdfPTable st = new PdfPTable(4);
        st.setWidthPercentage(100);
        st.setSpacingBefore(6f);
        stat(st, "Avg temperature", fmt(s.avgTemperature(), "°C"));
        stat(st, "Avg salinity", fmt(s.avgSalinity(), " PSU"));
        stat(st, "Temp range", fmt(s.minTemperature(), "") + " to " + fmt(s.maxTemperature(), "°C"));
        stat(st, "Floats / samples", s.floatCount() + " / " + s.measurementCount());
        doc.add(st);
        doc.add(Chunk.NEWLINE);

        doc.add(new Paragraph("AI-generated insights", h2));
        PdfPTable box = new PdfPTable(1);
        box.setWidthPercentage(100);
        box.setSpacingBefore(6f);
        PdfPCell cell = new PdfPCell();
        cell.setPadding(10f);
        cell.setBackgroundColor(new BaseColor(230, 244, 247));
        cell.setBorderColor(TEAL);
        for (String n : notes) {
            Paragraph p = new Paragraph("•  " + n, body);
            p.setSpacingAfter(3f);
            cell.addElement(p);
        }
        box.addCell(cell);
        doc.add(box);

        doc.newPage();
        doc.add(new Paragraph("Temperature & salinity trend", h2));
        doc.add(Chunk.NEWLINE);
        doc.add(centered(trendChart(writer, monthly)));
        doc.add(Chunk.NEWLINE);
        doc.add(new Paragraph("Temperature by depth", h2));
        doc.add(Chunk.NEWLINE);
        doc.add(centered(depthChart(writer, depth)));

        doc.newPage();
        doc.add(new Paragraph("Float locations", h2));
        doc.add(Chunk.NEWLINE);
        doc.add(centered(locationPlot(writer, floats)));
        doc.add(Chunk.NEWLINE);
        doc.add(new Paragraph("Floats in selection (latest profile)", h2));
        PdfPTable tbl = new PdfPTable(new float[]{1.4f, 2.4f, 1.4f, 1f, 1f, 1f});
        tbl.setWidthPercentage(100);
        tbl.setSpacingBefore(6f);
        for (String h : new String[]{"Float", "Region", "Date", "Temp °C", "Sal PSU", "Status"}) {
            PdfPCell c = new PdfPCell(new Phrase(h, new Font(Font.FontFamily.HELVETICA, 9, Font.BOLD, BaseColor.WHITE)));
            c.setBackgroundColor(DEEP);
            c.setPadding(4f);
            tbl.addCell(c);
        }
        Font tf = new Font(Font.FontFamily.HELVETICA, 8.5f);
        for (FloatPoint p : floats.stream().limit(25).toList()) {
            for (String v : new String[]{p.wmoId(), p.region(), String.valueOf(p.date()), String.format(Locale.ROOT, "%.2f", p.temperature()),
                    String.format(Locale.ROOT, "%.2f", p.salinity()), p.status()}) {
                PdfPCell c = new PdfPCell(new Phrase(v, tf));
                c.setPadding(3f);
                c.setBorderColor(GRID);
                tbl.addCell(c);
            }
        }
        doc.add(tbl);
        if (floats.size() > 25) doc.add(new Paragraph("… and " + (floats.size() - 25) + " more floats not shown.", small));

        doc.add(new Paragraph("\nGenerated by FloatChat from ARGO profile data held in the platform database.",
                new Font(Font.FontFamily.HELVETICA, 8, Font.ITALIC, BaseColor.GRAY)));
        doc.close();
    }

    private static Image centered(Image img) { img.setAlignment(Element.ALIGN_CENTER); return img; }

    private static void row(PdfPTable t, String k, String v, Font f) {
        PdfPCell a = new PdfPCell(new Phrase(k, f)); a.setBorder(Rectangle.BOTTOM); a.setBorderColor(GRID); a.setPadding(4f);
        PdfPCell b = new PdfPCell(new Phrase(v, f)); b.setBorder(Rectangle.BOTTOM); b.setBorderColor(GRID); b.setPadding(4f);
        t.addCell(a); t.addCell(b);
    }

    private static void stat(PdfPTable t, String label, String value) {
        PdfPCell c = new PdfPCell();
        Paragraph p = new Paragraph();
        p.add(new Chunk(label + "\n", new Font(Font.FontFamily.HELVETICA, 8.5f, Font.NORMAL, BaseColor.GRAY)));
        p.add(new Chunk(value, new Font(Font.FontFamily.HELVETICA, 11.5f, Font.BOLD, DEEP)));
        c.addElement(p);
        c.setPadding(7f);
        c.setBackgroundColor(new BaseColor(245, 248, 250));
        c.setBorderColor(GRID);
        t.addCell(c);
    }

    private static String fmt(Double v, String unit) { return v == null ? "n/a" : String.format(Locale.ROOT, "%.2f%s", v, unit); }

    // ------------------------------------------------------------------ charts

    private record Series(String name, double[] values, BaseColor color) {}

    private Image trendChart(PdfWriter w, List<MonthlyPoint> monthly) throws Exception {
        double[] temp = monthly.stream().mapToDouble(MonthlyPoint::temperature).toArray();
        double[] sal = monthly.stream().mapToDouble(MonthlyPoint::salinity).toArray();
        List<String> labels = monthly.stream().map(MonthlyPoint::label).toList();
        return lineChart(w, 500, 230, labels, List.of(new Series("Temperature °C", temp, CORAL), new Series("Salinity PSU", sal, TEAL)));
    }

    /** Each series is scaled to its own min/max (different units); the legend states every range. */
    private Image lineChart(PdfWriter w, int width, int height, List<String> labels, List<Series> series) throws Exception {
        PdfTemplate t = w.getDirectContent().createTemplate(width, height);
        BaseFont bf = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
        int left = 40, right = 12, bottom = 28, top = 34;
        float pw = width - left - right, ph = height - top - bottom;

        t.setColorStroke(GRID);
        t.setLineWidth(0.5f);
        for (int g = 0; g <= 4; g++) {
            float y = bottom + ph * g / 4f;
            t.moveTo(left, y); t.lineTo(width - right, y);
        }
        t.stroke();

        int n = labels.size();
        int lx = left;
        for (Series s : series) {
            double min = java.util.Arrays.stream(s.values()).min().orElse(0);
            double max = java.util.Arrays.stream(s.values()).max().orElse(1);
            double span = Math.max(max - min, 1e-6);
            t.setColorStroke(s.color());
            t.setLineWidth(1.8f);
            for (int i = 0; i < n; i++) {
                float x = left + (n == 1 ? pw / 2 : pw * i / (n - 1f));
                float y = (float) (bottom + (s.values()[i] - min) / span * ph);
                if (i == 0) t.moveTo(x, y); else t.lineTo(x, y);
            }
            t.stroke();
            t.setColorFill(s.color());
            t.rectangle(lx, height - 14, 8, 8);
            t.fill();
            t.beginText();
            t.setFontAndSize(bf, 8);
            t.setColorFill(BaseColor.DARK_GRAY);
            String lg = String.format(Locale.ROOT, "%s (%.1f - %.1f)", s.name(), min, max);
            t.showTextAligned(Element.ALIGN_LEFT, lg, lx + 12, height - 13, 0);
            t.endText();
            lx += 205;
        }
        t.beginText();
        t.setFontAndSize(bf, 7.5f);
        t.setColorFill(BaseColor.GRAY);
        if (n > 0) {
            t.showTextAligned(Element.ALIGN_LEFT, labels.get(0), left, bottom - 14, 0);
            t.showTextAligned(Element.ALIGN_RIGHT, labels.get(n - 1), width - right, bottom - 14, 0);
        }
        t.endText();
        return Image.getInstance(t);
    }

    private Image depthChart(PdfWriter w, List<DepthPoint> depth) throws Exception {
        int width = 500, height = 260, left = 48, right = 14, top = 24, bottom = 26;
        PdfTemplate t = w.getDirectContent().createTemplate(width, height);
        BaseFont bf = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
        float pw = width - left - right, ph = height - top - bottom;
        if (depth.size() >= 2) {
            double tmin = depth.stream().mapToDouble(DepthPoint::temperature).min().orElse(0);
            double tmax = depth.stream().mapToDouble(DepthPoint::temperature).max().orElse(1);
            double dmax = depth.stream().mapToDouble(DepthPoint::depth).max().orElse(1);
            double tspan = Math.max(tmax - tmin, 1e-6);
            t.setColorStroke(CORAL);
            t.setLineWidth(2f);
            for (int i = 0; i < depth.size(); i++) {
                float x = (float) (left + (depth.get(i).temperature() - tmin) / tspan * pw);
                float y = (float) (height - top - depth.get(i).depth() / Math.max(dmax, 1) * ph);
                if (i == 0) t.moveTo(x, y); else t.lineTo(x, y);
            }
            t.stroke();
            t.setColorStroke(GRID);
            t.setLineWidth(0.6f);
            t.moveTo(left, bottom); t.lineTo(left, height - top); t.lineTo(width - right, height - top);
            t.stroke();
            t.beginText();
            t.setFontAndSize(bf, 8);
            t.setColorFill(BaseColor.DARK_GRAY);
            t.showTextAligned(Element.ALIGN_LEFT, String.format(Locale.ROOT, "Temperature %.1f - %.1f °C (x)   |   depth 0 - %.0f m (y, increasing downward)", tmin, tmax, dmax), left, height - 12, 0);
            t.endText();
        }
        return Image.getInstance(t);
    }

    private Image locationPlot(PdfWriter w, List<FloatPoint> floats) throws Exception {
        int width = 500, height = 250, pad = 28;
        PdfTemplate t = w.getDirectContent().createTemplate(width, height);
        BaseFont bf = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
        t.setColorFill(new BaseColor(219, 238, 244));
        t.rectangle(0, 0, width, height);
        t.fill();
        if (!floats.isEmpty()) {
            double minLat = floats.stream().mapToDouble(FloatPoint::lat).min().orElse(0), maxLat = floats.stream().mapToDouble(FloatPoint::lat).max().orElse(1);
            double minLon = floats.stream().mapToDouble(FloatPoint::lon).min().orElse(0), maxLon = floats.stream().mapToDouble(FloatPoint::lon).max().orElse(1);
            double latSpan = Math.max(maxLat - minLat, 0.5), lonSpan = Math.max(maxLon - minLon, 0.5);
            for (FloatPoint p : floats) {
                float x = (float) (pad + (p.lon() - minLon) / lonSpan * (width - 2 * pad));
                float y = (float) (pad + (p.lat() - minLat) / latSpan * (height - 2 * pad));
                t.setColorFill("ACTIVE".equals(p.status()) ? TEAL : AMBER);
                t.circle(x, y, 3.2f);
                t.fill();
            }
            t.beginText();
            t.setFontAndSize(bf, 7.5f);
            t.setColorFill(BaseColor.DARK_GRAY);
            t.showTextAligned(Element.ALIGN_LEFT, String.format(Locale.ROOT, "lat %.1f to %.1f  |  lon %.1f to %.1f  |  teal = active, amber = other", minLat, maxLat, minLon, maxLon), 8, 8, 0);
            t.endText();
        }
        return Image.getInstance(t);
    }
}
