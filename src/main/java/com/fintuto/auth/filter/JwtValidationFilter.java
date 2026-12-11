package com.fintuto.auth.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintuto.auth.dtos.HttpGlobalResponseDTO;
import com.fintuto.auth.service.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtValidationFilter extends OncePerRequestFilter {

    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/v1/auth/login",
            "/api/v1/auth/register",
            "/api/v1/auth/recover-password"
    );

    private static final List<String> PUBLIC_PREFIXES = List.of(
            "/actuator",
            "/swagger-ui",
            "/v3/api-docs"
    );

    private final JwtService jwtService;
    private final ObjectMapper objectMapper;

    public JwtValidationFilter(JwtService jwtService, ObjectMapper objectMapper) {
        this.jwtService = jwtService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return PUBLIC_PATHS.contains(path)
                || PUBLIC_PREFIXES.stream().anyMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            writeUnauthorized(response, "Token de autorización ausente o con formato inválido");
            return;
        }

        String token = header.substring(7);
        try {
            Claims claims = jwtService.parseToken(token);
            request.setAttribute("correo", claims.getSubject());
            Object idUsuario = claims.get("idUsuario");
            request.setAttribute("idUsuario", idUsuario == null ? null : ((Number) idUsuario).longValue());
            request.setAttribute("rol", claims.get("rol", String.class));
            request.setAttribute("plan", claims.get("plan", String.class));
            filterChain.doFilter(request, response);
        } catch (Exception ex) {
            writeUnauthorized(response, "Token inválido o expirado");
        }
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(HttpGlobalResponseDTO.error(message)));
    }
}
