package com.veritas.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.veritas.exception.BadRequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Service
public class MediaProcessingService {

    private static final Logger log = LoggerFactory.getLogger(MediaProcessingService.class);
    private static final long MAX_DOCUMENT_SIZE = 25 * 1024 * 1024L; // 25 MB
    private static final long MAX_AUDIO_SIZE = 50 * 1024 * 1024L;    // 50 MB

    private final String aiServiceUrl;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public MediaProcessingService(@Value("${veritas.ai.service.url:http://localhost:8000}") String aiServiceUrl) {
        this.aiServiceUrl = aiServiceUrl.endsWith("/") ? aiServiceUrl.substring(0, aiServiceUrl.length() - 1) : aiServiceUrl;
        this.objectMapper = new ObjectMapper();

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(180));
        this.restTemplate = new RestTemplate(factory);
    }

    public Map<String, Object> extractText(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Uploaded document file cannot be empty");
        }

        if (file.getSize() > MAX_DOCUMENT_SIZE) {
            throw new BadRequestException("Document file size exceeds the maximum limit of 25 MB");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            originalFilename = "uploaded_file.txt";
        }
        String lower = originalFilename.toLowerCase();
        if (!lower.endsWith(".txt") && !lower.endsWith(".pdf") && !lower.endsWith(".docx") && !lower.endsWith(".doc")) {
            throw new BadRequestException("Unsupported file format. Please upload a .txt, .pdf, or .docx file.");
        }

        try {
            byte[] fileBytes = file.getBytes();
            final String safeName = originalFilename;

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new ByteArrayResource(fileBytes) {
                @Override
                public String getFilename() {
                    return safeName;
                }
            });

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

            String url = aiServiceUrl + "/extract-text";
            ResponseEntity<String> response = restTemplate.postForEntity(url, requestEntity, String.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode root = objectMapper.readTree(response.getBody());
                Map<String, Object> result = new HashMap<>();
                result.put("text", root.path("text").asText(""));
                result.put("filename", root.path("filename").asText(safeName));
                result.put("characterCount", root.path("characterCount").asInt(0));
                return result;
            } else {
                throw new BadRequestException("Text extraction service failed with status " + response.getStatusCode());
            }
        } catch (HttpStatusCodeException e) {
            String errorDetail = extractErrorDetail(e.getResponseBodyAsString(), "Document text extraction failed");
            throw new BadRequestException(errorDetail);
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error communicating with AI extraction service: {}", e.getMessage(), e);
            throw new BadRequestException("Document extraction failed: " + e.getMessage());
        }
    }

    public Map<String, Object> transcribeAudio(MultipartFile file, String language) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Uploaded audio recording cannot be empty");
        }

        if (file.getSize() > MAX_AUDIO_SIZE) {
            throw new BadRequestException("Audio file size exceeds the maximum limit of 50 MB");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            originalFilename = "recording.wav";
        }
        String lower = originalFilename.toLowerCase();
        if (!lower.endsWith(".mp3") && !lower.endsWith(".wav") && !lower.endsWith(".m4a")
                && !lower.endsWith(".ogg") && !lower.endsWith(".webm") && !lower.endsWith(".aac") && !lower.endsWith(".flac")) {
            throw new BadRequestException("Unsupported audio format. Supported formats are .mp3, .wav, and .m4a.");
        }

        try {
            byte[] fileBytes = file.getBytes();
            final String safeName = originalFilename;

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new ByteArrayResource(fileBytes) {
                @Override
                public String getFilename() {
                    return safeName;
                }
            });
            if (language != null && !language.isBlank()) {
                body.add("language", language.trim().toLowerCase());
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

            String url = aiServiceUrl + "/transcribe";
            ResponseEntity<String> response = restTemplate.postForEntity(url, requestEntity, String.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode root = objectMapper.readTree(response.getBody());
                Map<String, Object> result = new HashMap<>();
                result.put("text", root.path("text").asText(""));
                result.put("filename", root.path("filename").asText(safeName));
                result.put("language", root.path("language").asText(language != null ? language : "en"));
                if (root.hasNonNull("duration")) {
                    result.put("duration", root.path("duration").asDouble());
                }
                return result;
            } else {
                throw new BadRequestException("Audio transcription service failed with status " + response.getStatusCode());
            }
        } catch (HttpStatusCodeException e) {
            String errorDetail = extractErrorDetail(e.getResponseBodyAsString(), "Audio transcription failed");
            throw new BadRequestException(errorDetail);
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error communicating with AI transcription service: {}", e.getMessage(), e);
            throw new BadRequestException("Audio transcription failed: " + e.getMessage());
        }
    }

    private String extractErrorDetail(String responseBody, String defaultMsg) {
        if (responseBody == null || responseBody.isBlank()) {
            return defaultMsg;
        }
        try {
            JsonNode node = objectMapper.readTree(responseBody);
            if (node.hasNonNull("detail")) {
                return node.path("detail").asText();
            }
            if (node.hasNonNull("message")) {
                return node.path("message").asText();
            }
        } catch (Exception ignored) {
        }
        return defaultMsg;
    }
}
