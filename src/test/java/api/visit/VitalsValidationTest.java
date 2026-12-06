package api.visit;

import api.models.ObsResponse;
import api.models.ReferenceRangeResponse;
import api.models.TestPatient;
import api.models.ValidationError;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.CrudRequester;
import api.requests.steps.EncounterSteps;
import api.requests.steps.ReferenceSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import base.BaseTest;
import common.annotations.WithPatient;
import common.reporting.StepLogger;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

// Проверки значений показателей: POST /obs.
// Показатель отправляется отдельно, без приёма: так проверяется само значение.
// Значение с ошибкой отправляется сырым CrudRequester-ом с ожидаемой ошибкой в ResponseSpecs.
public class VitalsValidationTest extends BaseTest {

    // Физиологически невозможные значения: подпись для отчёта, понятие, значение, ожидаемая ошибка
    static Stream<Arguments> impossibleValues() {
        return Stream.of(
                Arguments.of("температура 60 °C", ReferenceSteps.TEMPERATURE_CONCEPT, 60.0, ValidationError.VALUE_TOO_HIGH),
                Arguments.of("пульс −5", ReferenceSteps.PULSE_CONCEPT, -5.0, ValidationError.VALUE_TOO_LOW));
    }

    @ParameterizedTest(name = "VIS-07: {0} отклоняется (400)")
    @MethodSource("impossibleValues")
    @Tag("P1")
    @WithPatient // ПУ-4: пациент создан через API
    public void impossibleValueIsRejected(String label, String concept, double value,
                                          ValidationError error, TestPatient patient) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();

        // POST /obs с невозможным значением: ответ 400, ошибка в поле значения
        new CrudRequester(spec, Endpoint.OBS,
                ResponseSpecs.requestReturnsFieldError("valueNumeric", error.getMessage()))
                .post(EncounterSteps.createObsRequest(patient.getUuid(), concept, value));

        checkObservationsNotSaved(spec, patient);
    }

    // Границы температуры: подпись для отчёта, какую границу взять из диапазона,
    // сдвиг за границу и ожидаемая ошибка
    static Stream<Arguments> temperatureBounds() {
        return Stream.of(
                Arguments.of("верхняя", (Function<ReferenceRangeResponse, Double>) ReferenceRangeResponse::getHiAbsolute,
                        0.1, ValidationError.VALUE_TOO_HIGH),
                Arguments.of("нижняя", (Function<ReferenceRangeResponse, Double>) ReferenceRangeResponse::getLowAbsolute,
                        -0.1, ValidationError.VALUE_TOO_LOW));
    }

    // Отклонение от тест-плана: план берёт границы из GET /concept/{uuid}?v=full, но там старые границы
    // понятия (25–43). Сервер проверяет значение по диапазону для пациента с учётом возраста
    // (у взрослого 25–47), поэтому границы берём оттуда же: GET /conceptreferencerange.
    @ParameterizedTest(name = "VIS-08: {0} граница температуры принимается, значение за ней отклоняется")
    @MethodSource("temperatureBounds")
    @Tag("P1")
    @WithPatient // ПУ-4: пациент создан через API
    public void temperatureBoundIsAccepted(String label, Function<ReferenceRangeResponse, Double> bound,
                                           double beyond, ValidationError error, TestPatient patient) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();

        // Шаг 1. Граница температуры для этого пациента
        double boundValue = bound.apply(
                EncounterSteps.getReferenceRange(spec, ReferenceSteps.TEMPERATURE_CONCEPT, patient.getUuid()));

        // Шаг 2. Значение, равное границе, сохраняется: ответ 201
        EncounterSteps.recordObs(spec, patient.getUuid(), ReferenceSteps.TEMPERATURE_CONCEPT, boundValue);

        // Шаг 3. Значение на 0,1 за границей: ответ 400, ошибка в поле значения
        new CrudRequester(spec, Endpoint.OBS,
                ResponseSpecs.requestReturnsFieldError("valueNumeric", error.getMessage()))
                .post(EncounterSteps.createObsRequest(patient.getUuid(), ReferenceSteps.TEMPERATURE_CONCEPT,
                        boundValue + beyond));

        List<ObsResponse> observations = EncounterSteps.getObservations(spec, patient.getUuid());
        softly.check(() -> StepLogger.log("Проверить, что сохранено только значение на границе", () -> {
            assertThat(observations).extracting(ObsResponse::getValue).containsExactly(boundValue);
        }));
    }

    // Показатель не сохранён: у нового пациента показателей нет
    private void checkObservationsNotSaved(RequestSpecification spec, TestPatient patient) {
        List<ObsResponse> observations = EncounterSteps.getObservations(spec, patient.getUuid());
        softly.check(() -> StepLogger.log("Проверить, что показатель не сохранён", () -> {
            assertThat(observations).isEmpty();
        }));
    }
}
