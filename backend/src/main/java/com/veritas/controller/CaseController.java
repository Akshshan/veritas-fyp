package com.veritas.controller;

import com.veritas.dto.*;
import com.veritas.entity.ConsistencyResult;
import com.veritas.entity.Contradiction;
import com.veritas.entity.TimelineEvent;
import com.veritas.service.AnalysisService;
import com.veritas.service.CaseService;
import com.veritas.service.StatementService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cases")
public class CaseController {

    private final CaseService caseService;
    private final StatementService statementService;
    private final AnalysisService analysisService;
    private final com.veritas.service.PdfExportService pdfExportService;
    private final com.veritas.repository.ReportRepository reportRepository;
    private final com.veritas.repository.UserRepository userRepository;

    public CaseController(CaseService caseService,
                          StatementService statementService,
                          AnalysisService analysisService,
                          com.veritas.service.PdfExportService pdfExportService,
                          com.veritas.repository.ReportRepository reportRepository,
                          com.veritas.repository.UserRepository userRepository) {
        this.caseService = caseService;
        this.statementService = statementService;
        this.analysisService = analysisService;
        this.pdfExportService = pdfExportService;
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CaseDto>>> getCases(Authentication authentication) {
        List<CaseDto> cases = caseService.getCasesForUser(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok("Cases retrieved", cases));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CaseDto>> getCaseById(@PathVariable Long id) {
        CaseDto c = caseService.getCaseById(id);
        return ResponseEntity.ok(ApiResponse.ok("Case retrieved", c));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CaseDto>> createCase(
            @Valid @RequestBody CreateCaseRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {
        CaseDto created = caseService.createCase(request, authentication.getName(), httpRequest);
        return ResponseEntity.ok(ApiResponse.ok("Case created successfully", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CaseDto>> updateCase(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCaseRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {
        CaseDto updated = caseService.updateCase(id, request, authentication.getName(), httpRequest);
        return ResponseEntity.ok(ApiResponse.ok("Case updated successfully", updated));
    }

    @PostMapping("/{id}/close")
    public ResponseEntity<ApiResponse<CaseDto>> closeCase(
            @PathVariable Long id,
            Authentication authentication,
            HttpServletRequest httpRequest) {
        CaseDto closed = caseService.closeCase(id, authentication.getName(), httpRequest);
        return ResponseEntity.ok(ApiResponse.ok("Case closed successfully", closed));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCase(
            @PathVariable Long id,
            Authentication authentication,
            HttpServletRequest httpRequest) {
        caseService.deleteCase(id, authentication.getName(), httpRequest);
        return ResponseEntity.ok(ApiResponse.ok("Case deleted successfully"));
    }

    // Statements sub-resource
    @GetMapping("/{caseId}/statements")
    public ResponseEntity<ApiResponse<List<StatementDto>>> getStatements(@PathVariable Long caseId) {
        List<StatementDto> statements = statementService.getStatementsByCaseId(caseId);
        return ResponseEntity.ok(ApiResponse.ok("Statements retrieved", statements));
    }

    @PostMapping("/{caseId}/statements")
    public ResponseEntity<ApiResponse<StatementDto>> addStatement(
            @PathVariable Long caseId,
            @Valid @RequestBody CreateStatementRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {
        StatementDto statement = statementService.addStatement(caseId, request, authentication.getName(), httpRequest);
        return ResponseEntity.ok(ApiResponse.ok("Statement recorded successfully", statement));
    }

    @PutMapping("/{caseId}/statements/{statementId}")
    public ResponseEntity<ApiResponse<StatementDto>> updateStatement(
            @PathVariable Long caseId,
            @PathVariable Long statementId,
            @Valid @RequestBody UpdateStatementRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {
        StatementDto statement = statementService.updateStatement(statementId, request, authentication.getName(), httpRequest);
        return ResponseEntity.ok(ApiResponse.ok("Statement updated successfully", statement));
    }

    @DeleteMapping("/{caseId}/statements/{statementId}")
    public ResponseEntity<ApiResponse<Void>> deleteStatement(
            @PathVariable Long caseId,
            @PathVariable Long statementId,
            Authentication authentication,
            HttpServletRequest httpRequest) {
        statementService.deleteStatement(statementId, authentication.getName(), httpRequest);
        return ResponseEntity.ok(ApiResponse.ok("Statement deleted successfully"));
    }

    // Analysis sub-resource
    @PostMapping("/{caseId}/analysis/run")
    public ResponseEntity<ApiResponse<Map<String, Object>>> runAnalysis(
            @PathVariable Long caseId,
            Authentication authentication,
            HttpServletRequest httpRequest) {
        Map<String, Object> result = analysisService.runAnalysis(caseId, authentication.getName(), httpRequest);
        return ResponseEntity.ok(ApiResponse.ok("Analysis completed successfully", result));
    }

    @GetMapping("/{caseId}/contradictions")
    public ResponseEntity<ApiResponse<List<Contradiction>>> getContradictions(@PathVariable Long caseId) {
        List<Contradiction> list = analysisService.getContradictions(caseId);
        return ResponseEntity.ok(ApiResponse.ok("Contradictions retrieved", list));
    }

    @GetMapping("/{caseId}/analysis/debug-logs")
    public ResponseEntity<ApiResponse<List<String>>> getAnalysisDebugLogs(@PathVariable Long caseId) {
        List<String> logs = analysisService.getDebugLogs(caseId);
        return ResponseEntity.ok(ApiResponse.ok("Analysis debug logs retrieved", logs));
    }

    @GetMapping("/{caseId}/timeline")
    public ResponseEntity<ApiResponse<List<TimelineEvent>>> getTimeline(@PathVariable Long caseId) {
        List<TimelineEvent> list = analysisService.getTimelineEvents(caseId);
        return ResponseEntity.ok(ApiResponse.ok("Timeline events retrieved", list));
    }

    @GetMapping("/{caseId}/consistency")
    public ResponseEntity<ApiResponse<List<ConsistencyResult>>> getConsistency(@PathVariable Long caseId) {
        List<ConsistencyResult> list = analysisService.getConsistencyResults(caseId);
        return ResponseEntity.ok(ApiResponse.ok("Consistency results retrieved", list));
    }

    @RequestMapping(
            value = {"/{caseId}/export-pdf", "/{caseId}/reports/download-pdf"},
            method = {RequestMethod.GET, RequestMethod.POST},
            produces = org.springframework.http.MediaType.APPLICATION_PDF_VALUE
    )
    public ResponseEntity<byte[]> exportCasePdf(
            @PathVariable Long caseId,
            Authentication authentication,
            HttpServletRequest httpRequest) {
        Long userId = null;
        String email = null;
        String fullName = null;
        if (authentication != null && authentication.getName() != null) {
            email = authentication.getName();
            var userOpt = userRepository.findByEmail(email);
            if (userOpt.isPresent()) {
                userId = userOpt.get().getId();
                fullName = userOpt.get().getFullName();
            }
        }
        byte[] pdfBytes = pdfExportService.generateCasePdf(caseId, userId, email, fullName, httpRequest);
        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_PDF);
        headers.setContentDisposition(org.springframework.http.ContentDisposition.attachment().filename("case_" + caseId + "_dossier.pdf").build());
        return new ResponseEntity<>(pdfBytes, headers, org.springframework.http.HttpStatus.OK);
    }

    @GetMapping("/{caseId}/reports")
    public ResponseEntity<ApiResponse<List<com.veritas.entity.Report>>> getCaseReports(@PathVariable Long caseId) {
        List<com.veritas.entity.Report> reports = reportRepository.findByCaseIdOrderByCreatedAtDesc(caseId);
        return ResponseEntity.ok(ApiResponse.ok("Case reports retrieved", reports));
    }
}
