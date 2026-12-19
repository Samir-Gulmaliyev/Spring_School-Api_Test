package az.iktex.organization.structure.testders.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Map;

public record ErrorResponse(
        @Schema(description = "HTTP status kodu", example = "404")
        int status,

        @Schema(description = "Xəta kodu", example = "ERR-2000")
        String code,

        @Schema(description = "Seçilmiş dildə mesaj", example = "Student not found: 99999")
        String message,

        @Schema(description = "Validasiya sahə xətaları")
        Map<String, String> errors,

        @Schema(description = "Sorğunun traceId dəyəri", example = "test-12345")
        String traceId,

        @Schema(description = "Xəta vaxtı")
        LocalDateTime timestamp
) {
}