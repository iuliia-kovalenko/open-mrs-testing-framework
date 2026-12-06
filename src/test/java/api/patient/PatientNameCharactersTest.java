package api.patient;

import api.generators.RandomData;
import api.models.CreatePatientRequest;
import api.models.PatientResponse;
import api.models.TestPatient;
import api.requests.steps.PatientSteps;
import api.specs.RequestSpecs;
import base.BaseTest;
import common.reporting.StepLogger;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

// Необычные символы в имени пациента: регистрация POST /patient, чтение GET /patient/{uuid}, поиск GET /patient?q=
public class PatientNameCharactersTest extends BaseTest {

    // Фамилии из тест-плана для PAT-07: подпись для отчёта и фамилия
    static Stream<Arguments> familyNamesWithPunctuationAndDiacritics() {
        return Stream.of(
                Arguments.of("апостроф", "O'Brien"),
                Arguments.of("дефис и умлаут", "Müller-Smith"),
                Arguments.of("седиль", "François"));
    }

    @ParameterizedTest(name = "PAT-07: фамилия {1} ({0}) сохраняется и находится поиском")
    @MethodSource("familyNamesWithPunctuationAndDiacritics")
    @Tag("P1")
    public void familyNameWithSpecialCharactersIsSavedAndFound(String label, String familyNameBase) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();

        // Уникальный суффикс: поиск по фамилии не должен находить пациентов других тестов
        String familyName = familyNameBase + RandomData.getUniqueSuffix();
        CreatePatientRequest request = PatientSteps.createPatientRequest(spec);
        request.getPerson().getNames().get(0).setFamilyName(familyName);

        // Шаг 1. POST /patient: ответ 201
        TestPatient patient = PatientSteps.createPatient(spec, request);

        // Шаг 2. GET /patient?q={фамилия}: пациент находится, фамилия возвращается без искажений
        List<PatientResponse> found = PatientSteps.searchByName(spec, familyName);
        softly.check(() -> StepLogger.log("Проверить, что пациент находится поиском по фамилии " + familyName, () -> {
            assertThat(found).extracting(PatientResponse::getUuid).containsExactly(patient.getUuid());
        }));
        PatientResponse saved = PatientSteps.getPatient(spec, patient.getUuid());
        softly.check(() -> StepLogger.log("Проверить, что фамилия сохранена без искажений", () -> {
            assertThat(saved.getPerson().getPreferredName().getFamilyName()).isEqualTo(familyName);
        }));
    }
}
