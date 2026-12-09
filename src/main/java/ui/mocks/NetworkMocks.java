package ui.mocks;

import com.codeborne.selenide.WebDriverRunner;
import com.codeborne.selenide.proxy.MockResponseFilter;
import com.codeborne.selenide.proxy.RequestMatcher.HttpMethod;
import common.reporting.StepLogger;
import org.openqa.selenium.remote.http.Contents;
import org.openqa.selenium.remote.http.HttpResponse;

import java.net.URI;

import static com.codeborne.selenide.proxy.RequestMatchers.urlMatcher;

// ПУ-8: подмена ответа сервера через прокси Selenide. Работает только в тесте с @WithProxy.
// Подменённый запрос до сервера не доходит: прокси сам отвечает браузеру заданным кодом и телом.
public class NetworkMocks {

    private NetworkMocks() {
    }

    // На запрос method, путь которого заканчивается на urlEnd (например "/appointment"), ответить status с телом body
    public static void respondWith(HttpMethod method, String urlEnd, int status, String body) {
        StepLogger.log("Подменить ответ на " + method + " " + urlEnd + ": " + status, () -> {
            // Content-Type как у настоящего ответа сервера: без него интерфейс не разбирает тело ошибки
            mocker().mockResponse(method + " " + urlEnd,
                    urlMatcher(method, url -> URI.create(url).getPath().endsWith(urlEnd)),
                    () -> new HttpResponse()
                            .setStatus(status)
                            .setHeader("Content-Type", "application/json;charset=UTF-8")
                            .setContent(Contents.utf8String(body)));
        });
    }

    // Убрать все подмены: дальше запросы снова идут на сервер
    public static void reset() {
        StepLogger.log("Отключить подмену ответов сервера", () -> {
            mocker().resetAll();
        });
    }

    private static MockResponseFilter mocker() {
        return WebDriverRunner.getSelenideProxy().responseMocker();
    }
}
