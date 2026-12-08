package ui.auth;

import api.configs.Config;
import api.models.SessionResponse;
import api.requests.steps.ReferenceSteps;
import api.requests.steps.SessionSteps;
import common.annotations.AdminSession;
import common.reporting.StepLogger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ui.BaseUiTest;
import ui.pages.BasePage;
import ui.pages.HomePage;
import ui.pages.LoginPage;

import static org.assertj.core.api.Assertions.assertThat;

// Вход и выход через интерфейс. Сессию браузера проверяем через API: GET /session с его cookie
public class LoginPageTest extends BaseUiTest {

    @Test
    @Tag("P0")
    @DisplayName("AUTH-01: вход с выбором локации открывает главную страницу")
    public void loginWithLocationOpensHomePage() {
        // Браузер без сессии: тест входит через форму, поэтому без @AdminSession.
        // Шаги 1–3. Открыть страницу входа, ввести логин и пароль admin, выбрать локацию Outpatient Clinic
        new LoginPage()
                .open()
                .login(Config.getProperty("admin.username"), Config.getProperty("admin.password"),
                        ReferenceSteps.OUTPATIENT_CLINIC)
                .checkLocation(ReferenceSteps.OUTPATIENT_CLINIC);

        // GET /session с cookie браузера: authenticated = true, sessionLocation — Outpatient Clinic
        SessionResponse session = SessionSteps.getSession(BasePage.getBrowserSessionId());
        softly.check(() -> StepLogger.log("Проверить через API, что сессия браузера аутентифицирована", () -> {
            assertThat(session.getAuthenticated()).isTrue();
        }));
        softly.check(() -> StepLogger.log("Проверить через API локацию сессии: " + ReferenceSteps.OUTPATIENT_CLINIC, () -> {
            assertThat(session.getSessionLocation().getDisplay()).isEqualTo(ReferenceSteps.OUTPATIENT_CLINIC);
        }));
    }

    @Test
    @Tag("P2")
    @DisplayName("AUTH-09: выход из системы завершает сессию и открывает страницу входа")
    @AdminSession   // ПУ-7: браузер открыт, вход выполнен, локация выбрана
    public void logoutEndsSessionAndOpensLoginPage() {
        // Сессия, в которой браузер работает до выхода: после выхода проверяем, что закончилась именно она
        String sessionId = BasePage.getBrowserSessionId();

        // Шаг 1. Нажать «Logout» в меню пользователя: открыта страница входа
        new HomePage()
                .open()
                .logout()
                .checkOpened();

        // Шаг 2. GET /session с cookie этой сессии: authenticated = false
        SessionResponse session = SessionSteps.getSession(sessionId);
        softly.check(() -> StepLogger.log("Проверить через API, что сессия завершена", () -> {
            assertThat(session.getAuthenticated()).isFalse();
        }));
    }
}
