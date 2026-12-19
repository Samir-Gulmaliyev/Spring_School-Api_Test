package az.iktex.organization.structure.testders.config;

import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.response.ErrorResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI schoolOpenApi() {
        String description = "School API sənədləşdirməsi və xəta kodları\n\n" + buildErrorCodeTable();
        return new OpenAPI()
                .info(new Info()
                        .title("School API")
                        .version("1.0")
                        .description(description));
    }

    @Bean
    public OpenApiCustomizer globalSwaggerCustomizer() {
        return openApi -> {
            ModelConverters.getInstance()
                    .read(ErrorResponse.class)
                    .forEach((name, schema) -> openApi.getComponents().addSchemas(name, schema));

            Schema<?> errorResponseRef = new Schema<>().$ref("#/components/schemas/ErrorResponse");

            if (openApi.getPaths() == null) {
                return;
            }

            openApi.getPaths().values().forEach(pathItem -> pathItem.readOperations().forEach(operation -> {
                Parameter langHeader = new Parameter()
                        .in("header")
                        .name("Accept-Language")
                        .description("Dil seçimi (az, eng, rus)")
                        .required(false)
                        .schema(new StringSchema()._default("az"));

                Parameter traceIdHeader = new Parameter()
                        .in("header")
                        .name("X-Trace-Id")
                        .description("İzləmə ID-si (8-64 simvol, hərf/rəqəm/tire)")
                        .required(false)
                        .schema(new StringSchema());

                operation.addParametersItem(langHeader);
                operation.addParametersItem(traceIdHeader);

                ApiResponses responses = operation.getResponses();
                addErrorResponseIfMissing(responses, "400", "Yanlış sorğu və ya validasiya xətası", errorResponseRef);
                addErrorResponseIfMissing(responses, "404", "Resurs tapılmadı", errorResponseRef);
                addErrorResponseIfMissing(responses, "409", "Konflikt və ya baza məhdudiyyəti xətası", errorResponseRef);
                addErrorResponseIfMissing(responses, "500", "Daxili server xətası", errorResponseRef);
            }));
        };
    }

    private void addErrorResponseIfMissing(ApiResponses responses, String code, String desc, Schema<?> refSchema) {
        if (responses.containsKey(code)) {
            return;
        }
        MediaType mediaType = new MediaType().schema(refSchema);
        ApiResponse apiResponse = new ApiResponse()
                .description(desc)
                .content(new Content().addMediaType("application/json", mediaType));
        responses.addApiResponse(code, apiResponse);
    }

    private String buildErrorCodeTable() {
        StringBuilder sb = new StringBuilder();
        sb.append("| Enum | Kod | HTTP | Bundle açarı |\n");
        sb.append("|------|-----|------|--------------|\n");
        for (ErrorCode err : ErrorCode.values()) {
            sb.append("| ").append(err.name())
                    .append(" | ").append(err.getCode())
                    .append(" | ").append(err.getStatus().value())
                    .append(" | ").append(err.getMessageKey())
                    .append(" |\n");
        }
        return sb.toString();
    }
}