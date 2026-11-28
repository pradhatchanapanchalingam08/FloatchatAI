package com.floatchat.backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** JSON 401 (not authenticated) and 403 (not allowed) responses for the filter chain. */
@Component
public class RestAuthHandlers {

    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    public AuthenticationEntryPoint entryPoint() {
        return (req, res, ex) -> write(res, 401, "Unauthorized", "Authentication is required or the session has expired.", req.getRequestURI());
    }

    public AccessDeniedHandler accessDenied() {
        return (req, res, ex) -> write(res, 403, "Forbidden", "You do not have permission to perform this action.", req.getRequestURI());
    }

    private void write(HttpServletResponse res, int status, String error, String message, String path) throws java.io.IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", status);
        body.put("error", error);
        body.put("message", message);
        body.put("path", path);
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(res.getOutputStream(), body);
    }
}
