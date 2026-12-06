package api.patient;

import api.generators.TestDates;
import api.models.CreatePatientRequest;
import api.models.PatientResponse;
import api.models.PersonRequest;
import api.models.TestPatient;
import api.models.ValidationError;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.CrudRequester;
import api.requests.steps.PatientSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import base.BaseTest;
import common.reporting.StepLogger;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

// Проверки данных при регистрации пациента: POST /patient.
// Запрос с ошибкой отправляется сырым CrudRequester-ом с ожидаемой ошибкой в ResponseSpecs.
// Если сервер всё же создаст пациента (201), CrudRequester запомнит его для очистки.
public class PatientValidationTest extends BaseTest {

    // Обязательное поле: подпись для отчёта, имя поля в ответе, как убрать поле из запроса, ожидаемая ошибка
    static Stream<Arguments> requiredFields() {
        return Stream.of(
                Arguments.of("имени", "names",
                        (Consumer<PersonRequest>) person -> person.setNames(null), ValidationError.NAME_REQUIRED),
                Arguments.of("пола", "gender",
                        (Consumer<PersonRequest>) person -> person.setGender(null), ValidationError.GENDER_REQUIRED));
    }

    @ParameterizedTest(name = "PAT-10: запрос без {0} отклоняется (400)")
    @MethodSource("requiredFields")
    @Tag("P1")
    public void patientWithoutRequiredFieldIsRejected(String label, String field,
                                                      Consumer<PersonRequest> removeField, ValidationError error) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();

        // ПУ-3: запрос со случайными данными и новым OpenMRS ID, из него убрано проверяемое поле
        CreatePatientRequest request = PatientSteps.createPatientRequest(spec);
        removeField.accept(request.getPerson());

        // Шаг 1. POST /patient без поля: ответ 400, ошибка указывает на отсутствующее поле
        new CrudRequester(spec, Endpoint.PATIENT, ResponseSpecs.requestReturnsFieldError(field, error.getMessage()))
                .post(request);

        // Шаг 2. Пациент не создан
        checkPatientNotCreated(spec, request);
    }

    @Test
    @Tag("P1")
    @DisplayName("PAT-10: пациент без даты рождения регистрируется (R15)")
    public void patientWithoutBirthdateIsCreated() {
        RequestSpecification spec = RequestSpecs.adminSpec();

        CreatePatientRequest request = PatientSteps.createPatientRequest(spec);
        request.getPerson().setBirthdate(null);

        // Шаг 3. POST /patient без даты рождения: ответ 201
        TestPatient patient = PatientSteps.createPatient(spec, request);

        PatientResponse saved = PatientSteps.getPatient(spec, patient.getUuid());
        softly.check(() -> StepLogger.log("Проверить, что пациент сохранён без даты рождения", () -> {
            assertThat(saved.getPerson().getBirthdate()).isNull();
        }));
    }

    @Test
    @Tag("P1")
    @DisplayName("PAT-11: дата рождения в будущем отклоняется (400)")
    public void birthdateInFutureIsRejected() {
        RequestSpecification spec = RequestSpecs.adminSpec();

        // Дата рождения «завтра» (R1: дата рождения не может быть в будущем)
        CreatePatientRequest request = PatientSteps.createPatientRequest(spec);
        request.getPerson().setBirthdate(TestDates.dateFromToday(1));

        // POST /patient: ответ 400 с ошибкой даты рождения
        new CrudRequester(spec, Endpoint.PATIENT,
                ResponseSpecs.requestReturnsFieldError("birthdate", ValidationError.DATE_IN_FUTURE.getMessage()))
                .post(request);

        checkPatientNotCreated(spec, request);
    }

    // Пациент не создан: по OpenMRS ID из запроса никто не находится.
    // Ищем по идентификатору, а не по фамилии, как в тест-плане: в запросе без имени фамилии нет,
    // а OpenMRS ID есть в любом запросе
    private void checkPatientNotCreated(RequestSpecification spec, CreatePatientRequest request) {
        String openMrsId = request.getIdentifiers().get(0).getIdentifier();
        List<PatientResponse> found = PatientSteps.searchByIdentifier(spec, openMrsId);
        softly.check(() -> StepLogger.log("Проверить, что пациент не создан", () -> {
            assertThat(found).isEmpty();
        }));
    }
}
