package api.patient;

import base.BaseTest;
import io.restassured.specification.RequestSpecification;
import api.generators.RandomData;
import api.models.CreatePatientRequest;
import api.models.PatientResponse;
import api.models.TestPatient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import common.reporting.StepLogger;
import api.requests.steps.PatientSteps;
import api.specs.RequestSpecs;
import common.annotations.WithPatient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class PatientSearchTest extends BaseTest {

    @Test
    @Tag("P0")
    @DisplayName("SRCH-02: поиск пациента по OpenMRS ID")
    @WithPatient // ПУ-4: пациент создан через API
    public void patientFoundByIdentifier(TestPatient patient) {

        RequestSpecification spec = RequestSpecs.adminSpec();

        List<PatientResponse> found = PatientSteps.searchByIdentifier(spec, patient.getOpenMrsId());

        softly.check(() -> StepLogger.log("Проверить, что найден ровно один пациент", () -> {
            assertThat(found).hasSize(1);}));
        softly.check(() -> StepLogger.log("Проверить соответствие UUID найденного пациента", () -> {
            assertThat(found).extracting(PatientResponse::getUuid).containsExactly(patient.getUuid());}));
    }

    @Test
    @Tag("P1")
    @DisplayName("SRCH-03: поиск по части фамилии без учёта регистра")
    @WithPatient // ПУ-4: пациент создан через API, в фамилии уникальный суффикс
    public void patientFoundByPartOfNameIgnoringCase(TestPatient patient) {
        RequestSpecification spec = RequestSpecs.adminSpec();
        String familyName = patient.getFamilyName();

        // Варианты запроса: подпись для отчёта → строка поиска.
        // Поиск идёт с начала слова, поэтому часть фамилии — её первые три символа
        Map<String, String> queries = new LinkedHashMap<>();
        queries.put("полная фамилия", familyName);
        queries.put("первые три символа", familyName.substring(0, 3));
        queries.put("верхний регистр", familyName.toUpperCase());
        queries.put("нижний регистр", familyName.toLowerCase());

        // GET /patient?q= для каждого варианта: пациент есть в результатах каждого запроса
        queries.forEach((label, query) -> {
            List<PatientResponse> found = PatientSteps.searchByName(spec, query);
            softly.check(() -> StepLogger.log("Проверить, что пациент находится по запросу «" + query + "» (" + label + ")", () -> {
                assertThat(found).extracting(PatientResponse::getUuid).contains(patient.getUuid());
            }));
        });
    }

    @Test
    @Tag("P1")
    @DisplayName("SRCH-04: имя с диакритикой находится как с ней, так и без неё")
    public void nameWithDiacriticsFoundWithAndWithoutThem() {
        RequestSpecification spec = RequestSpecs.adminSpec();

        // Предусловие: пациент с фамилией François + уникальный суффикс,
        // чтобы поиск не находил пациентов других тестов
        String suffix = RandomData.getUniqueSuffix();
        CreatePatientRequest request = PatientSteps.createPatientRequest(spec);
        request.getPerson().getNames().get(0).setFamilyName("François" + suffix);
        TestPatient patient = PatientSteps.createPatient(spec, request);

        // Шаг 1. Поиск с диакритикой: François
        List<PatientResponse> foundWithDiacritics = PatientSteps.searchByName(spec, "François" + suffix);
        softly.check(() -> StepLogger.log("Проверить, что пациент находится по запросу с диакритикой", () -> {
            assertThat(foundWithDiacritics).extracting(PatientResponse::getUuid).contains(patient.getUuid());
        }));

        // Шаг 2. Поиск без диакритики: Francois
        List<PatientResponse> foundWithoutDiacritics = PatientSteps.searchByName(spec, "Francois" + suffix);
        softly.check(() -> StepLogger.log("Проверить, что пациент находится по запросу без диакритики", () -> {
            assertThat(foundWithoutDiacritics).extracting(PatientResponse::getUuid).contains(patient.getUuid());
        }));
    }

    @Test
    @Tag("P2")
    @DisplayName("SRCH-05: поиск несуществующего пациента возвращает пустой результат")
    public void unknownPatientNotFound() {
        RequestSpecification spec = RequestSpecs.adminSpec();

        // Случайная строка, которой нет в данных стенда
        String query = "nonexistent" + RandomData.getUniqueSuffix();

        // GET /patient?q=: ответ 200 (проверяет спецификация внутри Steps), список пуст
        List<PatientResponse> found = PatientSteps.searchByName(spec, query);
        softly.check(() -> StepLogger.log("Проверить, что список результатов пуст", () -> {
            assertThat(found).isEmpty();
        }));
    }
}