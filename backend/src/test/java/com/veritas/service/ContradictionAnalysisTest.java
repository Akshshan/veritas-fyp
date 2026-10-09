package com.veritas.service;

import com.veritas.entity.Contradiction;
import com.veritas.entity.ContradictionType;
import com.veritas.entity.SpeakerRole;
import com.veritas.entity.Statement;
import com.veritas.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class ContradictionAnalysisTest {

    private StatementRepository statementRepository;
    private ContradictionRepository contradictionRepository;
    private TimelineEventRepository timelineEventRepository;
    private ConsistencyResultRepository consistencyResultRepository;
    private AuditLogService auditLogService;
    private AnalysisService analysisService;

    @BeforeEach
    void setUp() {
        statementRepository = Mockito.mock(StatementRepository.class);
        contradictionRepository = Mockito.mock(ContradictionRepository.class);
        timelineEventRepository = Mockito.mock(TimelineEventRepository.class);
        consistencyResultRepository = Mockito.mock(ConsistencyResultRepository.class);
        auditLogService = Mockito.mock(AuditLogService.class);

        analysisService = new AnalysisService(
                statementRepository,
                contradictionRepository,
                timelineEventRepository,
                consistencyResultRepository,
                auditLogService
        );
    }

    private Statement createStatement(Long id, Long caseId, String speaker, SpeakerRole role, String text, LocalTime time) {
        Statement s = new Statement();
        s.setId(id);
        s.setCaseId(caseId);
        s.setSpeakerName(speaker);
        s.setRole(role);
        s.setStatementDate(LocalDate.of(2026, 9, 28));
        s.setStatementTime(time);
        s.setLanguage("en");
        s.setOriginalText(text);
        s.setWordCount(text.split("\\s+").length);
        return s;
    }

    @Test
    @DisplayName("Case A: Missing Laptop verification")
    void testCaseA_MissingLaptop() {
        Long caseId = 101L;

        List<Statement> statements = new ArrayList<>();

        Statement s1 = createStatement(1L, caseId, "Arun", SpeakerRole.WITNESS,
                "I was at my desk from 2 PM to 5 PM. At 3 PM I saw Ravi at the shared table taking the laptop. The laptop was on the shared table at 2 PM.",
                LocalTime.of(15, 0));
        statements.add(s1);

        Statement s2 = createStatement(2L, caseId, "Ravi", SpeakerRole.ACCUSED,
                "At 3 PM I was in the meeting room. I did not touch the laptop. I left the office at 5 PM.",
                LocalTime.of(15, 0));
        statements.add(s2);

        Statement s3 = createStatement(3L, caseId, "Meena", SpeakerRole.WITNESS,
                "At 3 PM I was in the meeting room with Ravi. The laptop was on the shared table at 2 PM.",
                LocalTime.of(15, 0));
        statements.add(s3);

        Statement s4 = createStatement(4L, caseId, "Arun", SpeakerRole.WITNESS,
                "I was at my desk until 4 PM. At 3 PM I saw Ravi at the shared table. The laptop was on the shared table at 2 PM.",
                LocalTime.of(15, 0));
        statements.add(s4);

        when(statementRepository.findByCaseIdOrderByCreatedAtAsc(eq(caseId))).thenReturn(statements);

        final List<Contradiction> savedContradictions = new ArrayList<>();
        when(contradictionRepository.saveAll(any())).thenAnswer(invocation -> {
            Iterable<Contradiction> iter = invocation.getArgument(0);
            iter.forEach(savedContradictions::add);
            return savedContradictions;
        });

        Map<String, Object> result = analysisService.runAnalysis(caseId, "investigator@gmail.com", null);

        assertNotNull(result);
        assertEquals(5, savedContradictions.size(), "Expected exactly 5 findings in Case A (3 contradictions, 2 supporting)");

        long contraCount = savedContradictions.stream()
                .filter(c -> c.getClassification() == ContradictionType.CONTRADICTION)
                .count();
        assertEquals(3, contraCount, "Expected exactly 3 unique contradictions in Case A");

        // 1. CONTRADICTION Arun vs Ravi (3 PM place: shared table vs meeting room)
        boolean hasArunRaviPlaceContra = savedContradictions.stream().anyMatch(c ->
                c.getClassification() == ContradictionType.CONTRADICTION &&
                c.getExplanation().contains("Arun") && c.getExplanation().contains("Ravi") &&
                c.getExplanation().toLowerCase().contains("shared table") &&
                c.getExplanation().toLowerCase().contains("meeting room"));
        assertTrue(hasArunRaviPlaceContra, "Expected CONTRADICTION between Arun and Ravi regarding 3 PM place");

        // 2. CONTRADICTION Arun vs Meena (3 PM place: shared table vs meeting room)
        boolean hasArunMeenaPlaceContra = savedContradictions.stream().anyMatch(c ->
                c.getClassification() == ContradictionType.CONTRADICTION &&
                c.getExplanation().contains("Arun") && c.getExplanation().contains("Meena") &&
                c.getExplanation().toLowerCase().contains("shared table") &&
                c.getExplanation().toLowerCase().contains("meeting room"));
        assertTrue(hasArunMeenaPlaceContra, "Expected CONTRADICTION between Arun and Meena regarding 3 PM place");

        // 3. CONTRADICTION Arun "took the laptop" vs Ravi "did not touch the laptop"
        boolean hasActionContra = savedContradictions.stream().anyMatch(c ->
                c.getClassification() == ContradictionType.CONTRADICTION &&
                c.getExplanation().toLowerCase().contains("laptop") &&
                (c.getExplanation().toLowerCase().contains("did not touch") || c.getExplanation().toLowerCase().contains("took")));
        assertTrue(hasActionContra, "Expected CONTRADICTION on took laptop vs did not touch laptop");

        // 4. SUPPORTING Ravi and Meena (meeting room 3 PM)
        boolean hasRaviMeenaSupport = savedContradictions.stream().anyMatch(c ->
                c.getClassification() == ContradictionType.ENTAILMENT &&
                c.getExplanation().contains("Ravi") && c.getExplanation().contains("Meena") &&
                c.getExplanation().toLowerCase().contains("meeting room"));
        assertTrue(hasRaviMeenaSupport, "Expected SUPPORTING between Ravi and Meena for meeting room 3 PM");

        // 5. SUPPORTING Arun and Meena (laptop at table 2 PM)
        boolean hasLaptop2pmSupport = savedContradictions.stream().anyMatch(c ->
                c.getClassification() == ContradictionType.ENTAILMENT &&
                c.getExplanation().toLowerCase().contains("laptop") &&
                c.getExplanation().toLowerCase().contains("shared table") &&
                c.getExplanation().contains("2 PM"));
        assertTrue(hasLaptop2pmSupport, "Expected SUPPORTING between Arun and Meena for laptop on shared table at 2 PM");
    }

    @Test
    @DisplayName("Case B: Server Room verification")
    void testCaseB_ServerRoom() {
        Long caseId = 102L;

        List<Statement> statements = new ArrayList<>();

        Statement s1 = createStatement(11L, caseId, "Henry", SpeakerRole.WITNESS,
                "I was at the main gate from 8 PM to 10 PM. At 9 PM I saw Miller entering the server room. The server room door was locked during my round at 7 PM.",
                LocalTime.of(21, 0));
        statements.add(s1);

        Statement s2 = createStatement(12L, caseId, "Miller", SpeakerRole.ACCUSED,
                "I left the office at 6 PM and went straight home. I was not in the building at 9 PM. I have never entered the server room.",
                LocalTime.of(21, 0));
        statements.add(s2);

        Statement s3 = createStatement(13L, caseId, "Priya", SpeakerRole.WITNESS,
                "At 9 PM I was in the conference room finishing a presentation.",
                LocalTime.of(21, 0));
        statements.add(s3);

        when(statementRepository.findByCaseIdOrderByCreatedAtAsc(eq(caseId))).thenReturn(statements);

        final List<Contradiction> savedContradictions = new ArrayList<>();
        when(contradictionRepository.saveAll(any())).thenAnswer(invocation -> {
            Iterable<Contradiction> iter = invocation.getArgument(0);
            iter.forEach(savedContradictions::add);
            return savedContradictions;
        });

        Map<String, Object> result = analysisService.runAnalysis(caseId, "investigator@gmail.com", null);

        assertNotNull(result);

        // 1. EXPECTED: CONTRADICTION Henry vs Miller
        boolean hasHenryMillerContra = savedContradictions.stream().anyMatch(c ->
                c.getClassification() == ContradictionType.CONTRADICTION &&
                c.getExplanation().contains("Henry") && c.getExplanation().contains("Miller") &&
                (c.getExplanation().toLowerCase().contains("server room") || c.getExplanation().toLowerCase().contains("building")));
        assertTrue(hasHenryMillerContra, "Expected CONTRADICTION between Henry and Miller at 9 PM");

        // 2. EXPECTED: No contradiction between the 7 PM door claim and any 9 PM claim
        boolean has7pmDoorConflict = savedContradictions.stream().anyMatch(c ->
                c.getClassification() == ContradictionType.CONTRADICTION &&
                (c.getSourceSentence().contains("7 PM") || c.getTargetSentence().contains("7 PM")));
        assertFalse(has7pmDoorConflict, "7 PM door claim must NEVER conflict with any 9 PM claim");

        // 3. EXPECTED: "door" must never be treated as a person
        boolean doorAsPerson = savedContradictions.stream().anyMatch(c ->
                c.getExplanation().toLowerCase().contains("door says") ||
                c.getExplanation().toLowerCase().contains("both door and"));
        assertFalse(doorAsPerson, "Door must never appear as a speaker or person");
    }

    @Test
    @DisplayName("Suresh denial vs Kavitha cafeteria claim - negation formatting")
    void testSureshDenialVsKavithaCafeteria() {
        Long caseId = 103L;

        List<Statement> statements = new ArrayList<>();

        Statement s1 = createStatement(21L, caseId, "Kavitha", SpeakerRole.WITNESS,
                "I was having dinner with Suresh in the canteen at 9 PM. He was with me the whole time.",
                LocalTime.of(21, 0));
        statements.add(s1);

        Statement s2 = createStatement(22L, caseId, "Suresh", SpeakerRole.ACCUSED,
                "I was having tea in the cafeteria at 9 PM. I did not go near the server room. I left the building at 10 PM.",
                LocalTime.of(21, 0));
        statements.add(s2);

        when(statementRepository.findByCaseIdOrderByCreatedAtAsc(eq(caseId))).thenReturn(statements);

        final List<Contradiction> savedContradictions = new ArrayList<>();
        when(contradictionRepository.saveAll(any())).thenAnswer(invocation -> {
            Iterable<Contradiction> iter = invocation.getArgument(0);
            iter.forEach(savedContradictions::add);
            return savedContradictions;
        });

        Map<String, Object> result = analysisService.runAnalysis(caseId, "investigator@gmail.com", null);
        assertNotNull(result);

        // 1. Verify Suresh's denial vs Kavitha's cafeteria claim is formatted properly and NEVER inverted
        Contradiction contra = savedContradictions.stream()
                .filter(c -> c.getClassification() == ContradictionType.CONTRADICTION &&
                        c.getExplanation().contains("Kavitha") && c.getExplanation().contains("Suresh"))
                .findFirst()
                .orElse(null);

        assertNotNull(contra, "Expected contradiction between Kavitha cafeteria claim and Suresh's denial");
        assertEquals("Kavitha says Suresh was at the cafeteria at 9 PM. Suresh denies going near the server room at 9 PM.",
                contra.getExplanation());

        // 2. Verify supporting pair is also properly detected
        Contradiction support = savedContradictions.stream()
                .filter(c -> c.getClassification() == ContradictionType.ENTAILMENT &&
                        c.getExplanation().contains("Kavitha") && c.getExplanation().contains("Suresh"))
                .findFirst()
                .orElse(null);

        assertNotNull(support, "Expected supporting observation between Kavitha and Suresh regarding cafeteria at 9 PM");
        assertEquals("Both Kavitha and Suresh confirm Suresh was in the cafeteria at 9 PM.", support.getExplanation());
    }

    @Test
    @DisplayName("Backward Time Inheritance: Time after denial ('I never touched the laptop. I was reading a book at 9 PM.')")
    void testBackwardTimeInheritance_JiVsArun() {
        Long caseId = 104L;

        // 1. Verify extracted claim directly has 9 PM time range on the first sentence
        List<AnalysisService.ExtractedClaim> claims = analysisService.extractClaimsFromStatement(
                1L, "Arun", "I never touched the laptop. I was reading a book at 9 PM.", null);
        assertEquals(2, claims.size());
        AnalysisService.ExtractedClaim denialClaim = claims.get(0);
        assertEquals("Arun", denialClaim.getSubject());
        assertTrue(denialClaim.isNegation());
        assertNotNull(denialClaim.getTimeRange(), "First sentence must inherit 9 PM from the following sentence!");
        assertEquals("9 PM", denialClaim.getTimeRange().getLabel());

        // 2. Verify contradiction detection against Ji's statement
        List<Statement> statements = new ArrayList<>();
        statements.add(createStatement(1L, caseId, "Ji", SpeakerRole.WITNESS,
                "I saw Arun take the laptop at 9 PM. He claims he was reading a book.",
                null));
        statements.add(createStatement(2L, caseId, "Arun", SpeakerRole.ACCUSED,
                "I never touched the laptop. I was reading a book at 9 PM.",
                null));

        when(statementRepository.findByCaseIdOrderByCreatedAtAsc(eq(caseId))).thenReturn(statements);

        final List<Contradiction> savedContradictions = new ArrayList<>();
        when(contradictionRepository.saveAll(any())).thenAnswer(invocation -> {
            Iterable<Contradiction> iter = invocation.getArgument(0);
            iter.forEach(savedContradictions::add);
            return savedContradictions;
        });

        Map<String, Object> result = analysisService.runAnalysis(caseId, "investigator@gmail.com", null);
        assertNotNull(result);

        Contradiction contra = savedContradictions.stream()
                .filter(c -> c.getClassification() == ContradictionType.CONTRADICTION &&
                        c.getExplanation().contains("Ji") && c.getExplanation().contains("Arun"))
                .findFirst()
                .orElse(null);

        assertNotNull(contra, "Expected contradiction between Ji and Arun with backward time inheritance");
        assertEquals("Ji says Arun took the laptop at 9 PM. Arun says he did not touch the laptop.",
                contra.getExplanation());
    }

    @Test
    @DisplayName("Forward Time Inheritance: Time before denial ('I was reading a book at 9 PM. I never touched the laptop.')")
    void testForwardTimeInheritance_JiVsArun() {
        Long caseId = 105L;

        List<Statement> statements = new ArrayList<>();
        statements.add(createStatement(1L, caseId, "Ji", SpeakerRole.WITNESS,
                "I saw Arun take the laptop at 9 PM. He claims he was reading a book.",
                null));
        statements.add(createStatement(2L, caseId, "Arun", SpeakerRole.ACCUSED,
                "I was reading a book at 9 PM. I never touched the laptop.",
                null));

        when(statementRepository.findByCaseIdOrderByCreatedAtAsc(eq(caseId))).thenReturn(statements);

        final List<Contradiction> savedContradictions = new ArrayList<>();
        when(contradictionRepository.saveAll(any())).thenAnswer(invocation -> {
            Iterable<Contradiction> iter = invocation.getArgument(0);
            iter.forEach(savedContradictions::add);
            return savedContradictions;
        });

        Map<String, Object> result = analysisService.runAnalysis(caseId, "investigator@gmail.com", null);
        assertNotNull(result);

        Contradiction contra = savedContradictions.stream()
                .filter(c -> c.getClassification() == ContradictionType.CONTRADICTION &&
                        c.getExplanation().contains("Ji") && c.getExplanation().contains("Arun"))
                .findFirst()
                .orElse(null);

        assertNotNull(contra, "Expected contradiction between Ji and Arun with forward time inheritance");
        assertEquals("Ji says Arun took the laptop at 9 PM. Arun says he did not touch the laptop.",
                contra.getExplanation());
    }
}
