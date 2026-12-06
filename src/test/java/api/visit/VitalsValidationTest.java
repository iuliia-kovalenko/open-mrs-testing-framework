package api.visit;

import api.models.ObsResponse;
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

    // Показатель не сохранён: у нового пациента показателей нет
    private void checkObservationsNotSaved(RequestSpecification spec, TestPatient patient) {
        List<ObsResponse> observations = EncounterSteps.getObservations(spec, patient.getUuid());
        softly.check(() -> StepLogger.log("Проверить, что показатель не сохранён", () -> {
            assertThat(observations).isEmpty();
        }));
    }
}
