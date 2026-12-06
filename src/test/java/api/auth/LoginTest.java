package api.auth;

import api.models.TestUser;
import api.models.UserSession;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.SearchRequester;
import api.requests.steps.SessionSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import base.BaseTest;
import common.annotations.WithUser;
import common.reporting.StepLogger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// Вход с неверным паролем: GET /session с Basic-аутентификацией.
// Тесты входят под отдельной учётной записью (ПУ-10): неверные пароли не должны блокировать admin
public class LoginTest extends BaseTest {

    @Test
    @Tag("P1")
    @DisplayName("AUTH-03: при неверном пароле сессия не создаётся")
    @WithUser // ПУ-10: учётная запись без ролей
    public void wrongPasswordDoesNotCreateSession(TestUser user) {
        // Шаг 1. GET /session с неверным паролем: authenticated = false
        UserSession session = SessionSteps.login(user.getUsername(), wrongPassword(user));
        softly.check(() -> StepLogger.log("Проверить, что вход не выполнен", () -> {
            assertThat(session.getAuthenticated()).isFalse();
        }));

        // Шаг 2. GET /patient?q=test с полученным cookie: запрос отклонён (401 или 403)
        new SearchRequester(RequestSpecs.sessionSpec(session.getSessionId()), Endpoint.PATIENT,
                ResponseSpecs.requestReturnsUnauthorizedOrForbidden())
                .search(Map.of("q", "test"));
    }

    private static String wrongPassword(TestUser user) {
        return user.getPassword() + "wrong";
    }
}
