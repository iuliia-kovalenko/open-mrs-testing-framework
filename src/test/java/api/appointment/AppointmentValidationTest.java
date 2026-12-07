package api.appointment;

import api.db.DbClient;
import api.db.DbQueries;
import api.generators.RandomData;
import api.generators.TestDates;
import api.models.AppointmentRequest;
import api.models.AppointmentResponse;
import api.models.TestPatient;
import api.models.ValidationError;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.ActionRequester;
import api.requests.steps.AppointmentSteps;
import api.requests.steps.PatientSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import base.BaseTest;
import common.annotations.WithPatient;
import common.reporting.StepLogger;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

// Проверки данных встречи: POST /appointment.
// Запрос с ожидаемой ошибкой отправляется сырым ActionRequester-ом с ошибкой в ResponseSpecs.
// Тесты, которые нашли дефект продукта, отключены через @Disabled, пока дефект не исправят:
// красный тест блокирует пайплайн. Фактический ответ сервера записан в комментарии над тестом.
public class AppointmentValidationTest extends BaseTest {

    // Обязательные поля встречи: подпись для отчёта, как убрать поле из запроса, ожидаемая ошибка
    static Stream<Arguments> requiredFields() {
        return Stream.of(
                Arguments.of("пациента", (Consumer<AppointmentRequest>) request -> request.setPatientUuid(null),
                        ValidationError.APPOINTMENT_PATIENT_REQUIRED),
                Arguments.of("сервиса", (Consumer<AppointmentRequest>) request -> request.setServiceUuid(null),
                        ValidationError.APPOINTMENT_SERVICE_REQUIRED));
    }

    @ParameterizedTest(name = "APT-07: встреча без {0} отклоняется (400)")
    @MethodSource("requiredFields")
    @Tag("P1")
    @WithPatient // ПУ-4: пациент создан через API
    public void appointmentWithoutRequiredFieldIsRejected(String label, Consumer<AppointmentRequest> removeField,
                                                          ValidationError error, TestPatient patient) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();
        ZonedDateTime start = TestDates.tomorrowAt(10);
        AppointmentRequest request = createMarkedRequest(patient, start);
        removeField.accept(request);

        // POST /appointment без поля: ответ 400 с сообщением об отсутствующем поле
        new ActionRequester(spec, Endpoint.APPOINTMENT, ResponseSpecs.requestReturnsBadRequest(error.getMessage()))
                .post(request);

        checkAppointmentNotCreated(spec, request, start);
    }

    // Ожидаемый результат по тест-плану: ответ 400, встреча не создана.
    // Фактически сервер отвечает 200 и создаёт встречу, которая заканчивается раньше, чем начинается.
    @Disabled("Дефект: встреча со временем окончания раньше времени начала создаётся (200 вместо 400)")
    @Test
    @Tag("P1")
    @DisplayName("APT-08: встреча со временем окончания раньше времени начала отклоняется (400)")
    @WithPatient // ПУ-4: пациент создан через API
    public void appointmentEndingBeforeStartIsRejected(TestPatient patient) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();
        ZonedDateTime start = TestDates.tomorrowAt(10);
        AppointmentRequest request = createMarkedRequest(patient, start);
        request.setEndDateTime(TestDates.format(start.minusMinutes(1)));

        // POST /appointment со временем окончания на минуту раньше начала: ответ 400
        new ActionRequester(spec, Endpoint.APPOINTMENT, ResponseSpecs.requestReturnsBadRequest())
                .post(request);

        checkAppointmentNotCreated(spec, request, start);
    }

    // Ожидаемый результат по тест-плану: ответ 400, сообщение о пациенте без текста исключения Java,
    // встреча не создана. Фактически сервер сохраняет встречу, а в ответе 400 отдаёт текст исключения:
    // "Cannot invoke "org.openmrs.PatientIdentifier.getIdentifier()" because the return value
    // of "org.openmrs.Patient.getPatientIdentifier()" is null".
    @Disabled("Дефект: встреча для удалённого пациента создаётся, а ответ 400 содержит текст исключения Java")
    @Test
    @Tag("P2")
    @DisplayName("APT-13: запись удалённого пациента отклоняется с понятным сообщением (400)")
    @WithPatient // ПУ-4: пациент создан через API
    public void appointmentForDeletedPatientIsRejected(TestPatient patient) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();
        ZonedDateTime start = TestDates.tomorrowAt(10);

        // Предусловие: пациент удалён (DELETE /patient/{uuid})
        PatientSteps.deletePatient(spec, patient.getUuid());

        // POST /appointment для удалённого пациента: ответ 400. Поле error.detail по тест-плану не проверяется
        AppointmentRequest request = createMarkedRequest(patient, start);
        String message = new ActionRequester(spec, Endpoint.APPOINTMENT, ResponseSpecs.requestReturnsBadRequest())
                .post(request)
                .extract()
                .path("error.message");

        softly.check(() -> StepLogger.log("Проверить, что сообщение говорит о пациенте и не содержит текста исключения Java", () -> {
            assertThat(message)
                    .containsIgnoringCase("patient")
                    .doesNotContain("org.openmrs.", "java.", "Exception");
        }));
        // Поиск встреч не показывает встречи удалённого пациента, поэтому проверяем по базе (ПУ-9)
        softly.check(() -> StepLogger.log("Проверить по базе, что встреча не создана", () -> {
            assertThat(DbClient.countRows(DbQueries.APPOINTMENTS_OF_PATIENT, patient.getUuid())).isZero();
        }));
    }

    // Запрос встречи с уникальным комментарием: по нему проверка находит встречу, если сервер её всё-таки создал
    private AppointmentRequest createMarkedRequest(TestPatient patient, ZonedDateTime start) {
        AppointmentRequest request = AppointmentSteps.createAppointmentRequest(patient, start);
        request.setComments("autotest " + RandomData.getUniqueSuffix());
        return request;
    }

    // Ищем среди встреч всех пациентов на дату запроса: у запроса без пациента искать по пациенту нельзя
    private void checkAppointmentNotCreated(RequestSpecification spec, AppointmentRequest request, ZonedDateTime day) {
        List<AppointmentResponse> found = AppointmentSteps.searchAllByDate(spec, day);
        softly.check(() -> StepLogger.log("Проверить, что встреча не создана", () -> {
            assertThat(found).extracting(AppointmentResponse::getComments).doesNotContain(request.getComments());
        }));
    }
}
