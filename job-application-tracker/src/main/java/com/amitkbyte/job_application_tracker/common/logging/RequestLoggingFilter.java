package com.amitkbyte.job_application_tracker.common.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Logs request lifecycle metadata only. Request bodies and credentials are deliberately excluded. */
@Component
public class RequestLoggingFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String requestId = UUID.randomUUID().toString();
        long started = System.nanoTime();
        MDC.put("requestId", requestId);
        response.setHeader("X-Request-Id", requestId);
        log.info("http.request.started method={} path={}", request.getMethod(), request.getRequestURI());
        try {
            chain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException exception) {
            log.error("http.request.failed method={} path={} errorType={}", request.getMethod(), request.getRequestURI(),
                exception.getClass().getSimpleName());
            throw exception;
        } finally {
            long elapsedMs = (System.nanoTime() - started) / 1_000_000;
            log.info("http.request.completed method={} path={} status={} durationMs={}", request.getMethod(),
                request.getRequestURI(), response.getStatus(), elapsedMs);
            MDC.remove("requestId");
        }
    }
}
