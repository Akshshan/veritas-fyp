package com.veritas.controller;

import com.veritas.dto.ApiResponse;
import com.veritas.entity.Report;
import com.veritas.exception.ResourceNotFoundException;
import com.veritas.repository.ReportRepository;
import com.veritas.service.PdfExportService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportRepository reportRepository;
    private final PdfExportService pdfExportService;

    public ReportController(ReportRepository reportRepository, PdfExportService pdfExportService) {
        this.reportRepository = reportRepository;
        this.pdfExportService = pdfExportService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Report>>> getAllReports() {
        List<Report> reports = reportRepository.findAllByOrderByCreatedAtDesc();
        return ResponseEntity.ok(ApiResponse.ok("Reports retrieved", reports));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadReportById(
            @PathVariable Long id,
            Authentication authentication,
            HttpServletRequest request) {
        Report report = reportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found with id: " + id));

        byte[] pdfBytes = pdfExportService.generateCasePdf(report.getCaseId());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(HttpHeaders.readOnlyHttpHeaders(headers).getContentDisposition().attachment().filename(report.getFileName()).build());
        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }
}
