package ui;

import api.configs.Config;
import base.BaseTest;
import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.Selenide;
import common.extensions.AdminSessionExtension;
import common.extensions.BrowserMatchExtension;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Map;

// Основа UI-тестов: браузер в Selenoid, вход по @AdminSession, пропуск по @Browsers.
// Данные (@WithPatient и т. д.) и очистка — как в API-тестах, из BaseTest.
@ExtendWith({
        AdminSessionExtension.class,
        BrowserMatchExtension.class
})
public class BaseUiTest extends BaseTest {

    @BeforeAll
    public static void setupSelenoid() {
        Configuration.remote = Config.getProperty("uiRemote");
        Configuration.baseUrl = Config.getProperty("uiBaseUrl");
        Configuration.browser = Config.getProperty("browser");
        Configuration.browserSize = Config.getProperty("browserSize");

        // VNC — смотреть браузер в Selenoid UI (http://localhost:6567), log — логи браузера там же
        Configuration.browserCapabilities.setCapability("selenoid:options",
                Map.of("enableVNC", true, "enableLog", true));
    }

    @AfterEach
    public void closeBrowser() {
        Selenide.closeWebDriver();
    }
}
