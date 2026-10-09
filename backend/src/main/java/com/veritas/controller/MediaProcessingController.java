package com.veritas.controller;

import com.veritas.dto.ApiResponse;
import com.veritas.service.MediaProcessingService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/evidence")
@PreAuthorize("isAuthenticated()")
public class MediaProcessingController {

    private final MediaProcessingService mediaProcessingService;

    public MediaProcessingController(MediaProcessingService mediaProcessingService) {
        this.mediaProcessingService = mediaProcessingService;
    }

    @PostMapping("/extract-text")
    public ResponseEntity<ApiResponse<Map<String, Object>>> extractText(
            @RequestParam("file") MultipartFile file) {
        Map<String, Object> result = mediaProcessingService.extractText(file);
        return ResponseEntity.ok(ApiResponse.ok("Document text extracted successfully", result));
    }

    @PostMapping("/transcribe")
    public ResponseEntity<ApiResponse<Map<String, Object>>> transcribe(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "language", defaultValue = "en", required = false) String language) {
        Map<String, Object> result = mediaProcessingService.transcribeAudio(file, language);
        return ResponseEntity.ok(ApiResponse.ok("Audio transcribed successfully", result));
    }
}
