
package com.aniket.devflow.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class MonitoringTokenFilter extends OncePerRequestFilter {

    private final String expectedToken;

    public MonitoringTokenFilter(String expectedToken) {
        this.expectedToken = expectedToken;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {

        String path = request.getServletPath();

        return path.equals("/actuator/health")
                || path.startsWith("/actuator/health/");
    }


    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        System.out.println("\n========== MONITORING FILTER ==========");
        System.out.println("Request: " + request.getRequestURI());

        if (expectedToken == null || expectedToken.isBlank()) {
            System.out.println("ERROR: Expected token is missing");

            response.sendError(
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "Monitoring token is not configured"
            );
            return;
        }

        String authHeader = request.getHeader("Authorization");

        System.out.println("Expected token configured: YES");
        System.out.println("Authorization header present: "
                + (authHeader != null));

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            System.out.println("ERROR: Bearer token missing");

            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String providedToken = authHeader.substring(7);

        System.out.println("Expected token length: " + expectedToken.length());
        System.out.println("Received token length: " + providedToken.length());

        boolean valid = MessageDigest.isEqual(
                expectedToken.getBytes(StandardCharsets.UTF_8),
                providedToken.getBytes(StandardCharsets.UTF_8)
        );

        System.out.println("Token match: " + valid);

        if (!valid) {
            System.out.println("ERROR: Token mismatch");

            SecurityContextHolder.clearContext();
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        var authentication =
                new UsernamePasswordAuthenticationToken(
                        "grafana-monitor",
                        null,
                        List.of(
                                new SimpleGrantedAuthority("ROLE_MONITORING")
                        )
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }

}
