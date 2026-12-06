package api.auth;

import api.models.TestUser;
import api.models.UserProperty;
import api.models.UserSession;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.SearchRequester;
import api.requests.steps.SessionSteps;
import api.requests.steps.SystemSettingSteps;
import api.requests.steps.UserSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import base.BaseTest;
import common.annotations.WithUser;
import common.reporting.StepLogger;
import io.restassured.specification.RequestSpecification;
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

    // Правило R13: допускается 7 неверных паролей подряд, 8-й блокирует учётную запись
    private static final int ALLOWED_FAILED_LOGINS = 7;
    private static final String LOCKOUT_SETTING = "security.allowedFailedLoginsBeforeLockout";

    @Test
    @Tag("P2")
    @DisplayName("AUTH-04: семь неверных паролей подряд допустимы, восьмой блокирует учётную запись")
    @WithUser // ПУ-10: учётная запись для семи неверных паролей
    public void eighthWrongPasswordLocksAccount(TestUser user) {
        // ПУ-2: настройки и учётные записи читаются от имени admin
        RequestSpecification adminSpec = RequestSpecs.adminSpec();

        // Шаг 1. Настройка числа допустимых неверных паролей: 7
        String allowedFailedLogins = SystemSettingSteps.getValue(adminSpec, LOCKOUT_SETTING);
        softly.check(() -> StepLogger.log("Проверить, что допускается " + ALLOWED_FAILED_LOGINS + " неверных паролей", () -> {
            assertThat(allowedFailedLogins).isEqualTo(String.valueOf(ALLOWED_FAILED_LOGINS));
        }));

        // Шаг 2. Семь неверных паролей, затем верный: вход выполнен, счётчик неверных паролей сброшен
        loginWithWrongPassword(user, ALLOWED_FAILED_LOGINS);
        UserSession session = SessionSteps.login(user.getUsername(), user.getPassword());
        softly.check(() -> StepLogger.log("Проверить, что вход с верным паролем выполнен", () -> {
            assertThat(session.getAuthenticated()).isTrue();
        }));
        Map<String, String> properties = UserSteps.getUser(adminSpec, user.getUuid()).getUserProperties();
        softly.check(() -> StepLogger.log("Проверить, что счётчик неверных паролей сброшен", () -> {
            assertThat(properties)
                    .containsEntry(UserProperty.LOGIN_ATTEMPTS.getValue(), "0")
                    .doesNotContainKey(UserProperty.LOCKOUT_TIMESTAMP.getValue());
        }));

        // Шаг 3. Новая учётная запись: восемь неверных паролей, затем верный —
        // вход не выполнен, учётная запись заблокирована
        TestUser lockedUser = UserSteps.createUser(adminSpec);
        loginWithWrongPassword(lockedUser, ALLOWED_FAILED_LOGINS + 1);
        UserSession lockedSession = SessionSteps.login(lockedUser.getUsername(), lockedUser.getPassword());
        softly.check(() -> StepLogger.log("Проверить, что вход с верным паролем не выполнен", () -> {
            assertThat(lockedSession.getAuthenticated()).isFalse();
        }));
        Map<String, String> lockedProperties = UserSteps.getUser(adminSpec, lockedUser.getUuid()).getUserProperties();
        softly.check(() -> StepLogger.log("Проверить, что учётная запись заблокирована", () -> {
            assertThat(lockedProperties).containsKey(UserProperty.LOCKOUT_TIMESTAMP.getValue());
        }));
    }

    private static String wrongPassword(TestUser user) {
        return user.getPassword() + "wrong";
    }

    private static void loginWithWrongPassword(TestUser user, int times) {
        StepLogger.log("Ввести неверный пароль " + times + " раз подряд", () -> {
            for (int i = 0; i < times; i++) {
                SessionSteps.login(user.getUsername(), wrongPassword(user));
            }
        });
    }
}
