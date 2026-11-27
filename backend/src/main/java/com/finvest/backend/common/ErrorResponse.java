package com.finvest.backend.common;

import java.time.LocalDateTime;
import java.util.Map;

/** Every error the API returns has this shape. */
public record ErrorResponse(LocalDateTime timestamp, int status, String error, String message,
                            String path, Map<String, String> fieldErrors) {
}
