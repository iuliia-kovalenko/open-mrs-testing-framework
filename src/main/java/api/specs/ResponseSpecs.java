package api.specs;

import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.specification.ResponseSpecification;
import org.apache.http.HttpStatus;
import org.hamcrest.Matchers;

public class ResponseSpecs {
    private ResponseSpecs() {
    }

    private static ResponseSpecBuilder defaultResponseBuilder() {
        return new ResponseSpecBuilder();
    }

    public static ResponseSpecification requestReturnsOk() {
        return defaultResponseBuilder()
                .expectStatusCode(HttpStatus.SC_OK)
                .build();
    }

    public static ResponseSpecification entityWasCreated() {
        return defaultResponseBuilder()
                .expectStatusCode(HttpStatus.SC_CREATED)
                .build();
    }

    // 204 — успешно, тело пустое (удаление, проверка конфликтов без конфликтов)
    public static ResponseSpecification requestReturnsNoContent() {
        return defaultResponseBuilder()
                .expectStatusCode(HttpStatus.SC_NO_CONTENT)
                .build();
    }

    // Ошибки OpenMRS приходят в теле {"error": {"message": ..., "fieldErrors": {...}, "globalErrors": [...]}}.
    // Если сервер проверил поля запроса, message — общее "Invalid Submission",
    // а конкретная причина лежит в fieldErrors (по имени поля) или в globalErrors.

    // 400 без проверки текста: когда тест-план задаёт только код ответа
    public static ResponseSpecification requestReturnsBadRequest() {
        return defaultResponseBuilder()
                .expectStatusCode(HttpStatus.SC_BAD_REQUEST)
                .build();
    }

    // 400 с текстом ошибки в error.message. Проверяем вхождение, а не равенство:
    // модуль встреч повторяет текст в квадратных скобках — "Text [Text]"
    public static ResponseSpecification requestReturnsBadRequest(String errorMessage) {
        return defaultResponseBuilder()
                .expectStatusCode(HttpStatus.SC_BAD_REQUEST)
                .expectBody("error.message", Matchers.containsString(errorMessage))
                .build();
    }

    // 400: поле запроса не прошло проверку. field — как в ответе: gender, names[0].givenName.
    // Имя поля в кавычках: точки и скобки в нём не должны разбирать путь GPath.
    // Каждая ошибка в fieldErrors приходит дважды, поэтому hasItem, а не точное совпадение списка
    public static ResponseSpecification requestReturnsFieldError(String field, String errorMessage) {
        return defaultResponseBuilder()
                .expectStatusCode(HttpStatus.SC_BAD_REQUEST)
                .expectBody("error.fieldErrors.'" + field + "'.message", Matchers.hasItem(errorMessage))
                .build();
    }

    // 400: запрос не прошёл проверку целиком, не привязанную к одному полю (например, занятый идентификатор)
    public static ResponseSpecification requestReturnsGlobalError(String errorMessage) {
        return defaultResponseBuilder()
                .expectStatusCode(HttpStatus.SC_BAD_REQUEST)
                .expectBody("error.globalErrors.message", Matchers.hasItem(errorMessage))
                .build();
    }

    // 401 — запрос без входа или с недействительной сессией
    public static ResponseSpecification requestReturnsUnauthorized() {
        return defaultResponseBuilder()
                .expectStatusCode(HttpStatus.SC_UNAUTHORIZED)
                .build();
    }

    // 401 или 403 — запрос без входа отклонён. Тест-план допускает оба кода:
    // 401 — пользователь не вошёл, 403 — вошёл, но не имеет права
    public static ResponseSpecification requestReturnsUnauthorizedOrForbidden() {
        return defaultResponseBuilder()
                .expectStatusCode(Matchers.anyOf(
                        Matchers.is(HttpStatus.SC_UNAUTHORIZED), Matchers.is(HttpStatus.SC_FORBIDDEN)))
                .build();
    }

    // 404 — объекта с таким UUID нет
    public static ResponseSpecification requestReturnsNotFound() {
        return defaultResponseBuilder()
                .expectStatusCode(HttpStatus.SC_NOT_FOUND)
                .build();
    }
}
