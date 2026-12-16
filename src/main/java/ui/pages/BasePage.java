package ui.pages;

import api.configs.Config;
import api.requests.steps.SessionSteps;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.WebDriverRunner;
import common.reporting.StepLogger;
import org.openqa.selenium.Cookie;
import ui.elements.BaseElement;

import java.util.List;
import java.util.function.Function;

import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$$;

// Общее для всех страниц. url() — путь страницы относительно uiBaseUrl (http://gateway/openmrs/spa).
//
// Каждый публичный метод страницы — один шаг Allure с понятным названием (StepLogger.log).
// Действия и проверки Selenide (allure-selenide) попадают внутрь этого шага: в отчёте сверху читается
// сценарий, а локаторы видны, только если шаг раскрыть.
public abstract class BasePage<T extends BasePage<T>> {

    protected final ElementsCollection snackbars = $$(".omrs-snackbars-container .cds--actionable-notification");

    private static final String SESSION_COOKIE = "JSESSIONID";

    public abstract String url();

    // Название страницы в шагах отчёта: «Открыть <pageName>»
    protected abstract String pageName();

    // В nbank Selenide.open(url, Class) создаёт новый объект страницы. Здесь у страниц бывают параметры
    // (UUID пациента в url карты), поэтому открываем url и возвращаем этот же объект.
    public T open() {
        StepLogger.log("Открыть " + pageName(), () -> {
            Selenide.open(url());
        });
        return (T) this;
    }

    public <P extends BasePage<P>> P getPage(Class<P> pageClass) {
        return Selenide.page(pageClass);
    }

    // Всплывающее уведомление OpenMRS после действия (аналог checkAlertMessageAndAccept в nbank)
    public T checkSnackbar(Snackbar snackbar) {
        StepLogger.log("Проверить уведомление «" + snackbar.getMessage() + "»", () -> {
            snackbars.findBy(text(snackbar.getMessage())).shouldBe(visible);
        });
        return (T) this;
    }

    // Уведомления нет: например, об успешном сохранении, когда сервер ответил ошибкой
    public T checkNoSnackbar(Snackbar snackbar) {
        StepLogger.log("Проверить, что уведомления «" + snackbar.getMessage() + "» нет", () -> {
            snackbars.findBy(text(snackbar.getMessage())).shouldNot(exist);
        });
        return (T) this;
    }

    // Вход без формы входа (ПУ-7). В nbank токен кладётся в localStorage, а OpenMRS хранит вход
    // в серверной сессии: браузеру достаточно cookie JSESSIONID сессии, открытой через API с выбранной локацией.
    public static void authAsUser(String username, String password) {
        String sessionId = SessionSteps.createSessionWithLocation(username, password);

        // Cookie можно добавить только на открытой странице того же сайта. favicon — самая лёгкая страница фронта
        Selenide.open("/favicon.ico");
        addSessionCookie(sessionId);
    }

    public static void authAsAdmin() {
        authAsUser(Config.getProperty("admin.username"), Config.getProperty("admin.password"));
    }

    // Повторный вход admin без перехода на другую страницу: открытая форма с введёнными данными остаётся
    public static void loginAgainAsAdmin() {
        StepLogger.log("Войти повторно под admin, не уходя со страницы", () -> {
            addSessionCookie(SessionSteps.createSessionWithLocation(
                    Config.getProperty("admin.username"), Config.getProperty("admin.password")));
        });
    }

    // JSESSIONID браузера — чтобы проверить его сессию через API (GET /session)
    public static String getBrowserSessionId() {
        return WebDriverRunner.getWebDriver().manage().getCookieNamed(SESSION_COOKIE).getValue();
    }

    // Без cookie сервер не узнаёт браузер: для него сессия закончилась
    public static void deleteSessionCookie() {
        StepLogger.log("Удалить cookie сессии в браузере", () -> {
            WebDriverRunner.getWebDriver().manage().deleteCookieNamed(SESSION_COOKIE);
        });
    }

    // Path=/openmrs — как у cookie, которую ставит сам сервер
    private static void addSessionCookie(String sessionId) {
        WebDriverRunner.getWebDriver().manage().addCookie(new Cookie(SESSION_COOKIE, sessionId, "/openmrs"));
    }

    protected <E extends BaseElement> List<E> generatePageElements(
            ElementsCollection elementsCollection,
            Function<SelenideElement, E> constructor) {
        return elementsCollection.stream().map(constructor).toList();
    }
}
