package api.requests.steps;

import api.models.SystemSettingResponse;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.ValidatedSearchRequester;
import api.specs.ResponseSpecs;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

// Настройки сервера: GET /systemsetting
public class SystemSettingSteps {

    // Поиск по q находит настройки, в имени которых есть строка, поэтому берём точное совпадение.
    // v=full: без него в ответе нет значения
    public static String getValue(RequestSpecification spec, String property) {
        return new ValidatedSearchRequester<SystemSettingResponse>(spec, Endpoint.SYSTEM_SETTING,
                ResponseSpecs.requestReturnsOk())
                .search(Map.of("q", property, "v", "full"))
                .stream()
                .filter(setting -> setting.getProperty().equals(property))
                .map(SystemSettingResponse::getValue)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("На стенде нет настройки " + property));
    }
}
