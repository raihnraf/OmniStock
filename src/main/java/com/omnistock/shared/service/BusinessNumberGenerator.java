package com.omnistock.shared.service;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

/**
 * Generates sequential business numbers (PO, GR, PR, TRF) with Redis-backed persistence.
 * Prevents duplicate numbers after application restart by using Redis INCR.
 */
@Service
public class BusinessNumberGenerator {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final long KEY_TTL_HOURS = 48; // Keys expire after 2 days

    private final RedisTemplate<String, String> redisTemplate;

    public BusinessNumberGenerator(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * Generate a business number with format: PREFIX-yyyyMMdd-NNNN
     * @param prefix Document prefix (PO, GR, PR, TRF)
     * @return Sequential number like PO-20260521-0001
     */
    public String generate(String prefix) {
        String date = LocalDate.now().format(DATE_FORMATTER);
        String key = "seq:" + prefix + ":" + date;

        // Redis INCR is atomic - returns the incremented value
        Long sequence = redisTemplate.opsForValue().increment(key);

        if (sequence == null) {
            throw new IllegalStateException("Failed to generate sequence for " + prefix);
        }

        // Set expiration to prevent key accumulation (keys expire after 2 days)
        if (sequence == 1) {
            redisTemplate.expire(key, KEY_TTL_HOURS, TimeUnit.HOURS);
        }

        return String.format("%s-%s-%04d", prefix, date, sequence);
    }

    /**
     * Reset the sequence for a specific prefix and date.
     * Use with caution - only for testing or manual corrections.
     */
    public void reset(String prefix, LocalDate date) {
        String key = "seq:" + prefix + ":" + date.format(DATE_FORMATTER);
        redisTemplate.delete(key);
    }
}
