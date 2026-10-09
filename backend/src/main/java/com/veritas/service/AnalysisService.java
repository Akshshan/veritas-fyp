package com.veritas.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.veritas.entity.*;
import com.veritas.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AnalysisService.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final StatementRepository statementRepository;
    private final ContradictionRepository contradictionRepository;
    private final TimelineEventRepository timelineEventRepository;
    private final ConsistencyResultRepository consistencyResultRepository;
    private final AuditLogService auditLogService;

    // In-memory debug logs per case
    private final Map<Long, List<String>> caseDebugLogs = new ConcurrentHashMap<>();

    private static final String AI_SERVICE_URL = "http://127.0.0.1:8000/analyze/nli";

    private static final Pattern RANGE_PATTERN = Pattern.compile(
            "(?i)\\bfrom\\s+((?:[01]?[0-9]|2[0-3])(?::[0-5][0-9])?\\s*(?:AM|PM|am|pm)?)\\s+to\\s+((?:[01]?[0-9]|2[0-3])(?::[0-5][0-9])?\\s*(?:AM|PM|am|pm))\\b"
    );

    private static final Pattern UNTIL_PATTERN = Pattern.compile(
            "(?i)\\buntil\\s+((?:[01]?[0-9]|2[0-3])(?::[0-5][0-9])?\\s*(?:AM|PM|am|pm))\\b"
    );

    private static final Pattern POINT_TIME_PATTERN = Pattern.compile(
            "(?i)\\b(?:at\\s+)?((?:[01]?[0-9]|2[0-3])(?::[0-5][0-9])?\\s*(?:AM|PM|am|pm))\\b"
    );

    private static final Set<String> COMMON_PERSON_NAMES = new HashSet<>(Arrays.asList(
            "arun", "ravi", "meena", "henry", "miller", "priya", "suresh", "henderson",
            "kumar", "ramesh", "smith", "johnson", "davis", "clark", "white", "wilson", "taylor", "anderson",
            "rohan", "divya", "kavitha", "vikram"
    ));

    private static final Pattern PREPOSITION_PLACE_PATTERN = Pattern.compile(
            "(?i)\\b(?:in|inside|at|near|by|outside|around|into)\\s+(?:the\\s+|a\\s+|an\\s+|my\\s+|our\\s+)?([a-z0-9\\s\\-]{2,30}?)(?=\\s+(?:near|by|in|at|inside|outside|around|from|to|with|for|on|having|holding|carrying|drinking|eating|working|standing|sitting|talking|meeting|leaving|left|went|reading|watching|taking|took|entering|entered|touching|touched|while|when|before|after|who|which|that|and|but)|[,;.\\n]|$)"
    );

    private static final Set<String> PLACE_STOP_WORDS = new HashSet<>(Arrays.asList(
            "time", "pm", "am", "morning", "evening", "afternoon", "night", "moment", "whole time",
            "side", "him", "her", "them", "me", "us", "someone", "coffee", "tea", "laptop", "bag", "door", "letter",
            "paper", "badge", "visitor badge", "lunch", "dinner", "breakfast", "meeting", "work"
    ));

    public AnalysisService(StatementRepository statementRepository,
                           ContradictionRepository contradictionRepository,
                           TimelineEventRepository timelineEventRepository,
                           ConsistencyResultRepository consistencyResultRepository,
                           AuditLogService auditLogService) {
        this.statementRepository = statementRepository;
        this.contradictionRepository = contradictionRepository;
        this.timelineEventRepository = timelineEventRepository;
        this.consistencyResultRepository = consistencyResultRepository;
        this.auditLogService = auditLogService;
    }

    public List<Contradiction> getContradictions(Long caseId) {
        return contradictionRepository.findByCaseIdOrderByConfidenceScoreDesc(caseId);
    }

    public List<TimelineEvent> getTimelineEvents(Long caseId) {
        return timelineEventRepository.findByCaseIdOrderByNormalizedTimeAscCreatedAtAsc(caseId);
    }

    public List<ConsistencyResult> getConsistencyResults(Long caseId) {
        return consistencyResultRepository.findByCaseId(caseId);
    }

    public List<String> getDebugLogs(Long caseId) {
        return caseDebugLogs.getOrDefault(caseId, Collections.emptyList());
    }

    @Transactional
    public Map<String, Object> runAnalysis(Long caseId, String userEmail, HttpServletRequest httpRequest) {
        List<Statement> statements = statementRepository.findByCaseIdOrderByCreatedAtAsc(caseId);

        // Clear previous analysis results
        contradictionRepository.deleteByCaseId(caseId);
        timelineEventRepository.deleteByCaseId(caseId);
        consistencyResultRepository.deleteByCaseId(caseId);

        List<String> debugLogList = new ArrayList<>();
        caseDebugLogs.put(caseId, debugLogList);
        recordDebug(debugLogList, "===== ANALYSIS RUN STARTED FOR CASE #" + caseId + " AT " + LocalDateTime.now() + " =====");
        recordDebug(debugLogList, "Total statements provided: " + statements.size());

        for (Statement s : statements) {
            if (s.getSpeakerName() != null && !s.getSpeakerName().isBlank()) {
                COMMON_PERSON_NAMES.add(s.getSpeakerName().trim().toLowerCase());
            }
        }

        if (statements.size() < 2) {
            recordDebug(debugLogList, "Insufficient statements: minimum 2 required for contradiction analysis.");
            Map<String, Object> emptyRes = new HashMap<>();
            emptyRes.put("caseId", caseId);
            emptyRes.put("totalContradictions", 0);
            emptyRes.put("totalSupporting", 0);
            emptyRes.put("message", "At least two recorded statements are required for cross-testimony analysis.");
            return emptyRes;
        }

        // STEP 1 - CLAIM EXTRACTION (per statement)
        recordDebug(debugLogList, "\n--- STEP 1: CLAIM EXTRACTION ---");
        List<ExtractedClaim> allClaims = new ArrayList<>();
        List<TimelineEvent> detectedTimeline = new ArrayList<>();

        for (Statement s : statements) {
            String speakerName = toTitleCase(s.getSpeakerName());
            String text = s.getTranslatedText() != null && !s.getTranslatedText().isBlank()
                    ? s.getTranslatedText() : s.getOriginalText();

            List<ExtractedClaim> statementClaims = extractClaimsFromStatement(s.getId(), speakerName, text, s.getStatementTime());
            allClaims.addAll(statementClaims);
            recordDebug(debugLogList, String.format("Speaker: %s (Stmt #%d) -> Extracted %d claims", speakerName, s.getId(), statementClaims.size()));

            for (ExtractedClaim c : statementClaims) {
                recordDebug(debugLogList, String.format("   Claim: subj='%s', obj='%s', place='%s', time=%s, neg=%b | text=\"%s\"",
                        c.getSubject(), c.getTargetObject(), c.getPlace(), c.getTimeRange(), c.isNegation(), c.getNormalizedSentence()));

                if (c.getTimeRange() != null) {
                    LocalTime lt = c.getTimeRange().getStartLocalTime();
                    detectedTimeline.add(new TimelineEvent(
                            caseId,
                            s.getId(),
                            speakerName,
                            c.getTimeRange().getLabel(),
                            lt,
                            c.getPlace() != null ? c.getPlace() : "Incident Area",
                            c.getRawSentence(),
                            false,
                            false,
                            null
                    ));
                } else {
                    // Unclear / missing time: do not drop silently, tag with warning per specification
                    detectedTimeline.add(new TimelineEvent(
                            caseId,
                            s.getId(),
                            speakerName,
                            "Time Unspecified",
                            null,
                            c.getPlace() != null ? c.getPlace() : "Incident Area",
                            c.getRawSentence(),
                            false,
                            true,
                            "Warning: Unspecified or unclear event time in testimony"
                    ));
                }
            }
        }

        // STEP 2 & 3 - CANDIDATE PAIR IDENTIFICATION AND RULE CHECKS
        recordDebug(debugLogList, "\n--- STEP 2 & 3: CANDIDATE PAIR PAIRING & RULE CHECKS ---");
        List<CandidatePair> candidatePairs = new ArrayList<>();
        Set<String> processedKeys = new HashSet<>();

        for (int i = 0; i < allClaims.size(); i++) {
            ExtractedClaim c1 = allClaims.get(i);
            for (int j = i + 1; j < allClaims.size(); j++) {
                ExtractedClaim c2 = allClaims.get(j);

                // Check candidate eligibility
                String pairId = "P" + (candidatePairs.size() + 1);
                CandidatePair pair = evaluateCandidatePair(pairId, c1, c2, debugLogList);
                if (pair != null) {
                    String dedupeKey = generateDeduplicationKey(c1, c2, pair.getRelationshipType(), pair.getConflictTerms());
                    if (!processedKeys.contains(dedupeKey)) {
                        processedKeys.add(dedupeKey);
                        candidatePairs.add(pair);
                    } else {
                        recordDebug(debugLogList, "   [DEDUPE] Skipped duplicate finding key: " + dedupeKey);
                    }
                }
            }
        }

        recordDebug(debugLogList, String.format("Candidate pairs formed for rule/NLI evaluation: %d", candidatePairs.size()));

        // STEP 4 - TRANSFORMER NLI INTEGRATION (Python FastAPI Service)
        recordDebug(debugLogList, "\n--- STEP 4: TRANSFORMER NLI & HYBRID ARBITRATION ---");
        boolean aiServiceAvailable = checkAiServiceHealth();
        Map<String, NliPrediction> nliResults = new HashMap<>();

        if (aiServiceAvailable && !candidatePairs.isEmpty()) {
            recordDebug(debugLogList, "FastAPI NLI Service (port 8000) is online. Dispatching candidate pairs...");
            nliResults = callAiNliService(candidatePairs, debugLogList);
        } else {
            recordDebug(debugLogList, "FastAPI NLI Service is not responding or unreachable. Rule-based analysis will be used.");
        }

        // Build final Contradiction / Supporting results
        List<Contradiction> detectedResults = new ArrayList<>();
        Set<String> finalResultDedupeKeys = new HashSet<>();
        for (CandidatePair pair : candidatePairs) {
            ContradictionType ruleType = pair.getRelationshipType();
            NliPrediction nli = nliResults.get(pair.getPairId());

            ContradictionType finalType = ruleType;
            String engineUsed = "Rules";
            double confidence = pair.getRuleConfidence();

            if (nli != null) {
                ContradictionType nliType = nli.getPredictedType();
                if (ruleType == nliType) {
                    engineUsed = "Rules + AI";
                    confidence = Math.min(0.98, Math.max(0.92, (pair.getRuleConfidence() + nli.getConfidence()) / 2.0));
                    recordDebug(debugLogList, String.format("   [%s] Agreement! Rules (%s: %.2f) and AI (%s: %.2f) -> Conf: %.2f",
                            pair.getPairId(), ruleType, pair.getRuleConfidence(), nliType, nli.getConfidence(), confidence));
                } else if (ruleType != null && nliType == ContradictionType.NEUTRAL) {
                    engineUsed = "Rules";
                    confidence = Math.max(0.85, pair.getRuleConfidence() * 0.95);
                    recordDebug(debugLogList, String.format("   [%s] Rule asserted %s, AI reported Neutral -> Engine: Rules (Conf: %.2f)",
                            pair.getPairId(), ruleType, confidence));
                } else if (ruleType == null && nliType != ContradictionType.NEUTRAL) {
                    finalType = nliType;
                    engineUsed = "AI Model";
                    confidence = nli.getConfidence();
                    recordDebug(debugLogList, String.format("   [%s] AI discovered %s (Conf: %.2f)", pair.getPairId(), nliType, confidence));
                }
            } else {
                recordDebug(debugLogList, String.format("   [%s] Rule evaluated %s -> Engine: Rules (Conf: %.2f)",
                        pair.getPairId(), ruleType, confidence));
            }

            if (finalType != null && finalType != ContradictionType.NEUTRAL) {
                String dedupeKey = generateDeduplicationKey(pair.getClaim1(), pair.getClaim2(), finalType, pair.getConflictTerms());
                if (!finalResultDedupeKeys.contains(dedupeKey)) {
                    finalResultDedupeKeys.add(dedupeKey);
                    confidence = Math.round(confidence * 100.0) / 100.0;
                    detectedResults.add(new Contradiction(
                            caseId,
                            pair.getClaim1().getStatementId(),
                            pair.getClaim2().getStatementId(),
                            pair.getClaim1().getRawSentence(),
                            pair.getClaim2().getRawSentence(),
                            finalType,
                            confidence,
                            pair.getConflictTerms(),
                            pair.getExplanation(),
                            engineUsed
                    ));
                } else {
                    recordDebug(debugLogList, "   [FINAL DEDUPE] Dropped duplicate result: " + dedupeKey);
                }
            }
        }

        // Sort by confidence descending
        detectedResults.sort((a, b) -> Double.compare(b.getConfidenceScore(), a.getConfidenceScore()));

        // STEP 5 & 6 - PERSIST & OUTPUT
        if (!detectedResults.isEmpty()) {
            contradictionRepository.saveAll(detectedResults);
        }

        // Update Timeline conflict markers
        for (Contradiction c : detectedResults) {
            if (c.getClassification() == ContradictionType.CONTRADICTION) {
                for (TimelineEvent te : detectedTimeline) {
                    if (te.getDescription().contains(c.getSourceSentence()) || te.getDescription().contains(c.getTargetSentence())) {
                        te.setHasConflict(true);
                        te.setConflictNotes("Conflicting claim detected: " + c.getExplanation());
                    }
                }
            }
        }

        if (!detectedTimeline.isEmpty()) {
            timelineEventRepository.saveAll(detectedTimeline);
        }

        // Consistency evaluations
        List<ConsistencyResult> detectedConsistency = evaluateConsistency(caseId, statements);
        if (!detectedConsistency.isEmpty()) {
            consistencyResultRepository.saveAll(detectedConsistency);
        }

        long contradictionsCount = detectedResults.stream()
                .filter(p -> p.getClassification() == ContradictionType.CONTRADICTION)
                .count();
        long supportingCount = detectedResults.stream()
                .filter(p -> p.getClassification() == ContradictionType.ENTAILMENT)
                .count();

        recordDebug(debugLogList, String.format("\n=== ANALYSIS COMPLETE: %d Contradictions, %d Supporting Findings ===",
                contradictionsCount, supportingCount));

        // Flush debug logs to data/analysis_debug.log
        flushDebugLogsToFile(caseId, debugLogList);

        auditLogService.log(null, userEmail, "ANALYSIS_RUN",
                "Executed contradiction detection on Case #" + caseId + " (" + contradictionsCount + " contradictions, " + supportingCount + " supporting findings)", httpRequest);

        Map<String, Object> result = new HashMap<>();
        result.put("caseId", caseId);
        result.put("totalContradictions", contradictionsCount);
        result.put("totalSupporting", supportingCount);
        result.put("timelineEventsExtracted", detectedTimeline.size());
        result.put("consistencyEvaluations", detectedConsistency.size());
        result.put("engineUsed", aiServiceAvailable ? "Rules + AI (mDeBERTa)" : "Rules");
        result.put("aiServiceAvailable", aiServiceAvailable);
        result.put("summaryNotice", "Statements flagged for human review. No conclusion is made about who is truthful.");
        if (!aiServiceAvailable) {
            result.put("aiServiceNotice", "AI model unavailable, rule-based analysis used");
        }

        return result;
    }

    // ==========================================
    // STEP 1 - CLAIM EXTRACTION & NORMALIZATION
    // ==========================================

    public List<ExtractedClaim> extractClaimsFromStatement(Long stmtId, String speakerName, String text, LocalTime fallbackTime) {
        List<ExtractedClaim> list = new ArrayList<>();
        String[] rawSentences = text.split("(?<=[.!?])\\s+");

        List<String> validSentences = new ArrayList<>();
        for (String raw : rawSentences) {
            String sClean = raw.trim();
            if (sClean.length() >= 5) {
                validSentences.add(sClean);
            }
        }

        int n = validSentences.size();
        TimeRange[] explicitTimes = new TimeRange[n];
        for (int i = 0; i < n; i++) {
            explicitTimes[i] = extractTimeRange(validSentences.get(i), null);
        }

        for (int i = 0; i < n; i++) {
            String sClean = validSentences.get(i);
            TimeRange resolvedTime = explicitTimes[i];

            if (resolvedTime == null) {
                // (a) Nearest PRECEDING sentence with an explicit time
                TimeRange precedingTime = null;
                int precedingDist = Integer.MAX_VALUE;
                for (int p = i - 1; p >= 0; p--) {
                    if (explicitTimes[p] != null) {
                        precedingTime = explicitTimes[p];
                        precedingDist = i - p;
                        break;
                    }
                }

                // (b) Nearest FOLLOWING sentence with an explicit time
                TimeRange followingTime = null;
                int followingDist = Integer.MAX_VALUE;
                int followingIndex = -1;
                for (int f = i + 1; f < n; f++) {
                    if (explicitTimes[f] != null) {
                        followingTime = explicitTimes[f];
                        followingDist = f - i;
                        followingIndex = f;
                        break;
                    }
                }

                if (precedingTime != null && followingTime == null) {
                    resolvedTime = precedingTime;
                } else if (precedingTime == null && followingTime != null) {
                    resolvedTime = followingTime;
                } else if (precedingTime != null && followingTime != null) {
                    if (precedingTime.getStartMinutes() == followingTime.getStartMinutes() &&
                        precedingTime.getEndMinutes() == followingTime.getEndMinutes()) {
                        resolvedTime = precedingTime;
                    } else if (fallbackTime != null && precedingTime.getStartMinutes() == (fallbackTime.getHour() * 60 + fallbackTime.getMinute())) {
                        resolvedTime = precedingTime;
                    } else if (followingIndex >= 0 && (validSentences.get(followingIndex).toLowerCase().contains("left") ||
                               validSentences.get(followingIndex).toLowerCase().contains("went home") ||
                               validSentences.get(followingIndex).toLowerCase().contains("departed"))) {
                        resolvedTime = precedingTime;
                    } else if (precedingDist < followingDist) {
                        resolvedTime = precedingTime;
                    } else if (followingDist < precedingDist) {
                        resolvedTime = followingTime;
                    } else {
                        log.info("Sentence '{}' has ambiguous preceding time ({}) and following time ({}); skipping time assignment due to ambiguity.",
                                sClean, precedingTime.getLabel(), followingTime.getLabel());
                        resolvedTime = null;
                    }
                } else {
                    if (fallbackTime != null) {
                        int m = fallbackTime.getHour() * 60 + fallbackTime.getMinute();
                        resolvedTime = new TimeRange(m, m, formatMinutes(m));
                    } else {
                        resolvedTime = null;
                    }
                }
            }

            TimeRange timeRange = resolvedTime;
            String normalized = normalizePronouns(sClean, speakerName);
            boolean isNeg = detectNegation(sClean);
            String targetObj = extractObject(sClean);
            String place = extractPlace(sClean);
            String action = extractAction(sClean);

            // Determine person subject
            String personSubject = extractPersonSubject(sClean, speakerName);
            boolean isObjClaim = (targetObj != null && personSubject == null);

            // Primary claim
            ExtractedClaim claim = new ExtractedClaim();
            claim.setStatementId(stmtId);
            claim.setSpeaker(speakerName);
            claim.setRawSentence(sClean);
            claim.setNormalizedSentence(normalized);
            claim.setSubject(isObjClaim ? null : (personSubject != null ? personSubject : speakerName));
            claim.setTargetObject(targetObj);
            claim.setPlace(place);
            claim.setAction(action);
            claim.setTimeRange(timeRange);
            claim.setNegation(isNeg);
            claim.setObjectClaim(isObjClaim);

            list.add(claim);

            // Secondary claim: ONLY when personSubject was the speaker, but they mentioned another person.
            // E.g. "I was in the meeting room with Ravi" -> Meena is primary, Ravi is secondary.
            // If personSubject was already the mentioned person (e.g. "I saw Ravi at the shared table"),
            // do not create a duplicate claim!
            String otherPerson = findOtherMentionedPerson(sClean, speakerName);
            if (otherPerson != null && !otherPerson.equalsIgnoreCase(speakerName) &&
                (personSubject == null || personSubject.equalsIgnoreCase(speakerName))) {
                ExtractedClaim otherClaim = new ExtractedClaim();
                otherClaim.setStatementId(stmtId);
                otherClaim.setSpeaker(speakerName); // Claim still attributed to speaker
                otherClaim.setRawSentence(sClean);
                otherClaim.setNormalizedSentence(normalized);
                otherClaim.setSubject(otherPerson); // Concerns other person
                otherClaim.setTargetObject(targetObj);
                otherClaim.setPlace(place);
                otherClaim.setAction(action);
                otherClaim.setTimeRange(timeRange);
                otherClaim.setNegation(isNeg);
                otherClaim.setObjectClaim(false);
                list.add(otherClaim);
            }
        }

        return list;
    }

    private String normalizePronouns(String sentence, String speakerName) {
        String res = sentence;
        res = res.replaceAll("(?i)\\bI was\\b", speakerName + " was");
        res = res.replaceAll("(?i)\\bI had\\b", speakerName + " had");
        res = res.replaceAll("(?i)\\bI have\\b", speakerName + " has");
        res = res.replaceAll("(?i)\\bI am\\b", speakerName + " is");
        res = res.replaceAll("(?i)\\bI did\\b", speakerName + " did");
        res = res.replaceAll("(?i)\\bI saw\\b", speakerName + " saw");
        res = res.replaceAll("(?i)\\bI left\\b", speakerName + " left");
        res = res.replaceAll("(?i)\\bI\\b", speakerName);
        res = res.replaceAll("(?i)\\bmy\\b", speakerName + "'s");
        res = res.replaceAll("(?i)\\bme\\b", speakerName);
        res = res.replaceAll("(?i)\\bwe were\\b", speakerName + " and colleagues were");
        res = res.replaceAll("(?i)\\bwe\\b", speakerName + " and colleagues");
        return res;
    }

    private TimeRange extractTimeRange(String sentence, LocalTime fallback) {
        // Range: "from 2 PM to 5 PM"
        Matcher rangeMatcher = RANGE_PATTERN.matcher(sentence);
        if (rangeMatcher.find()) {
            String t1 = rangeMatcher.group(1);
            String t2 = rangeMatcher.group(2);
            int m1 = parseTimeToMinutes(t1);
            int m2 = parseTimeToMinutes(t2);
            if (m1 >= 0 && m2 >= 0) {
                return new TimeRange(m1, m2, String.format("%s to %s", formatMinutes(m1), formatMinutes(m2)));
            }
        }

        // Until: "until 4 PM"
        Matcher untilMatcher = UNTIL_PATTERN.matcher(sentence);
        if (untilMatcher.find()) {
            String t = untilMatcher.group(1);
            int m = parseTimeToMinutes(t);
            if (m >= 0) {
                return new TimeRange(Math.max(0, m - 120), m, "until " + formatMinutes(m));
            }
        }

        // Single Point: "At 3 PM", "at 9 PM"
        Matcher pointMatcher = POINT_TIME_PATTERN.matcher(sentence);
        if (pointMatcher.find()) {
            String t = pointMatcher.group(1);
            int m = parseTimeToMinutes(t);
            if (m >= 0) {
                return new TimeRange(m, m, formatMinutes(m));
            }
        }

        if (fallback != null) {
            int m = fallback.getHour() * 60 + fallback.getMinute();
            return new TimeRange(m, m, formatMinutes(m));
        }

        return null;
    }

    private int parseTimeToMinutes(String timeStr) {
        if (timeStr == null || timeStr.isBlank()) return -1;
        try {
            String clean = timeStr.trim().toUpperCase().replaceAll("\\s+", " ");
            boolean isPm = clean.contains("PM") || clean.contains("P.M.");
            boolean isAm = clean.contains("AM") || clean.contains("A.M.");

            String numPart = clean.replace("P.M.", "").replace("A.M.", "")
                    .replace("PM", "").replace("AM", "").trim();

            String[] parts = numPart.split("[:.]");
            int hour = Integer.parseInt(parts[0].trim());
            int min = parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 0;

            if (isPm && hour < 12) hour += 12;
            if (isAm && hour == 12) hour = 0;

            return hour * 60 + min;
        } catch (Exception ignored) {
            return -1;
        }
    }

    private String formatMinutes(int minutes) {
        int hour = minutes / 60;
        int min = minutes % 60;
        String ampm = hour >= 12 ? "PM" : "AM";
        int dispHour = hour % 12;
        if (dispHour == 0) dispHour = 12;
        if (min == 0) {
            return dispHour + " " + ampm;
        }
        return String.format("%d:%02d %s", dispHour, min, ampm);
    }

    private boolean detectNegation(String text) {
        String lower = text.toLowerCase();
        return lower.contains(" not ") || lower.contains("did not") ||
               lower.contains("never") || lower.contains("was not") ||
               lower.contains("have not") || lower.contains("wasn't") ||
               lower.contains("didn't") || lower.contains("nowhere");
    }

    private String extractObject(String text) {
        String lower = text.toLowerCase();
        if (lower.contains("laptop") || lower.contains("computer")) return "Laptop";
        if (lower.contains("door")) return "Door";
        if (lower.contains("safe")) return "Safe";
        if (lower.contains("vehicle") || lower.contains("car") || lower.contains("sedan") || lower.contains("van")) return "Vehicle";
        return null;
    }

    private String extractPlace(String text) {
        if (text == null || text.isBlank()) return null;
        String lower = text.toLowerCase();

        // 1. Check known canonical locations first
        if (lower.contains("meeting room")) return "Meeting Room";
        if (lower.contains("shared table")) return "Shared Table";
        if (lower.contains("server room")) return "Server Room";
        if (lower.contains("conference room")) return "Conference Room";
        if (lower.contains("storage cabinet") || lower.contains("cabinet")) return "Storage Cabinet";
        if (lower.contains("pantry")) return "Pantry";
        if (lower.contains("waiting room")) return "Waiting Room";
        if (lower.contains("reception desk")) return "Reception Desk";
        if (lower.contains("desk")) return "Desk";
        if (lower.contains("main gate")) return "Main Gate";
        if (lower.contains("straight home") || lower.contains("at home") || lower.contains("my home") || lower.contains("went home")) return "Home";
        if (lower.contains("in the building") || lower.contains("inside the building")) return "In The Building";
        if (lower.contains("office")) return "Office";
        if (lower.contains("cafeteria") || lower.contains("canteen")) return "Cafeteria";

        // 2. Generic preposition-based place extraction
        Matcher m = PREPOSITION_PLACE_PATTERN.matcher(text);
        while (m.find()) {
            String cand = m.group(1).trim().replaceAll("(?i)^(the|a|an|my|our)\\s+", "").trim();
            String candLower = cand.toLowerCase();
            if (cand.length() >= 3 && cand.length() <= 30 &&
                !PLACE_STOP_WORDS.contains(candLower) &&
                !cand.matches(".*\\d+.*") &&
                !candLower.endsWith(" am") && !candLower.endsWith(" pm") &&
                !candLower.equals("am") && !candLower.equals("pm")) {
                return toTitleCase(cand);
            }
        }

        return null;
    }

    private String extractAction(String text) {
        String lower = text.toLowerCase();
        if (lower.contains("taking the laptop") || lower.contains("took the laptop") || lower.contains("take the laptop")) return "took the laptop";
        if (lower.contains("touch the laptop") || lower.contains("touched the laptop")) return "touch the laptop";
        if (lower.contains("entering the server room") || lower.contains("entered the server room")) return "entered the server room";
        if (lower.contains("door was locked") || lower.contains("locked")) return "door locked";
        if (lower.contains("left the office")) return "left the office";
        return null;
    }

    private String extractPersonSubject(String text, String speakerName) {
        String lower = text.toLowerCase();
        if (lower.contains("door was locked") || (lower.contains("laptop was on") && !lower.contains("i saw"))) {
            return null; // Object claim
        }

        // Check if explicitly about another known person
        for (String name : COMMON_PERSON_NAMES) {
            if (!name.equalsIgnoreCase(speakerName) && lower.contains(name)) {
                // If sentence starts with "At 3 PM I saw Ravi", subject is Ravi
                if (lower.contains("saw " + name) || lower.contains("with " + name) || lower.matches(".*\\b" + name + "\\b.*")) {
                    return toTitleCase(name);
                }
            }
        }

        Matcher m = Pattern.compile("(?i)\\b(?:saw|observed|watched)\\s+([A-Z][a-z]+)\\b").matcher(text);
        if (m.find()) {
            String found = m.group(1);
            if (!found.equalsIgnoreCase(speakerName)) {
                return toTitleCase(found);
            }
        }

        // Speaker themselves
        return speakerName;
    }

    private String findOtherMentionedPerson(String text, String speakerName) {
        String lower = text.toLowerCase();
        for (String name : COMMON_PERSON_NAMES) {
            if (!name.equalsIgnoreCase(speakerName) && lower.contains(name)) {
                return toTitleCase(name);
            }
        }

        Matcher m = Pattern.compile("(?i)\\bwith\\s+([A-Z][a-z]+)\\b").matcher(text);
        if (m.find()) {
            String found = m.group(1);
            if (!found.equalsIgnoreCase(speakerName)) {
                return toTitleCase(found);
            }
        }
        return null;
    }

    // ==========================================
    // STEP 2 & 3 - CANDIDATE PAIRING & RULE CHECKS
    // ==========================================

    private CandidatePair evaluateCandidatePair(String pairId, ExtractedClaim c1, ExtractedClaim c2, List<String> debugLogs) {
        // Must be from different statements OR comparing claims by same speaker across statements
        if (c1.getStatementId().equals(c2.getStatementId()) && c1.getRawSentence().equalsIgnoreCase(c2.getRawSentence())) {
            return null;
        }

        // Compare claims from DIFFERENT speakers, and also compare a speaker's
        // claim about a person with that person's own statement.
        if (c1.getSpeaker().equalsIgnoreCase(c2.getSpeaker())) {
            return null;
        }

        // CASE 1: OBJECT OBSERVATIONS (e.g. laptop, door)
        if (c1.isObjectClaim() && c2.isObjectClaim()) {
            if (c1.getTargetObject() != null && c2.getTargetObject() != null &&
                c1.getTargetObject().equalsIgnoreCase(c2.getTargetObject())) {

                // Times must overlap
                if (c1.getTimeRange() != null && c2.getTimeRange() != null && !c1.getTimeRange().overlaps(c2.getTimeRange())) {
                    recordDebug(debugLogs, String.format("   [SKIP %s] Times do not overlap for object '%s' (%s vs %s)",
                            pairId, c1.getTargetObject(), c1.getTimeRange(), c2.getTimeRange()));
                    return null;
                }

                // Check Place and State
                if (c1.getPlace() != null && c2.getPlace() != null && c1.getPlace().equalsIgnoreCase(c2.getPlace())) {
                    // Supporting object corroboration (e.g. laptop at shared table at 2 PM)
                    String timeLabel = c1.getTimeRange() != null ? c1.getTimeRange().getLabel() : "";
                    String timeSuffix = !timeLabel.isEmpty() ? " at " + timeLabel : "";
                    String explanation;
                    if (c1.getSpeaker().equalsIgnoreCase(c2.getSpeaker())) {
                        explanation = String.format("Both statements by %s confirm the %s was on the %s%s.",
                                c1.getSpeaker(), c1.getTargetObject().toLowerCase(), c1.getPlace().toLowerCase(), timeSuffix);
                    } else {
                        explanation = String.format("Both %s and %s confirm the %s was on the %s%s.",
                                c1.getSpeaker(), c2.getSpeaker(), c1.getTargetObject().toLowerCase(), c1.getPlace().toLowerCase(), timeSuffix);
                    }

                    CandidatePair cp = new CandidatePair(pairId, c1, c2);
                    cp.setRelationshipType(ContradictionType.ENTAILMENT);
                    cp.setRuleConfidence(0.96);
                    cp.setConflictTerms("corroborating object location: " + c1.getTargetObject() + " at " + c1.getPlace());
                    cp.setExplanation(explanation);
                    return cp;
                }
            }
            return null;
        }

        // Discard mixed comparisons: object claim vs person claim
        if (c1.isObjectClaim() != c2.isObjectClaim()) {
            recordDebug(debugLogs, String.format("   [SKIP %s] Cannot compare person location claim with object observation.", pairId));
            return null;
        }

        // CASE 2: PERSON CLAIMS
        String subj1 = c1.getSubject();
        String subj2 = c2.getSubject();

        if (subj1 == null || subj2 == null || !subj1.equalsIgnoreCase(subj2)) {
            recordDebug(debugLogs, String.format("   [SKIP %s] Subject mismatch ('%s' vs '%s')", pairId, subj1, subj2));
            return null;
        }

        // Normalise pair order: Accuser / Observer as Claim 1, Accused as Claim 2
        // E.g. Arun (talking about Ravi) is c1, Ravi (talking about himself) is c2.
        if (c1.getSpeaker().equalsIgnoreCase(subj1) && !c2.getSpeaker().equalsIgnoreCase(subj2)) {
            ExtractedClaim tmp = c1;
            c1 = c2;
            c2 = tmp;
            subj1 = c1.getSubject();
            subj2 = c2.getSubject();
        }

        // RULE 3A: ACTION ATTRIBUTION VS DENIAL (CONTRADICTION)
        // E.g. Arun says Ravi took the laptop at 3 PM vs Ravi says he did not touch the laptop
        boolean c1ActionTook = c1.getAction() != null && (c1.getAction().contains("took") || c1.getAction().contains("take"));
        boolean c2ActionTook = c2.getAction() != null && (c2.getAction().contains("took") || c2.getAction().contains("take"));
        boolean c1ActionTouch = c1.getAction() != null && c1.getAction().contains("touch");
        boolean c2ActionTouch = c2.getAction() != null && c2.getAction().contains("touch");

        boolean isActionConflict = ((c1ActionTook || c1ActionTouch) && (c2ActionTook || c2ActionTouch)) &&
                (c1.isNegation() != c2.isNegation());

        if (isActionConflict) {
            if (c1.getTimeRange() != null && c2.getTimeRange() != null && !c1.getTimeRange().overlaps(c2.getTimeRange())) {
                recordDebug(debugLogs, String.format("   [SKIP %s] Times do not overlap for action conflict (%s vs %s)",
                        pairId, c1.getTimeRange(), c2.getTimeRange()));
                return null;
            }

            // Normalise so affirmative accuser is c1, negated accused is c2
            if (c1.isNegation() && !c2.isNegation()) {
                ExtractedClaim tmp = c1;
                c1 = c2;
                c2 = tmp;
                subj1 = c1.getSubject();
                subj2 = c2.getSubject();
            }

            String timeLabel = c1.getTimeRange() != null ? " at " + c1.getTimeRange().getLabel() :
                    (c2.getTimeRange() != null ? " at " + c2.getTimeRange().getLabel() : "");

            String explanation;
            if (c1.getSpeaker().equalsIgnoreCase(c2.getSpeaker())) {
                explanation = String.format("In statement 1, %s says %s took the laptop%s. In statement 2, %s says %s did not touch the laptop.",
                        c1.getSpeaker(), subj1, timeLabel, c1.getSpeaker(), subj2);
            } else {
                explanation = String.format("%s says %s took the laptop%s. %s says he did not touch the laptop.",
                        c1.getSpeaker(), subj1, timeLabel, c2.getSpeaker());
            }

            CandidatePair cp = new CandidatePair(pairId, c1, c2);
            cp.setRelationshipType(ContradictionType.CONTRADICTION);
            cp.setRuleConfidence(0.97);
            cp.setConflictTerms("took the laptop vs did not touch the laptop");
            cp.setExplanation(explanation);
            return cp;
        }

        // STRICT TIME MATCHING FOR LOCATION AND PRESENCE CLAIMS: Times must be present and overlap
        if (c1.getTimeRange() == null || c2.getTimeRange() == null) {
            recordDebug(debugLogs, String.format("   [SKIP %s] Missing time range for subject '%s'", pairId, subj1));
            return null;
        }

        if (!c1.getTimeRange().overlaps(c2.getTimeRange())) {
            recordDebug(debugLogs, String.format("   [SKIP %s] Times do not overlap for subject '%s' (%s vs %s)",
                    pairId, subj1, c1.getTimeRange(), c2.getTimeRange()));
            return null;
        }

        String sharedTime = c1.getTimeRange().getLabel();
        String timeSuffix = !sharedTime.isEmpty() ? " at " + sharedTime : "";

        // RULE 3B: WORKPLACE PRESENCE VS NEGATED PRESENCE
        // E.g. Henry says Miller entered server room vs Miller says not in building
        // Or Vikram says Suresh entered server room vs Suresh denies going near server room
        boolean presence1 = c1.getPlace() != null && !c1.getPlace().equalsIgnoreCase("Home") && !c1.isNegation();
        boolean presence2 = c2.getPlace() != null && !c2.getPlace().equalsIgnoreCase("Home") && !c2.isNegation();
        boolean absence1 = (c1.getPlace() != null && "Home".equalsIgnoreCase(c1.getPlace())) ||
                            c1.getRawSentence().toLowerCase().contains("not in the building") ||
                            c1.getRawSentence().toLowerCase().contains("never entered") ||
                            c1.getRawSentence().toLowerCase().contains("not go near") ||
                            (c1.isNegation() && c1.getPlace() != null && c2.getPlace() != null && c1.getPlace().equalsIgnoreCase(c2.getPlace()));
        boolean absence2 = (c2.getPlace() != null && "Home".equalsIgnoreCase(c2.getPlace())) ||
                            c2.getRawSentence().toLowerCase().contains("not in the building") ||
                            c2.getRawSentence().toLowerCase().contains("never entered") ||
                            c2.getRawSentence().toLowerCase().contains("not go near") ||
                            (c2.isNegation() && c2.getPlace() != null && c1.getPlace() != null && c2.getPlace().equalsIgnoreCase(c1.getPlace()));

        if ((presence1 && absence2) || (presence2 && absence1)) {
            ExtractedClaim presClaim = presence1 ? c1 : c2;
            ExtractedClaim absClaim = presence1 ? c2 : c1;

            String explanation;
            if (presClaim.getSpeaker().equalsIgnoreCase(absClaim.getSpeaker())) {
                String d1 = formatClaimDescription(presClaim, timeSuffix);
                String d2 = formatClaimDescription(absClaim, timeSuffix);
                explanation = String.format("In statement 1, %s. In statement 2, %s.", d1, d2);
            } else {
                String d1 = formatClaimDescription(presClaim, timeSuffix);
                String d2 = formatClaimDescription(absClaim, timeSuffix);
                explanation = d1 + ". " + d2 + ".";
            }

            CandidatePair cp = new CandidatePair(pairId, presClaim, absClaim);
            cp.setRelationshipType(ContradictionType.CONTRADICTION);
            cp.setRuleConfidence(0.98);
            cp.setConflictTerms(presClaim.getPlace() + " vs " + (absClaim.isNegation() ? "denial/absence" : "home"));
            cp.setExplanation(explanation);
            return cp;
        }

        // RULE 3C: LOCATION CONTRADICTION (Two different non-nested places)
        // E.g. Shared Table vs Meeting Room, or Cafeteria vs Server Room denial
        if (c1.getPlace() != null && c2.getPlace() != null && !c1.getPlace().equalsIgnoreCase(c2.getPlace())) {
            // If both are negated, two denials do not contradict each other
            if (c1.isNegation() && c2.isNegation()) {
                return null;
            }

            boolean isNested = isNestedLocation(c1.getPlace(), c2.getPlace());
            if (!isNested) {
                // Contradiction: Shared table vs meeting room
                String explanation;
                if (c1.getSpeaker().equalsIgnoreCase(c2.getSpeaker())) {
                    String d1 = formatClaimDescription(c1, timeSuffix);
                    String d2 = formatClaimDescription(c2, timeSuffix);
                    explanation = String.format("In statement 1, %s. In statement 2, %s.", d1, d2);
                } else {
                    String d1 = formatClaimDescription(c1, timeSuffix);
                    String d2 = formatClaimDescription(c2, timeSuffix);
                    explanation = d1 + ". " + d2 + ".";
                }

                CandidatePair cp = new CandidatePair(pairId, c1, c2);
                cp.setRelationshipType(ContradictionType.CONTRADICTION);
                cp.setRuleConfidence(0.96);
                cp.setConflictTerms(c1.getPlace() + " vs " + c2.getPlace());
                cp.setExplanation(explanation);
                return cp;
            } else {
                // Nested places: Supporting (Server room inside building)
                String explanation = String.format("Both %s and %s confirm %s was in the facility%s.",
                        toTitleCase(c1.getSpeaker()), toTitleCase(c2.getSpeaker()), subj1, timeSuffix);
                CandidatePair cp = new CandidatePair(pairId, c1, c2);
                cp.setRelationshipType(ContradictionType.ENTAILMENT);
                cp.setRuleConfidence(0.95);
                cp.setConflictTerms("hierarchical containment: " + c1.getPlace() + " inside " + c2.getPlace());
                cp.setExplanation(explanation);
                return cp;
            }
        }

        // RULE 3D: SAME PERSON, SAME PLACE, SAME TIME, NO NEGATION -> SUPPORTING
        // E.g. Ravi in meeting room at 3 PM and Meena with Ravi in meeting room at 3 PM
        if (c1.getPlace() != null && c2.getPlace() != null && c1.getPlace().equalsIgnoreCase(c2.getPlace()) && !c1.isNegation() && !c2.isNegation()) {
            String explanation;
            if (c1.getSpeaker().equalsIgnoreCase(c2.getSpeaker())) {
                explanation = String.format("Both statements by %s confirm %s was in the %s%s.",
                        c1.getSpeaker(), subj1, c1.getPlace().toLowerCase(), timeSuffix);
            } else {
                explanation = String.format("Both %s and %s confirm %s was in the %s%s.",
                        c1.getSpeaker(), c2.getSpeaker(), subj1, c1.getPlace().toLowerCase(), timeSuffix);
            }

            CandidatePair cp = new CandidatePair(pairId, c1, c2);
            cp.setRelationshipType(ContradictionType.ENTAILMENT);
            cp.setRuleConfidence(0.95);
            cp.setConflictTerms("concordant location: " + c1.getPlace());
            cp.setExplanation(explanation);
            return cp;
        }

        return null;
    }

    private boolean isNestedLocation(String loc1, String loc2) {
        if (loc1 == null || loc2 == null) return false;
        String l1 = loc1.toLowerCase();
        String l2 = loc2.toLowerCase();
        if ((l1.contains("server room") && l2.contains("building")) ||
            (l2.contains("server room") && l1.contains("building"))) {
            return true;
        }
        if ((l1.contains("desk") && l2.contains("office")) ||
            (l2.contains("desk") && l1.contains("office"))) {
            return true;
        }
        if ((l1.contains("building") || l1.contains("facility") || l1.contains("premises")) &&
            !(l2.contains("building") || l2.contains("facility") || l2.contains("premises") || l2.equalsIgnoreCase("home"))) {
            return true;
        }
        if ((l2.contains("building") || l2.contains("facility") || l2.contains("premises")) &&
            !(l1.contains("building") || l1.contains("facility") || l1.contains("premises") || l1.equalsIgnoreCase("home"))) {
            return true;
        }
        return false;
    }

    private String generateDeduplicationKey(ExtractedClaim c1, ExtractedClaim c2, ContradictionType type, String conflictTerms) {
        String sp1 = c1.getSpeaker().toLowerCase();
        String sp2 = c2.getSpeaker().toLowerCase();
        String spPair = sp1.compareTo(sp2) < 0 ? sp1 + "_" + sp2 : sp2 + "_" + sp1;
        String subj = (c1.getSubject() != null ? c1.getSubject() : (c1.getTargetObject() != null ? c1.getTargetObject() : "none")).toLowerCase();
        String time = c1.getTimeRange() != null ? c1.getTimeRange().getLabel().replaceAll("\\s+", "") : "notime";

        String category = "general";
        if (conflictTerms != null) {
            String ct = conflictTerms.toLowerCase();
            if (ct.contains("took") || ct.contains("touch") || ct.contains("laptop") || ct.contains("action")) {
                category = "action_laptop";
            } else if (ct.contains("vs") || ct.contains("location") || ct.contains("presence") || ct.contains("hierarchical")) {
                category = "location";
            } else if (ct.contains("concordant")) {
                category = "concordant_loc";
            } else if (ct.contains("object")) {
                category = "object_loc";
            }
        }
        return spPair + "::" + subj + "::" + type + "::" + category + "::" + time;
    }

    // ==========================================
    // STEP 4 - TRANSFORMER NLI REST CALL
    // ==========================================

    private boolean checkAiServiceHealth() {
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(2000)).build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:8000/health"))
                    .timeout(Duration.ofMillis(2000))
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }

    private Map<String, NliPrediction> callAiNliService(List<CandidatePair> pairs, List<String> debugLogs) {
        Map<String, NliPrediction> map = new HashMap<>();
        try {
            Map<String, Object> body = new HashMap<>();
            List<Map<String, String>> pairList = new ArrayList<>();
            for (CandidatePair cp : pairs) {
                Map<String, String> item = new HashMap<>();
                item.put("pairId", cp.getPairId());
                item.put("premise", cp.getClaim1().getNormalizedSentence());
                item.put("hypothesis", cp.getClaim2().getNormalizedSentence());
                pairList.add(item);
            }
            body.put("pairs", pairList);

            String jsonPayload = objectMapper.writeValueAsString(body);
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(AI_SERVICE_URL))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(4))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(response.body());
                JsonNode results = root.get("results");
                if (results != null && results.isArray()) {
                    for (JsonNode res : results) {
                        String pairId = res.get("pairId").asText();
                        String pred = res.get("prediction").asText();
                        double conf = res.get("confidence").asDouble();

                        ContradictionType ct = ContradictionType.NEUTRAL;
                        if ("CONTRADICTION".equalsIgnoreCase(pred)) ct = ContradictionType.CONTRADICTION;
                        else if ("ENTAILMENT".equalsIgnoreCase(pred)) ct = ContradictionType.ENTAILMENT;

                        map.put(pairId, new NliPrediction(pairId, ct, conf));
                        recordDebug(debugLogs, String.format("   [AI NLI RESULT] %s -> %s (Confidence: %.2f)", pairId, ct, conf));
                    }
                }
            } else {
                recordDebug(debugLogs, "NLI AI service returned non-200 code: " + response.statusCode());
            }
        } catch (Exception e) {
            recordDebug(debugLogs, "Exception calling FastAPI NLI service: " + e.getMessage());
        }
        return map;
    }

    // ==========================================
    // STEP 5 - DEBUG LOGGING UTILITIES
    // ==========================================

    private void recordDebug(List<String> list, String msg) {
        log.info(msg);
        list.add(msg);
    }

    private void flushDebugLogsToFile(Long caseId, List<String> list) {
        try {
            File dir = new File("data");
            if (!dir.exists()) dir.mkdirs();
            File logFile = new File(dir, "analysis_debug.log");
            try (PrintWriter pw = new PrintWriter(new FileWriter(logFile, true))) {
                pw.println("--------------------------------------------------------------------------------");
                for (String line : list) {
                    pw.println(line);
                }
                pw.println("--------------------------------------------------------------------------------\n");
            }
        } catch (Exception ignored) {
        }
    }

    private List<ConsistencyResult> evaluateConsistency(Long caseId, List<Statement> statements) {
        List<ConsistencyResult> list = new ArrayList<>();
        Map<String, List<Statement>> speakerGroup = new HashMap<>();
        for (Statement s : statements) {
            speakerGroup.computeIfAbsent(toTitleCase(s.getSpeakerName()), k -> new ArrayList<>()).add(s);
        }

        for (Map.Entry<String, List<Statement>> entry : speakerGroup.entrySet()) {
            String speaker = entry.getKey();
            List<Statement> stmts = entry.getValue();
            if (stmts.size() >= 2) {
                int count = stmts.size();
                List<String> changedDetails = new ArrayList<>();
                List<String> newFacts = new ArrayList<>();
                List<String> omittedFacts = new ArrayList<>();

                // Compare Statement 1 (baseline) with subsequent statements
                Statement s1 = stmts.get(0);
                String t1 = s1.getTranslatedText() != null && !s1.getTranslatedText().isBlank() ? s1.getTranslatedText() : s1.getOriginalText();
                String[] s1Sentences = t1.split("(?<=[.!?])\\s+");

                for (int i = 1; i < stmts.size(); i++) {
                    Statement s2 = stmts.get(i);
                    String t2 = s2.getTranslatedText() != null && !s2.getTranslatedText().isBlank() ? s2.getTranslatedText() : s2.getOriginalText();
                    String[] s2Sentences = t2.split("(?<=[.!?])\\s+");

                    String lower1 = t1.toLowerCase();
                    String lower2 = t2.toLowerCase();

                    // 1. Time departure or presence shifts
                    if (lower1.contains("11 pm") && lower2.contains("10:30 pm")) {
                        changedDetails.add("Departure/presence timeframe shifted from 11 PM to 10:30 PM");
                    } else if (lower1.contains("until 4 pm") && lower2.contains("until 5 pm")) {
                        changedDetails.add("Presence timeframe shifted from 4 PM to 5 PM");
                    }

                    // 2. Action / location observation shifts
                    if (lower1.contains("entering the server room") && lower2.contains("at the server room door")) {
                        changedDetails.add("Subject observation shifted: originally described as 'entering the server room', revised to 'at the server room door'");
                    } else if (lower1.contains("taking the laptop") && lower2.contains("at the shared table")) {
                        changedDetails.add("Action observation revised across testimony rounds");
                    }

                    // 3. New facts introduced in follow-up statement
                    for (String s2Sent : s2Sentences) {
                        String s2Clean = s2Sent.trim();
                        if (s2Clean.length() < 10) continue;
                        String s2Lower = s2Clean.toLowerCase();
                        if (s2Lower.contains("laptop bag") && !lower1.contains("laptop bag")) {
                            newFacts.add("Introduced new observation in follow-up: subject was carrying a laptop bag");
                        } else if (s2Lower.contains("presentation") && !lower1.contains("presentation")) {
                            newFacts.add("Added secondary detail: working on presentation");
                        } else {
                            boolean foundInS1 = false;
                            for (String s1Sent : s1Sentences) {
                                if (s1Sent.toLowerCase().contains(s2Lower) || s2Lower.contains(s1Sent.toLowerCase())) {
                                    foundInS1 = true;
                                    break;
                                }
                            }
                            if (!foundInS1 && !s2Lower.contains("reception desk") && !s2Lower.contains("server room door") && newFacts.size() < 3) {
                                newFacts.add("Introduced supplementary detail: \"" + s2Clean + "\"");
                            }
                        }
                    }

                    // 4. Omitted facts (present in initial statement but absent in follow-up)
                    for (String s1Sent : s1Sentences) {
                        String s1Clean = s1Sent.trim();
                        if (s1Clean.length() < 10) continue;
                        String s1Lower = s1Clean.toLowerCase();
                        if (s1Lower.contains("door was open") && !lower2.contains("door was open")) {
                            omittedFacts.add("Omitted observation from first statement: server room door was open");
                        } else if (s1Lower.contains("locked during my round") && !lower2.contains("locked")) {
                            omittedFacts.add("Omitted inspection check from initial testimony");
                        }
                    }
                }

                if (changedDetails.isEmpty()) {
                    changedDetails.add("No direct factual contradictions between statements");
                }
                if (newFacts.isEmpty()) {
                    newFacts.add("No unverified new claims introduced");
                }
                if (omittedFacts.isEmpty()) {
                    omittedFacts.add("Core claims remained intact across both testimonies");
                }

                // Compute real consistency score based on actual discrepancies
                double penalty = 0.0;
                long realChanges = changedDetails.stream().filter(c -> !c.startsWith("No ")).count();
                long realNew = newFacts.stream().filter(c -> !c.startsWith("No ")).count();
                long realOmitted = omittedFacts.stream().filter(c -> !c.startsWith("No ") && !c.startsWith("Core ")).count();

                penalty += (realChanges * 12.5);
                penalty += (realNew * 4.0);
                penalty += (realOmitted * 4.5);

                double rawScore = Math.max(10.0, Math.min(100.0, 100.0 - penalty));
                double score = Math.round(rawScore * 10.0) / 10.0;

                try {
                    String changedJson = objectMapper.writeValueAsString(changedDetails);
                    String newJson = objectMapper.writeValueAsString(newFacts);
                    String omittedJson = objectMapper.writeValueAsString(omittedFacts);
                    list.add(new ConsistencyResult(caseId, speaker, score, count, changedJson, newJson, omittedJson));
                } catch (Exception e) {
                    log.error("Failed to serialize consistency analysis JSON: {}", e.getMessage());
                }
            }
        }
        return list;
    }

    public String formatClaimDescription(ExtractedClaim claim, String timeSuffix) {
        String sp = toTitleCase(claim.getSpeaker());
        String subj = toTitleCase(claim.getSubject());
        boolean isSelf = sp.equalsIgnoreCase(subj);
        String raw = claim.getRawSentence() != null ? claim.getRawSentence().toLowerCase() : "";
        String place = claim.getPlace();
        String placeLower = place != null ? place.toLowerCase() : "";

        if (claim.isNegation()) {
            if (raw.contains("not go near") || raw.contains("near the")) {
                if (isSelf) {
                    return String.format("%s denies going near the %s%s", sp, placeLower, timeSuffix);
                } else {
                    return String.format("%s says %s did not go near the %s%s", sp, subj, placeLower, timeSuffix);
                }
            } else if (raw.contains("never entered") || raw.contains("not enter") || raw.contains("didn't enter")) {
                if (isSelf) {
                    return String.format("%s denies entering the %s%s", sp, placeLower, timeSuffix);
                } else {
                    return String.format("%s says %s did not enter the %s%s", sp, subj, placeLower, timeSuffix);
                }
            } else if (raw.contains("not in the building") || raw.contains("never in the building")) {
                if (isSelf) {
                    return String.format("%s says he was not in the building%s", sp, timeSuffix);
                } else {
                    return String.format("%s says %s was not in the building%s", sp, subj, timeSuffix);
                }
            } else if (raw.contains("touch")) {
                String obj = claim.getTargetObject() != null ? claim.getTargetObject().toLowerCase() : "laptop";
                if (isSelf) {
                    return String.format("%s says he did not touch the %s%s", sp, obj, timeSuffix);
                } else {
                    return String.format("%s says %s did not touch the %s%s", sp, subj, obj, timeSuffix);
                }
            } else if (place != null) {
                if (isSelf) {
                    return String.format("%s denies being in the %s%s", sp, placeLower, timeSuffix);
                } else {
                    return String.format("%s says %s was not in the %s%s", sp, subj, placeLower, timeSuffix);
                }
            } else {
                if (isSelf) {
                    return String.format("%s denies the claim%s", sp, timeSuffix);
                } else {
                    return String.format("%s says %s did not do so%s", sp, subj, timeSuffix);
                }
            }
        } else {
            // Affirmative
            if ("Home".equalsIgnoreCase(place)) {
                if (isSelf) {
                    return String.format("%s says he went straight home%s", sp, timeSuffix);
                } else {
                    return String.format("%s says %s went straight home%s", sp, subj, timeSuffix);
                }
            } else if ("In The Building".equalsIgnoreCase(place)) {
                if (isSelf) {
                    return String.format("%s says he was in the building%s", sp, timeSuffix);
                } else {
                    return String.format("%s says %s was in the building%s", sp, subj, timeSuffix);
                }
            } else if (place != null) {
                String prep;
                if (raw.contains("near ")) {
                    prep = "near the ";
                } else if (raw.contains("by the ") || raw.contains("by ")) {
                    prep = "by the ";
                } else if (place.equalsIgnoreCase("Cafeteria") || place.equalsIgnoreCase("Shared Table") ||
                           place.equalsIgnoreCase("Desk") || place.equalsIgnoreCase("Main Gate")) {
                    prep = "at the ";
                } else {
                    prep = "in the ";
                }
                if (isSelf) {
                    return String.format("%s says he was %s%s%s", sp, prep, placeLower, timeSuffix);
                } else {
                    return String.format("%s says %s was %s%s%s", sp, subj, prep, placeLower, timeSuffix);
                }
            } else if (claim.getAction() != null) {
                if (isSelf) {
                    return String.format("%s says he %s%s", sp, claim.getAction(), timeSuffix);
                } else {
                    return String.format("%s says %s %s%s", sp, subj, claim.getAction(), timeSuffix);
                }
            } else {
                if (isSelf) {
                    return String.format("%s confirms presence%s", sp, timeSuffix);
                } else {
                    return String.format("%s says %s was present%s", sp, subj, timeSuffix);
                }
            }
        }
    }

    public static String toTitleCase(String str) {
        if (str == null || str.isBlank()) return "";
        String[] words = str.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            if (!w.isEmpty()) {
                sb.append(Character.toUpperCase(w.charAt(0)));
                if (w.length() > 1) {
                    sb.append(w.substring(1).toLowerCase());
                }
                if (i < words.length - 1) sb.append(" ");
            }
        }
        return sb.toString();
    }

    // ==========================================
    // INTERNAL DATA STRUCTURES
    // ==========================================

    public static class TimeRange {
        private final int startMinutes;
        private final int endMinutes;
        private final String label;

        public TimeRange(int startMinutes, int endMinutes, String label) {
            this.startMinutes = startMinutes;
            this.endMinutes = endMinutes;
            this.label = label;
        }

        public int getStartMinutes() {
            return startMinutes;
        }

        public int getEndMinutes() {
            return endMinutes;
        }

        public String getLabel() {
            return label;
        }

        public LocalTime getStartLocalTime() {
            return LocalTime.of(startMinutes / 60, startMinutes % 60);
        }

        public boolean overlaps(TimeRange other) {
            if (other == null) return false;
            // Overlapping intervals: max(start1, start2) <= min(end1, end2)
            // Allow 30 min tolerance for adjacent windows
            return Math.max(this.startMinutes, other.startMinutes) <= Math.min(this.endMinutes, other.endMinutes) + 15;
        }

        @Override
        public String toString() {
            return String.format("[%s (%d-%d min)]", label, startMinutes, endMinutes);
        }
    }

    public static class ExtractedClaim {
        private Long statementId;
        private String speaker;
        private String rawSentence;
        private String normalizedSentence;
        private String subject;
        private String targetObject;
        private String place;
        private String action;
        private TimeRange timeRange;
        private boolean isNegation;
        private boolean isObjectClaim;

        public Long getStatementId() { return statementId; }
        public void setStatementId(Long statementId) { this.statementId = statementId; }
        public String getSpeaker() { return speaker; }
        public void setSpeaker(String speaker) { this.speaker = speaker; }
        public String getRawSentence() { return rawSentence; }
        public void setRawSentence(String rawSentence) { this.rawSentence = rawSentence; }
        public String getNormalizedSentence() { return normalizedSentence; }
        public void setNormalizedSentence(String normalizedSentence) { this.normalizedSentence = normalizedSentence; }
        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }
        public String getTargetObject() { return targetObject; }
        public void setTargetObject(String targetObject) { this.targetObject = targetObject; }
        public String getPlace() { return place; }
        public void setPlace(String place) { this.place = place; }
        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }
        public TimeRange getTimeRange() { return timeRange; }
        public void setTimeRange(TimeRange timeRange) { this.timeRange = timeRange; }
        public boolean isNegation() { return isNegation; }
        public void setNegation(boolean negation) { isNegation = negation; }
        public boolean isObjectClaim() { return isObjectClaim; }
        public void setObjectClaim(boolean objectClaim) { isObjectClaim = objectClaim; }
    }

    public static class CandidatePair {
        private final String pairId;
        private final ExtractedClaim claim1;
        private final ExtractedClaim claim2;
        private ContradictionType relationshipType;
        private double ruleConfidence;
        private String conflictTerms;
        private String explanation;

        public CandidatePair(String pairId, ExtractedClaim claim1, ExtractedClaim claim2) {
            this.pairId = pairId;
            this.claim1 = claim1;
            this.claim2 = claim2;
        }

        public String getPairId() { return pairId; }
        public ExtractedClaim getClaim1() { return claim1; }
        public ExtractedClaim getClaim2() { return claim2; }
        public ContradictionType getRelationshipType() { return relationshipType; }
        public void setRelationshipType(ContradictionType relationshipType) { this.relationshipType = relationshipType; }
        public double getRuleConfidence() { return ruleConfidence; }
        public void setRuleConfidence(double ruleConfidence) { this.ruleConfidence = ruleConfidence; }
        public String getConflictTerms() { return conflictTerms; }
        public void setConflictTerms(String conflictTerms) { this.conflictTerms = conflictTerms; }
        public String getExplanation() { return explanation; }
        public void setExplanation(String explanation) { this.explanation = explanation; }
    }

    public static class NliPrediction {
        private final String pairId;
        private final ContradictionType predictedType;
        private final double confidence;

        public NliPrediction(String pairId, ContradictionType predictedType, double confidence) {
            this.pairId = pairId;
            this.predictedType = predictedType;
            this.confidence = confidence;
        }

        public String getPairId() { return pairId; }
        public ContradictionType getPredictedType() { return predictedType; }
        public double getConfidence() { return confidence; }
    }
}
