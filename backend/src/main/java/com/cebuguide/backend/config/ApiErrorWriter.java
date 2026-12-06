package com.cebuguide.backend.config;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Writes the same JSON error shape as GlobalExceptionHandler, for errors raised by Spring Security before a controller runs. */
final class ApiErrorWriter {

    private ApiErrorWriter() {
    }

    static void write(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String safe = message.replace("\\", "\\\\").replace("\"", "\\\"");
        response.getWriter().write("{\"status\":" + status + ",\"message\":\"" + safe + "\",\"fieldErrors\":{}}");
    }
}
