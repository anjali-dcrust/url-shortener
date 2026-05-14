package net.kartikverma.urlshortener.controller;

import net.kartikverma.urlshortener.model.UrlMapping;
import net.kartikverma.urlshortener.service.UrlService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@CrossOrigin(origins = "*")  // Allow frontend requests
public class UrlController {

    private final UrlService urlService;

    // ── POST /api/shorten ──────────────────────────────────────────────────────
    @PostMapping("/api/shorten")
    public ResponseEntity<ShortenResponse> shorten(@Valid @RequestBody ShortenRequest req) {
        UrlMapping mapping = urlService.shortenUrl(req.getUrl(), req.getExpiryDays());
        String shortUrl = urlService.getBaseUrl() + "/" + mapping.getShortCode();
        return ResponseEntity.ok(new ShortenResponse(
                shortUrl,
                mapping.getShortCode(),
                mapping.getOriginalUrl(),
                mapping.getCreatedAt().toString(),
                mapping.getExpiresAt() != null ? mapping.getExpiresAt().toString() : null
        ));
    }


    // ── GET /{code} ────────────────────────────────────────────────────────────
    @GetMapping("/{code:[a-zA-Z0-9]{7}}")
    public ResponseEntity<?> redirect(@PathVariable String code) {
        return urlService.resolveUrl(code)
                .map(url -> ResponseEntity.status(HttpStatus.FOUND)
                        .<Void>location(URI.create(url)).build())
                .orElse(ResponseEntity.notFound().build());
    }

    // ── GET /api/stats/{code} ──────────────────────────────────────────────────
    @GetMapping("/api/stats/{code}")
    public ResponseEntity<UrlMapping> stats(@PathVariable String code) {
        return urlService.getStats(code)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ── GET /api/urls ──────────────────────────────────────────────────────────
    @GetMapping("/api/urls")
    public ResponseEntity<List<UrlMapping>> listAll() {
        return ResponseEntity.ok(urlService.listAll());
    }

    // ── DELETE /api/urls/{code} ────────────────────────────────────────────────
    @DeleteMapping("/api/urls/{code}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable String code) {
        boolean deleted = urlService.deleteUrl(code);
        if (!deleted) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(Map.of("message", "Deleted successfully"));
    }

    // ── DTOs ──────────────────────────────────────────────────────────────────

    @Data
    static class ShortenRequest {
        @NotBlank(message = "URL is required")
        @Pattern(regexp = "https?://.+", message = "Must be a valid http/https URL")
        private String url;
        private Integer expiryDays;  // null = never expires
    }

    record ShortenResponse(
            String shortUrl,
            String shortCode,
            String originalUrl,
            String createdAt,
            String expiresAt
    ) {}
}
