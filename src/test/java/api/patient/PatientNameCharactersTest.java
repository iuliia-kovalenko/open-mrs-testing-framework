package api.patient;

import api.generators.RandomData;
import api.models.CreatePatientRequest;
import api.models.PatientResponse;
import api.models.PersonNameResponse;
import api.models.TestPatient;
import api.requests.steps.PatientSteps;
import api.specs.RequestSpecs;
import base.BaseTest;
import common.annotations.WithPatient;
import common.reporting.StepLogger;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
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

    // Входные данные PAT-08 из тест-плана
    private static final String HTML_NAME = "<script>alert(1)</script>";
    // Так сервер хранит HTML_NAME по правилу R5: угловые скобки заменены HTML-сущностями
    private static final String ESCAPED_HTML_NAME = "&lt;script&gt;alert(1)&lt;/script&gt;";
    private static final String SQL_NAME = "Robert'); DROP TABLE patient;--";

    @Test
    @Tag("P1")
    @DisplayName("PAT-08: HTML и SQL в имени сохраняются как текст и не исполняются")
    @WithPatient // ПУ-4: другой пациент, которого ищем после запросов с HTML и SQL
    public void htmlAndSqlInNameAreSavedAsText(TestPatient otherPatient) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();

        // Шаг 1. Пациент с именем <script>alert(1)</script>: ответ 201
        CreatePatientRequest htmlRequest = PatientSteps.createPatientRequest(spec);
        htmlRequest.getPerson().getNames().get(0).setGivenName(HTML_NAME);
        TestPatient htmlPatient = PatientSteps.createPatient(spec, htmlRequest);

        // Шаг 2. Пациент с фамилией Robert'); DROP TABLE patient;--: ответ 201
        CreatePatientRequest sqlRequest = PatientSteps.createPatientRequest(spec);
        sqlRequest.getPerson().getNames().get(0).setFamilyName(SQL_NAME);
        TestPatient sqlPatient = PatientSteps.createPatient(spec, sqlRequest);

        // Шаг 3. Получить обоих пациентов: HTML сохранён экранированным, SQL — как обычный текст
        PersonNameResponse htmlName = PatientSteps.getPatient(spec, htmlPatient.getUuid()).getPerson().getPreferredName();
        softly.check(() -> StepLogger.log("Проверить, что HTML в имени сохранён экранированным", () -> {
            assertThat(htmlName.getGivenName()).isEqualTo(ESCAPED_HTML_NAME);
        }));
        PersonNameResponse sqlName = PatientSteps.getPatient(spec, sqlPatient.getUuid()).getPerson().getPreferredName();
        softly.check(() -> StepLogger.log("Проверить, что SQL в фамилии сохранён как текст", () -> {
            assertThat(sqlName.getFamilyName()).isEqualTo(SQL_NAME);
        }));

        // Поиск другого пациента: запрос выполняется без ошибок (ответ 200 проверяет Steps), пациент находится
        List<PatientResponse> found = PatientSteps.searchByName(spec, otherPatient.getFamilyName());
        softly.check(() -> StepLogger.log("Проверить, что другой пациент находится поиском", () -> {
            assertThat(found).extracting(PatientResponse::getUuid).containsExactly(otherPatient.getUuid());
        }));
    }

    // Имена для PAT-09: подпись для отчёта и имя. Эмодзи занимает 4 байта в UTF-8,
    // поэтому сохраняется без искажений, только если база хранит текст в utf8mb4 (правило R6)
    static Stream<Arguments> unicodeNames() {
        return Stream.of(
                Arguments.of("иероглифы", "王小明"),
                Arguments.of("эмодзи", "Anna😀"));
    }

    @ParameterizedTest(name = "PAT-09: имя {1} ({0}) сохраняется без искажений")
    @MethodSource("unicodeNames")
    @Tag("P2")
    public void unicodeNameIsSaved(String label, String givenName) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();

        // Шаги 1–2. POST /patient с этим именем: ответ 201
        CreatePatientRequest request = PatientSteps.createPatientRequest(spec);
        request.getPerson().getNames().get(0).setGivenName(givenName);
        TestPatient patient = PatientSteps.createPatient(spec, request);

        // Шаг 3. Получить пациента: имя совпадает с отправленным
        PatientResponse saved = PatientSteps.getPatient(spec, patient.getUuid());
        softly.check(() -> StepLogger.log("Проверить, что имя сохранено без искажений", () -> {
            assertThat(saved.getPerson().getPreferredName().getGivenName()).isEqualTo(givenName);
        }));
    }
}
