package common.extensions;

import api.configs.Config;
import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.WebDriverRunner;
import common.annotations.WithProxy;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.AnnotationSupport;

// Включает прокси Selenide для теста с @WithProxy (ПУ-8).
// В BaseUiTest подключён раньше AdminSessionExtension: браузер должен открыться уже с прокси.
public class ProxyExtension implements BeforeEachCallback, AfterEachCallback {

    private static final String GATEWAY = "gateway";

    @Override
    public void beforeEach(ExtensionContext context) {
        if (!withProxy(context)) {
            return;
        }
        Configuration.proxyEnabled = true;
        Configuration.proxyHost = Config.getProperty("uiProxyHost");

        // Пустой браузер: Selenide запускает его вместе с прокси.
        // Браузер открывает фронт по адресу http://gateway, а это имя известно только внутри сети Docker.
        // Прокси работает в JVM тестов, поэтому подсказываем ему, где gateway (локально — localhost:80)
        Selenide.open();
        WebDriverRunner.getSelenideProxy().getProxy().getHostNameResolver()
                .remapHost(GATEWAY, Config.getProperty("uiProxyGatewayHost"));
    }

    // Выполняется после @AfterEach BaseUiTest, то есть после закрытия браузера.
    // Configuration общая, поэтому прокси выключаем: следующему тесту он не нужен.
    // Другие UI-тесты в это время не идут: @WithProxy занимает настройку на запись
    @Override
    public void afterEach(ExtensionContext context) {
        if (withProxy(context)) {
            Configuration.proxyEnabled = false;
        }
    }

    private static boolean withProxy(ExtensionContext context) {
        return AnnotationSupport.isAnnotated(context.getTestMethod(), WithProxy.class)
                || AnnotationSupport.isAnnotated(context.getTestClass(), WithProxy.class);
    }
}
