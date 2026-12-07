package api.requests.steps;

import api.configs.Config;
import api.models.SessionLocationRequest;
import api.models.SessionResponse;
import api.models.UserSession;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.ActionRequester;
import api.requests.skeleton.requests.SessionRequester;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import common.reporting.StepLogger;
import io.restassured.response.ValidatableResponse;

public class SessionSteps {

    // Вход: GET /session с Basic-аутентификацией. При неверном пароле сервер отвечает 200
    // с authenticated = false, поэтому проверку входа делает тест
    public static UserSession login(String username, String password) {
        return StepLogger.log("Войти под пользователем " + username, () -> {
            ValidatableResponse response = new SessionRequester(RequestSpecs.authAsUser(username, password),
                    Endpoint.SESSION, ResponseSpecs.requestReturnsOk())
                    .get();
            return new UserSession(response.extract().cookie("JSESSIONID"),
                    response.extract().as(SessionResponse.class).getAuthenticated());
        });
    }

    // ПУ-2: сессия admin
    public static UserSession loginAsAdmin() {
        return login(Config.getProperty("admin.username"), Config.getProperty("admin.password"));
    }

    // Выход: DELETE /session с cookie сессии, ответ 204
    public static void logout(String sessionId) {
        StepLogger.log("Завершить сессию", () -> new SessionRequester(RequestSpecs.sessionSpec(sessionId),
                Endpoint.SESSION, ResponseSpecs.requestReturnsNoContent())
                .delete());
    }

    // Сессия по cookie: вошёл ли пользователь и какая локация выбрана. Так UI-тесты проверяют вход и выход
    public static SessionResponse getSession(String sessionId) {
        return new SessionRequester(RequestSpecs.sessionSpec(sessionId), Endpoint.SESSION,
                ResponseSpecs.requestReturnsOk())
                .get()
                .extract()
                .as(SessionResponse.class);
    }

    // ПУ-7, часть API: сессия пользователя с выбранной локацией Outpatient Clinic.
    // Возвращает JSESSIONID — его кладём в браузер, и UI открывается уже после входа и выбора локации.
    public static String createSessionWithLocation(String username, String password) {
        return StepLogger.log("Открыть сессию с локацией Outpatient Clinic", () -> {
            String sessionId = login(username, password).getSessionId();

            new ActionRequester(
                    RequestSpecs.sessionSpec(sessionId),
                    Endpoint.SESSION,
                    ResponseSpecs.requestReturnsOk())
                    .post(new SessionLocationRequest(ReferenceSteps.getLocationUuid()));

            return sessionId;
        });
    }
}
