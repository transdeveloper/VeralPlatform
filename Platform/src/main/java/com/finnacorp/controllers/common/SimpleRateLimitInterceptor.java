/*
 * Copyright © 2025 TheFinnaCompany Ltd. All rights reserved.
 * This file is proprietary and confidential. By accessing, using, or modifying this file, you agree to the following:
 * 1. All intellectual property rights are owned exclusively by TheFinnaCompany Ltd.
 * 2. This file is intended solely for internal use within TheFinnaCompany Ltd.
 *    Unauthorized distribution, modification, or external use is strictly prohibited.
 * 3. All contributions (code, documentation, etc.) become the sole property of TheFinnaCompany Ltd.
 * 4. Internal confidentiality and non-disclosure agreements fully apply to this file.
 * 5. Any unauthorized use or disclosure may result in legal consequences.
 * For questions or policy clarifications, contact: engineering@finnacloud.com
 */

package com.finnacorp.controllers.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
public class SimpleRateLimitInterceptor implements HandlerInterceptor {

    private final int maxRequestsPerMinute;
    private final ConcurrentHashMap<String, RequestCounter> requestCounters = new ConcurrentHashMap<>();

    public SimpleRateLimitInterceptor(int maxRequestsPerMinute) {
        this.maxRequestsPerMinute = maxRequestsPerMinute;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, 
                           Object handler) throws Exception {
        
        String clientId = getClientId(request);
        RequestCounter counter = requestCounters.computeIfAbsent(clientId, k -> new RequestCounter());
        
        if (counter.isAllowed()) {
            response.addHeader("X-Rate-Limit-Remaining", String.valueOf(counter.getRemaining()));
            return true;
        } else {
            response.addHeader("X-Rate-Limit-Retry-After-Seconds", String.valueOf(counter.getWaitTime()));
            
            SimpleApiResponse<Void> rateLimitResponse = SimpleApiResponse.error(
                "Rate limit exceeded. Please try again later.",
                "rate_limit_exceeded",
                429
            );
            
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(rateLimitResponse.toString());
            
            return false;
        }
    }

    private String getClientId(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        
        return request.getRemoteAddr();
    }

    private class RequestCounter {
        private final AtomicInteger count = new AtomicInteger(0);
        private volatile long resetTime = Instant.now().plusSeconds(60).getEpochSecond();

        public boolean isAllowed() {
            long now = Instant.now().getEpochSecond();
            
            if (now >= resetTime) {
                count.set(0);
                resetTime = now + 60;
            }
            
            return count.incrementAndGet() <= maxRequestsPerMinute;
        }

        public int getRemaining() {
            return Math.max(0, maxRequestsPerMinute - count.get());
        }

        public long getWaitTime() {
            long now = Instant.now().getEpochSecond();
            return Math.max(0, resetTime - now);
        }
    }
}
