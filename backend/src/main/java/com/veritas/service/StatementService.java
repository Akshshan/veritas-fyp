package com.veritas.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.veritas.dto.CreateStatementRequest;
import com.veritas.dto.StatementDto;
import com.veritas.entity.Statement;
import com.veritas.entity.User;
import com.veritas.exception.ResourceNotFoundException;
import com.veritas.repository.CaseRepository;
import com.veritas.repository.StatementRepository;
import com.veritas.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class StatementService {

    private static final Logger log = LoggerFactory.getLogger(StatementService.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final String AI_TRANSLATE_URL = "http://127.0.0.1:8000/translate";

    private final StatementRepository statementRepository;
    private final CaseRepository caseRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public StatementService(StatementRepository statementRepository,
                            CaseRepository caseRepository,
                            UserRepository userRepository,
                            AuditLogService auditLogService) {
        this.statementRepository = statementRepository;
        this.caseRepository = caseRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    private static class TranslationResult {
        final String translatedText;
        final Double confidence;

        TranslationResult(String translatedText, Double confidence) {
            this.translatedText = translatedText;
            this.confidence = confidence;
        }
    }

    private TranslationResult performTranslation(String text, String sourceLang) {
        if (text == null || text.isBlank() || sourceLang == null || sourceLang.equalsIgnoreCase("en")) {
            return new TranslationResult(null, null);
        }

        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
            Map<String, String> body = new HashMap<>();
            body.put("text", text.trim());
            body.put("sourceLang", sourceLang.trim().toLowerCase());
            body.put("targetLang", "en");

            String jsonBody = objectMapper.writeValueAsString(body);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(AI_TRANSLATE_URL))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(response.body());
                if (root.path("success").asBoolean(false)) {
                    String translated = root.path("translatedText").asText(null);
                    Double confidence = root.hasNonNull("confidence") ? root.path("confidence").asDouble() : null;
                    if (translated != null && !translated.isBlank() && !translated.trim().equalsIgnoreCase(text.trim())) {
                        return new TranslationResult(translated.trim(), confidence);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Translation service unavailable or error during translation for language '{}': {}", sourceLang, e.getMessage());
        }

        // Translation failed or unavailable: return nulls, NEVER echo original text or fake confidence
        return new TranslationResult(null, null);
    }

    public List<StatementDto> getStatementsByCaseId(Long caseId) {
        return statementRepository.findByCaseIdOrderByCreatedAtAsc(caseId).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public StatementDto addStatement(Long caseId, CreateStatementRequest request, String email, HttpServletRequest httpRequest) {
        if (!caseRepository.existsById(caseId)) {
            throw new ResourceNotFoundException("Case not found with id: " + caseId);
        }

        User user = userRepository.findByEmail(email).orElse(null);
        Long userId = user != null ? user.getId() : null;

        int words = 0;
        if (request.getOriginalText() != null && !request.getOriginalText().isBlank()) {
            words = request.getOriginalText().trim().split("\\s+").length;
        }

        String lang = request.getLanguage() != null ? request.getLanguage().trim().toLowerCase() : "en";
        String translatedText = null;
        Double translationConfidence = null;

        if (!"en".equals(lang)) {
            // Check if request provided an explicit translation that is NOT a duplicate of the original text
            if (request.getTranslatedText() != null && !request.getTranslatedText().isBlank()
                    && !request.getTranslatedText().trim().equalsIgnoreCase(request.getOriginalText().trim())) {
                translatedText = request.getTranslatedText().trim();
                translationConfidence = 0.92;
            } else {
                TranslationResult tr = performTranslation(request.getOriginalText(), lang);
                translatedText = tr.translatedText;
                translationConfidence = tr.confidence;
            }
        }

        Statement statement = new Statement(
                caseId,
                request.getSpeakerName().trim(),
                request.getRole(),
                request.getStatementDate(),
                request.getStatementTime(),
                lang,
                request.getOriginalText().trim(),
                translatedText,
                translationConfidence,
                words,
                userId
        );

        Statement saved = statementRepository.save(statement);

        auditLogService.log(userId, email, "STATEMENT_ADDED",
                "Added testimony record from " + saved.getSpeakerName() + " (" + saved.getRole() + ") to case #" + caseId, httpRequest);

        return mapToDto(saved);
    }

    @Transactional
    public StatementDto updateStatement(Long id, com.veritas.dto.UpdateStatementRequest request, String email, HttpServletRequest httpRequest) {
        Statement statement = statementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Statement not found with id: " + id));

        statement.setSpeakerName(request.getSpeakerName().trim());
        if (request.getRole() != null) {
            statement.setRole(request.getRole());
        }
        if (request.getStatementDate() != null) {
            statement.setStatementDate(request.getStatementDate());
        }
        if (request.getStatementTime() != null) {
            statement.setStatementTime(request.getStatementTime());
        }
        if (request.getOriginalText() != null) {
            String newText = request.getOriginalText().trim();
            statement.setOriginalText(newText);
            statement.setWordCount(newText.split("\\s+").length);

            // Re-translate if non-English
            if (!"en".equalsIgnoreCase(statement.getLanguage())) {
                TranslationResult tr = performTranslation(newText, statement.getLanguage());
                statement.setTranslatedText(tr.translatedText);
                statement.setTranslationConfidence(tr.confidence);
            }
        }

        Statement saved = statementRepository.save(statement);
        auditLogService.log(null, email, "STATEMENT_UPDATED",
                "Updated statement ID #" + id + " (" + saved.getSpeakerName() + ")", httpRequest);

        return mapToDto(saved);
    }

    @Transactional
    public void deleteStatement(Long id, String email, HttpServletRequest httpRequest) {
        Statement statement = statementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Statement not found with id: " + id));

        statementRepository.delete(statement);

        auditLogService.log(null, email, "STATEMENT_DELETED",
                "Removed statement ID #" + id + " (" + statement.getSpeakerName() + ")", httpRequest);
    }

    private StatementDto mapToDto(Statement s) {
        return new StatementDto(
                s.getId(),
                s.getCaseId(),
                AnalysisService.toTitleCase(s.getSpeakerName()),
                s.getRole(),
                s.getStatementDate(),
                s.getStatementTime(),
                s.getLanguage(),
                s.getOriginalText(),
                s.getTranslatedText(),
                s.getTranslationConfidence(),
                s.getWordCount(),
                s.getCreatedById(),
                s.getCreatedAt()
        );
    }
}
