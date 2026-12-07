package api.requests.steps;

import api.models.SessionLocationRequest;
import api.models.SessionResponse;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.ActionRequester;
import api.requests.skeleton.requests.SessionRequester;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import common.reporting.StepLogger;

public class SessionSteps {

    public static SessionResponse getSession(String sessionId) {
        return new SessionRequester(RequestSpecs.sessionSpec(sessionId),
                Endpoint.SESSION, ResponseSpecs.requestReturnsOk())
                .get().extract().as(SessionResponse.class);
    }

    // ПУ-7, часть API: сессия пользователя с выбранной локацией Outpatient Clinic.
    // Возвращает JSESSIONID — его кладём в браузер, и UI открывается уже после входа и выбора локации.
    public static String createSessionWithLocation(String username, String password) {
        return StepLogger.log("Открыть сессию с локацией Outpatient Clinic", () -> {
            String sessionId = new SessionRequester(
                    RequestSpecs.authAsUser(username, password),
                    Endpoint.SESSION,
                    ResponseSpecs.requestReturnsOk())
                    .get()
                    .extract()
                    .cookie("JSESSIONID");

            new ActionRequester(
                    RequestSpecs.sessionSpec(sessionId),
                    Endpoint.SESSION,
                    ResponseSpecs.requestReturnsOk())
                    .post(new SessionLocationRequest(ReferenceSteps.getLocationUuid()));

            return sessionId;
        });
    }
}
