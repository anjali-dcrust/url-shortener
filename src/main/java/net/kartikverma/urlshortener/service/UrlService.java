package net.kartikverma.urlshortener.service;

import net.kartikverma.urlshortener.model.UrlMapping;
import net.kartikverma.urlshortener.repository.UrlRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class UrlService {

    private final UrlRepository urlRepository;
    private final RedisTemplate<String, String> redisTemplate;

    @Value("${app.base-url}")
    private String baseUrl;

    @Value("${app.redis-ttl-hours}")
    private long redisTtlHours;

    @Value("${app.short-code-length}")
    private int shortCodeLength;

    private static final String REDIS_PREFIX = "url:";
    private static final String ALPHABET =
            "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final SecureRandom random = new SecureRandom();

    // ── Shorten a URL ──────────────────────────────────────────────────────────

    public UrlMapping shortenUrl(String originalUrl, Integer expiryDays) {
        // Reuse existing mapping if URL was already shortened
        Optional<UrlMapping> existing = urlRepository
                .findAll()
                .stream()
                .filter(m -> m.getOriginalUrl().equals(originalUrl))
                .findFirst();

        if (existing.isPresent()) {
            log.info("Reusing existing short code for URL: {}", originalUrl);
            return existing.get();
        }

        String shortCode = generateUniqueCode();

        UrlMapping mapping = UrlMapping.builder()
                .shortCode(shortCode)
                .originalUrl(originalUrl)
                .clickCount(0)
                .createdAt(LocalDateTime.now())
                .expiresAt(expiryDays != null
                        ? LocalDateTime.now().plusDays(expiryDays)
                        : null)
                .build();

        urlRepository.save(mapping);
        cacheUrl(shortCode, originalUrl);

        log.info("Created short URL: {}/{} -> {}", baseUrl, shortCode, originalUrl);
        return mapping;
    }

    // ── Resolve a short code → original URL ───────────────────────────────────

    public Optional<String> resolveUrl(String shortCode) {
        // 1. Try Redis cache first (fast path)
        String cached = redisTemplate.opsForValue().get(REDIS_PREFIX + shortCode);
        if (cached != null) {
            log.debug("Cache HIT for: {}", shortCode);
            incrementClickCountAsync(shortCode);
            return Optional.of(cached);
        }

        // 2. Fall back to MongoDB
        log.debug("Cache MISS for: {}", shortCode);
        return urlRepository.findByShortCode(shortCode)
                .filter(this::isNotExpired)
                .map(mapping -> {
                    // Re-populate cache
                    cacheUrl(shortCode, mapping.getOriginalUrl());
                    // Increment click counter in DB
                    mapping.setClickCount(mapping.getClickCount() + 1);
                    urlRepository.save(mapping);
                    return mapping.getOriginalUrl();
                });
    }

    // ── Get stats for a short code ─────────────────────────────────────────────

    public Optional<UrlMapping> getStats(String shortCode) {
        return urlRepository.findByShortCode(shortCode);
    }

    // ── List all mappings ──────────────────────────────────────────────────────

    public List<UrlMapping> listAll() {
        return urlRepository.findAll();
    }

    // ── Delete a mapping ──────────────────────────────────────────────────────

    public boolean deleteUrl(String shortCode) {
        if (!urlRepository.existsByShortCode(shortCode)) return false;
        urlRepository.deleteByShortCode(shortCode);
        redisTemplate.delete(REDIS_PREFIX + shortCode);
        log.info("Deleted short code: {}", shortCode);
        return true;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String generateUniqueCode() {
        String code;
        do {
            code = randomCode();
        } while (urlRepository.existsByShortCode(code));
        return code;
    }

    private String randomCode() {
        StringBuilder sb = new StringBuilder(shortCodeLength);
        for (int i = 0; i < shortCodeLength; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    private void cacheUrl(String shortCode, String originalUrl) {
        redisTemplate.opsForValue().set(
                REDIS_PREFIX + shortCode,
                originalUrl,
                redisTtlHours,
                TimeUnit.HOURS
        );
    }

    @Async
    public void incrementClickCountAsync(String shortCode) {
        // Fire-and-forget DB update so Redis path stays fast
        urlRepository.findByShortCode(shortCode).ifPresent(m -> {
            m.setClickCount(m.getClickCount() + 1);
            urlRepository.save(m);
        });
    }

    private boolean isNotExpired(UrlMapping mapping) {
        return mapping.getExpiresAt() == null ||
                mapping.getExpiresAt().isAfter(LocalDateTime.now());
    }

    public String getBaseUrl() { return baseUrl; }
}
