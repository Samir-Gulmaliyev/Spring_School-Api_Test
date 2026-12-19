package az.iktex.organization.structure.testders.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.LocaleResolver;

import java.util.Locale;

public class LanguageLocaleResolver implements LocaleResolver {

    @Override
    public Locale resolveLocale(HttpServletRequest request) {
        String lang = request.getParameter("lang");
        if (lang == null || lang.isBlank()) {
            lang = request.getHeader("Accept-Language");
        }
        return parseLocale(lang);
    }

    @Override
    public void setLocale(HttpServletRequest request, HttpServletResponse response, Locale locale) {
    }

    private Locale parseLocale(String value) {
        if (value == null || value.isBlank()) {
            return Locale.forLanguageTag("az");
        }
        String code = value.split(",")[0].split("-")[0].split("_")[0].trim().toLowerCase(Locale.ROOT);
        return switch (code) {
            case "en", "eng" -> Locale.ENGLISH;
            case "ru", "rus" -> Locale.forLanguageTag("ru");
            case "az", "aze" -> Locale.forLanguageTag("az");
            default -> Locale.forLanguageTag("az");
        };
    }
}