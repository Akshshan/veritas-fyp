package com.veritas.service;

import com.veritas.dto.CaseDto;
import com.veritas.dto.CreateCaseRequest;
import com.veritas.dto.UpdateCaseRequest;
import com.veritas.entity.Case;
import com.veritas.entity.CaseStatus;
import com.veritas.entity.Role;
import com.veritas.entity.User;
import com.veritas.exception.ResourceNotFoundException;
import com.veritas.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CaseService {

    private final CaseRepository caseRepository;
    private final UserRepository userRepository;
    private final StatementRepository statementRepository;
    private final ContradictionRepository contradictionRepository;
    private final TimelineEventRepository timelineEventRepository;
    private final ConsistencyResultRepository consistencyResultRepository;
    private final AuditLogService auditLogService;

    public CaseService(CaseRepository caseRepository,
                       UserRepository userRepository,
                       StatementRepository statementRepository,
                       ContradictionRepository contradictionRepository,
                       TimelineEventRepository timelineEventRepository,
                       ConsistencyResultRepository consistencyResultRepository,
                       AuditLogService auditLogService) {
        this.caseRepository = caseRepository;
        this.userRepository = userRepository;
        this.statementRepository = statementRepository;
        this.contradictionRepository = contradictionRepository;
        this.timelineEventRepository = timelineEventRepository;
        this.consistencyResultRepository = consistencyResultRepository;
        this.auditLogService = auditLogService;
    }

    public List<CaseDto> getCasesForUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));

        List<Case> cases;
        if (user.getRole() == Role.ROLE_ADMIN) {
            cases = caseRepository.findAll();
        } else {
            cases = caseRepository.findByLeadInvestigatorId(user.getId());
        }

        return cases.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    public CaseDto getCaseById(Long id) {
        Case c = caseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found with id: " + id));
        return mapToDto(c);
    }

    @Transactional
    public CaseDto createCase(CreateCaseRequest request, String email, HttpServletRequest httpRequest) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));

        long count = caseRepository.count() + 1;
        String caseNumber = String.format("VER-2026-%03d", count);

        Case newCase = new Case(
                caseNumber,
                request.getTitle().trim(),
                request.getDescription() != null ? request.getDescription().trim() : "",
                request.getIncidentDate(),
                CaseStatus.OPEN,
                user.getId(),
                user.getId()
        );

        Case saved = caseRepository.save(newCase);

        auditLogService.log(user.getId(), email, "CASE_CREATED",
                "Created new investigation case: " + saved.getCaseNumber() + " - " + saved.getTitle(), httpRequest);

        return mapToDto(saved);
    }

    @Transactional
    public CaseDto updateCase(Long id, UpdateCaseRequest request, String email, HttpServletRequest httpRequest) {
        Case c = caseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found with id: " + id));

        c.setTitle(request.getTitle().trim());
        if (request.getDescription() != null) {
            c.setDescription(request.getDescription().trim());
        }
        if (request.getIncidentDate() != null) {
            c.setIncidentDate(request.getIncidentDate());
        }
        if (request.getStatus() != null) {
            c.setStatus(request.getStatus());
        }

        Case saved = caseRepository.save(c);
        auditLogService.log(null, email, "CASE_UPDATED",
                "Updated case file: " + saved.getCaseNumber() + " - " + saved.getTitle(), httpRequest);

        return mapToDto(saved);
    }

    @Transactional
    public CaseDto closeCase(Long id, String email, HttpServletRequest httpRequest) {
        Case c = caseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found with id: " + id));

        c.setStatus(CaseStatus.CLOSED);
        Case saved = caseRepository.save(c);

        auditLogService.log(null, email, "CASE_CLOSED",
                "Formally closed investigation case: " + saved.getCaseNumber(), httpRequest);

        return mapToDto(saved);
    }

    @Transactional
    public void deleteCase(Long id, String email, HttpServletRequest httpRequest) {
        Case c = caseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found with id: " + id));

        statementRepository.deleteByCaseId(id);
        contradictionRepository.deleteByCaseId(id);
        timelineEventRepository.deleteByCaseId(id);
        consistencyResultRepository.deleteByCaseId(id);
        caseRepository.delete(c);

        auditLogService.log(null, email, "CASE_DELETED",
                "Deleted case file and associated evidence: " + c.getCaseNumber(), httpRequest);
    }

    private CaseDto mapToDto(Case c) {
        long stCount = statementRepository.countByCaseId(c.getId());
        long contCount = contradictionRepository.countByCaseIdAndClassification(c.getId(), com.veritas.entity.ContradictionType.CONTRADICTION);

        String leadName = "Unassigned";
        if (c.getLeadInvestigatorId() != null) {
            leadName = userRepository.findById(c.getLeadInvestigatorId())
                    .map(User::getFullName)
                    .orElse("Assigned Investigator");
        }

        return new CaseDto(
                c.getId(),
                c.getCaseNumber(),
                c.getTitle(),
                c.getDescription(),
                c.getIncidentDate(),
                c.getStatus(),
                c.getLeadInvestigatorId(),
                leadName,
                stCount,
                contCount,
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }
}
