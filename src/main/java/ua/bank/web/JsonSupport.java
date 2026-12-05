package ua.bank.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class JsonSupport {

    public static final String JSON_CONTENT_TYPE = "application/json; charset=UTF-8";

    private final ObjectMapper mapper;
    private final Validator validator;

    public JsonSupport(ObjectMapper mapper, Validator validator) {
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
        this.validator = Objects.requireNonNull(validator, "validator must not be null");
    }

    public <T> T readValid(HttpServletRequest req, Class<T> clazz) throws IOException {
        String contentType = req.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("application/json")) {
            throw HttpApiException.unsupportedMediaType(
                    "Очікується Content-Type: application/json, отримано: " + contentType
            );
        }

        byte[] bodyBytes = req.getInputStream().readAllBytes();
        if (bodyBytes.length == 0) {
            throw HttpApiException.badRequest("Тіло JSON-запиту не може бути порожнім");
        }

        T obj;
        try {
            obj = mapper.readValue(bodyBytes, clazz);
        } catch (JsonProcessingException e) {
            throw HttpApiException.badRequest("Некоректний формат JSON");
        }

        if (obj == null) {
            throw HttpApiException.badRequest("Десеріалізований об'єкт є порожнім (null)");
        }

        Set<ConstraintViolation<T>> constraintViolations = validator.validate(obj);
        if (!constraintViolations.isEmpty()) {
            List<ApiError.FieldViolation> violations = constraintViolations.stream()
                    .map(v -> {
                        String path = v.getPropertyPath().toString();
                        String fieldName = path.isEmpty() ? "cross-field" : path;
                        return new ApiError.FieldViolation(fieldName, v.getMessage());
                    })
                    .sorted(Comparator.comparing(ApiError.FieldViolation::field)
                            .thenComparing(ApiError.FieldViolation::message))
                    .toList();
            throw HttpApiException.badRequest("Помилка валідації вхідних даних", violations);
        }

        return obj;
    }

    public void write(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setCharacterEncoding(StandardCharsets.UTF_8.name());
        resp.setContentType(JSON_CONTENT_TYPE);
        mapper.writeValue(resp.getOutputStream(), body);
    }
}