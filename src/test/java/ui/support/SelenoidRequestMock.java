package ui.support;

import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.WebDriverRunner;
import org.openqa.selenium.devtools.Command;
import org.openqa.selenium.devtools.Connection;
import org.openqa.selenium.devtools.Event;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.remote.http.ClientConfig;
import org.openqa.selenium.remote.http.HttpClient;

import java.net.URI;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static java.nio.charset.StandardCharsets.UTF_8;

public final class SelenoidRequestMock implements AutoCloseable {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final Connection connection;
    private final AtomicBoolean intercepted = new AtomicBoolean();

    private SelenoidRequestMock(Connection connection) {
        this.connection = connection;
    }

    public static SelenoidRequestMock failPost(String path) {
        RemoteWebDriver browser = (RemoteWebDriver) WebDriverRunner.getWebDriver();
        URI remote = URI.create(Configuration.remote);
        String scheme = "https".equals(remote.getScheme()) ? "wss" : "ws";
        String websocketUrl = scheme + "://" + remote.getAuthority()
                + "/devtools/" + browser.getSessionId() + "/page";

        HttpClient client = HttpClient.Factory.createDefault().createClient(
                ClientConfig.defaultConfig().baseUri(remote));
        Connection connection;
        try {
            connection = new Connection(client, websocketUrl);
        } catch (RuntimeException exception) {
            client.close();
            throw exception;
        }
        SelenoidRequestMock mock = new SelenoidRequestMock(connection);
        try {
            mock.interceptPost(path);
            return mock;
        } catch (RuntimeException exception) {
            mock.connection.close();
            throw exception;
        }
    }

    private void interceptPost(String path) {
        // CDP перехватывает запрос до отправки на backend. URL с query-параметрами тоже подходит.
        connection.addListener(new Event<Map<?, ?>>("Fetch.requestPaused", input -> input.read(Map.class)), (sequence, event) -> {
            String requestId = (String) event.get("requestId");
            Map<?, ?> request = (Map<?, ?>) event.get("request");
            URI url = URI.create((String) request.get("url"));
            if ("POST".equals(request.get("method")) && path.equals(url.getPath())) {
                intercepted.set(true);
                String body = Base64.getEncoder().encodeToString(
                        "{\"error\":{\"message\":\"Unable to save encounter\"}}".getBytes(UTF_8));
                send("Fetch.fulfillRequest", Map.of(
                        "requestId", requestId,
                        "responseCode", 500,
                        "responseHeaders", List.of(Map.of("name", "Content-Type", "value", "application/json")),
                        "body", body));
            } else {
                send("Fetch.continueRequest", Map.of("requestId", requestId));
            }
        });
        send("Fetch.enable", Map.of("patterns", List.of(Map.of("urlPattern", "*" + path + "*"))));
    }

    public boolean wasIntercepted() {
        return intercepted.get();
    }

    @Override
    public void close() {
        try {
            send("Fetch.disable", Map.of());
        } finally {
            connection.close();
        }
    }

    private void send(String method, Map<String, Object> parameters) {
        connection.sendAndWait(null, new Command<>(method, parameters), TIMEOUT);
    }
}
