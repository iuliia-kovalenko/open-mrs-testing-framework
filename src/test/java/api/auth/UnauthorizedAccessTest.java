package api.auth;

import api.generators.RandomData;
import api.models.PatientResponse;
import api.models.TestPatient;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.SearchRequester;
import api.requests.steps.PatientSteps;
import api.requests.steps.SessionSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import base.BaseTest;
import common.annotations.WithPatient;
import common.reporting.StepLogger;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// Запросы к данным пациента без действующей сессии: GET /patient?q={фамилия}.
// Ищем существующего пациента (ПУ-4), чтобы проверить, что в отклонённом ответе нет его данных.
// Запрос с ожидаемой ошибкой отправляется сырым SearchRequester-ом с ошибкой в ResponseSpecs
public class UnauthorizedAccessTest extends BaseTest {

    @Test
    @Tag("P1")
    @DisplayName("AUTH-05: поиск пациента без аутентификации отклоняется (401)")
    @WithPatient // ПУ-4: пациент, данные которого запрашиваем
    public void patientSearchWithoutAuthenticationIsRejected(TestPatient patient) {
        // GET /patient?q={фамилия} без аутентификации: ответ 401, данных пациента в ответе нет.
        // Тест-план допускает 401 или 403; пользователь не вошёл, поэтому проверяем именно 401
        String body = searchPatient(RequestSpecs.unauthSpec(), patient,
                ResponseSpecs.requestReturnsUnauthorized());
        checkNoPatientData(body, patient);
    }

    @Test
    @Tag("P1")
    @DisplayName("AUTH-06: запрос с недействительной или завершённой сессией отклоняется (401)")
    @WithPatient // ПУ-4: пациент, данные которого запрашиваем
    public void requestWithInvalidOrEndedSessionIsRejected(TestPatient patient) {
        // Шаг 1. GET /patient?q={фамилия} с произвольным JSESSIONID: ответ 401, данных пациента нет
        String bodyWithUnknownSession = searchPatient(RequestSpecs.sessionSpec(RandomData.getSessionId()), patient,
                ResponseSpecs.requestReturnsUnauthorized());
        checkNoPatientData(bodyWithUnknownSession, patient);

        // Шаг 2. ПУ-2: сессия admin. Пока она действует, пациент находится с её cookie —
        // значит, отказ после выхода вызван именно завершением сессии
        String sessionId = SessionSteps.loginAsAdmin().getSessionId();
        List<PatientResponse> found = PatientSteps.searchByName(RequestSpecs.sessionSpec(sessionId),
                patient.getFamilyName());
        softly.check(() -> StepLogger.log("Проверить, что до выхода пациент находится с cookie сессии", () -> {
            assertThat(found).extracting(PatientResponse::getUuid).containsExactly(patient.getUuid());
        }));

        // Завершить сессию (DELETE /session) и повторить запрос со старым cookie: ответ 401, данных пациента нет
        SessionSteps.logout(sessionId);
        String bodyAfterLogout = searchPatient(RequestSpecs.sessionSpec(sessionId), patient,
                ResponseSpecs.requestReturnsUnauthorized());
        checkNoPatientData(bodyAfterLogout, patient);
    }

    // Тело ответа строкой: при отказе сервер отвечает не JSON-ом пациентов, а ошибкой
    private static String searchPatient(RequestSpecification spec, TestPatient patient,
                                        ResponseSpecification responseSpec) {
        return new SearchRequester(spec, Endpoint.PATIENT, responseSpec)
                .search(Map.of("q", patient.getFamilyName()))
                .extract()
                .asString();
    }

    private void checkNoPatientData(String body, TestPatient patient) {
        softly.check(() -> StepLogger.log("Проверить, что в ответе нет данных пациента", () -> {
            assertThat(body).doesNotContain(patient.getUuid(), patient.getFamilyName(), patient.getOpenMrsId());
        }));
    }
}
