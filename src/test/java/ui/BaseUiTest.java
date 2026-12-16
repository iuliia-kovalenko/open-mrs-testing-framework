package ui;

import api.configs.Config;
import base.BaseTest;
import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.logevents.SelenideLogger;
import common.annotations.WithProxy;
import common.extensions.AdminSessionExtension;
import common.extensions.BrowserMatchExtension;
import common.extensions.ProxyExtension;
import io.qameta.allure.selenide.AllureSelenide;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.parallel.ResourceAccessMode;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.util.Map;

// Основа UI-тестов: браузер в Selenoid, вход по @AdminSession, пропуск по @Browsers, прокси по @WithProxy,
// шаги Selenide в Allure. Данные (@WithPatient и т. д.) и очистка — как в API-тестах, из BaseTest.
// ProxyExtension стоит раньше AdminSessionExtension: браузер с прокси должен открыться до входа.
// UI-тесты занимают настройку прокси Selenide на чтение: при параллельном запуске они идут одновременно,
// а тест с @WithProxy, который её меняет, — только когда других UI-тестов нет (см. WithProxy)
@ExtendWith({
        ProxyExtension.class,
        AdminSessionExtension.class,
        BrowserMatchExtension.class
})
@ResourceLock(value = WithProxy.SELENIDE_PROXY, mode = ResourceAccessMode.READ)
public class BaseUiTest extends BaseTest {

    private static final String ALLURE_LISTENER = "AllureSelenide";

    // Настройки Selenide (Configuration) общие для всех потоков, поэтому задаём их один раз — при загрузке класса.
    // JVM выполняет static-блок один раз, до первого UI-теста в любом потоке
    // (в @BeforeAll их бы одновременно меняли несколько тестовых классов).
    static {
        Configuration.remote = Config.getProperty("uiRemote");
        Configuration.baseUrl = Config.getProperty("uiBaseUrl");
        Configuration.browser = Config.getProperty("browser");
        Configuration.browserSize = Config.getProperty("browserSize");
        Configuration.timeout = Long.parseLong(Config.getProperty("uiTimeout"));

        // VNC — смотреть браузер в Selenoid UI (http://localhost:6567), log — логи браузера там же
        Configuration.browserCapabilities.setCapability("selenoid:options",
                Map.of("enableVNC", true, "enableLog", true));
    }

    // Действия и проверки Selenide — шагами в отчёте Allure, при падении шага прикладывается скриншот.
    // SelenideLogger хранит слушателей отдельно для каждого потока, поэтому подключаем перед каждым тестом
    // в его потоке (так будет работать и при параллельном запуске) и снимаем после теста.
    @BeforeEach
    public void addAllureSelenideListener() {
        SelenideLogger.addListener(ALLURE_LISTENER,
                new AllureSelenide().screenshots(true).savePageSource(false));
    }

    // Слушателя снимаем до закрытия браузера: закрытие — не шаг теста, в отчёте оно не нужно
    @AfterEach
    public void closeBrowser() {
        SelenideLogger.removeListener(ALLURE_LISTENER);
        Selenide.closeWebDriver();
    }
}
