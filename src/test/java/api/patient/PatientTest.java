package api.patient;

import api.generators.RandomData;
import api.generators.RandomModelGenerator;
import api.generators.TestDates;
import base.BaseTest;
import io.restassured.specification.RequestSpecification;
import api.models.CreatePatientRequest;
import api.models.PatientResponse;
import api.models.PersonAddress;
import api.models.PersonAttributeResponse;
import api.models.PersonNameRequest;
import api.models.PersonNameResponse;
import api.models.PersonRequest;
import api.models.PersonResponse;
import api.models.TestPatient;
import api.models.comparison.ModelAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import common.annotations.WithPatient;
import common.reporting.StepLogger;
import api.requests.steps.PatientSteps;
import api.specs.RequestSpecs;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class PatientTest extends BaseTest {

    @Test
    @Tag("P0")
    @DisplayName("PAT-02: регистрация пациента через API")
    public void patientIsCreated() {

        RequestSpecification spec = RequestSpecs.adminSpec();

        String openMrsId = PatientSteps.generateOpenMrsId(spec);
        CreatePatientRequest request = PatientSteps.createPatientRequest(openMrsId);
        TestPatient created = PatientSteps.createPatient(spec, request);

        softly.check(() -> StepLogger.log("Проверить, что UUID созданного пациента не пустой", () -> {
            assertThat(created.getUuid()).isNotBlank();}));
        PatientResponse saved = PatientSteps.getPatient(spec, created.getUuid());
        softly.check(() -> StepLogger.log("Проверить UUID сохранённого пациента", () -> {
            assertThat(saved.getUuid()).isEqualTo(created.getUuid());}));
        softly.check(() -> StepLogger.log("Проверить наличие идентификаторов пациента", () -> {
            assertThat(saved.getIdentifiers()).isNotEmpty();}));
        softly.check(() -> StepLogger.log("Проверить соответствие данных пациента запросу", () -> {
            ModelAssertions.assertThatModels(request, saved).match();}));
        softly.check(() -> StepLogger.log("Проверить, что идентификатор пациента является предпочтительным", () -> {
            assertThat(saved.getIdentifiers()).isNotEmpty();
            assertThat(saved.getIdentifiers().get(0).getPreferred()).isTrue();}));
        softly.check(() -> StepLogger.log("Проверить дату рождения пациента", () -> {
            assertThat(saved.getPerson().getBirthdate()).startsWith(request.getPerson().getBirthdate());}));
    }

    @Test
    @Tag("P0")
    @DisplayName("PAT-03: два пациента получают разные OpenMRS ID")
    public void patientsGetDifferentIdentifiers() {

        RequestSpecification spec = RequestSpecs.adminSpec();

        TestPatient first = PatientSteps.createPatient(spec);
        TestPatient second = PatientSteps.createPatient(spec);

        softly.check(() -> StepLogger.log("Проверить, что UUID первого пациента не пустой", () -> {
            assertThat(first.getUuid()).isNotBlank();}));
        softly.check(() -> StepLogger.log("Проверить, что UUID второго пациента не пустой", () -> {
            assertThat(second.getUuid()).isNotBlank();}));
        softly.check(() -> StepLogger.log("Проверить, что UUID пациентов различаются", () -> {
            assertThat(first.getUuid()).isNotEqualTo(second.getUuid());}));
        softly.check(() -> StepLogger.log("Проверить, что OpenMRS ID пациентов различаются", () -> {
            assertThat(first.getOpenMrsId()).isNotEqualTo(second.getOpenMrsId());}));
    }

    // Примерный возраст для PAT-05
    private static final int ESTIMATED_YEARS = 30;
    private static final int ESTIMATED_MONTHS = 6;

    @Test
    @Tag("P1")
    @DisplayName("PAT-05: регистрация по примерному возрасту: дата рождения примерная, возраст 30 лет")
    public void patientWithEstimatedAgeIsCreated() {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();

        // Шаг 1. Дата рождения по возрасту 30 лет 6 месяцев. Её рассчитывает клиент, как интерфейс регистрации
        CreatePatientRequest request = PatientSteps.createPatientRequest(spec);
        request.getPerson().setBirthdate(TestDates.birthdateForAge(ESTIMATED_YEARS, ESTIMATED_MONTHS));
        request.getPerson().setBirthdateEstimated(true);

        // Шаг 2. POST /patient с этой датой и birthdateEstimated = true: ответ 201
        TestPatient patient = PatientSteps.createPatient(spec, request);

        // Шаг 3. Получить пациента: возраст рассчитывает сервер
        PersonResponse saved = PatientSteps.getPatient(spec, patient.getUuid()).getPerson();
        softly.check(() -> StepLogger.log("Проверить, что дата рождения помечена как примерная", () -> {
            assertThat(saved.getBirthdateEstimated()).isTrue();
        }));
        softly.check(() -> StepLogger.log("Проверить, что возраст пациента " + ESTIMATED_YEARS + " лет", () -> {
            assertThat(saved.getAge()).isEqualTo(ESTIMATED_YEARS);
        }));
    }

    private static final int MIDDLE_NAME_LENGTH = 8;

    // Попарная таблица необязательных полей для PAT-06: адрес, телефон, второе имя.
    // Четыре строки покрывают все пары значений «есть / нет» трёх полей; первая строка — полный набор
    static Stream<Arguments> optionalFieldCombinations() {
        return Stream.of(
                Arguments.of("адрес, телефон и второе имя", true, true, true),
                Arguments.of("только адрес", true, false, false),
                Arguments.of("только телефон", false, true, false),
                Arguments.of("только второе имя", false, false, true));
    }

    @ParameterizedTest(name = "PAT-06: сохраняются необязательные поля: {0}")
    @MethodSource("optionalFieldCombinations")
    @Tag("P1")
    public void optionalFieldsAreSaved(String label, boolean withAddress, boolean withPhone, boolean withMiddleName) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();

        // Значения необязательных полей по строке попарной таблицы. Поле, которого в строке нет, пустое
        List<PersonAddress> addresses = withAddress
                ? List.of(RandomModelGenerator.generate(PersonAddress.class))
                : List.of();
        List<String> phones = withPhone ? List.of(RandomData.getPhoneNumber()) : List.of();
        String middleName = withMiddleName ? RandomData.getName(MIDDLE_NAME_LENGTH) : null;

        CreatePatientRequest request = PatientSteps.createPatientRequest(spec);
        request.getPerson().setAddresses(addresses);
        // Телефон передаётся атрибутом пациента типа «Telephone Number»
        request.getPerson().setAttributes(phones.stream().map(PatientSteps::createPhoneAttribute).toList());
        request.getPerson().getNames().get(0).setMiddleName(middleName);

        // Шаг 1. POST /patient: ответ 201
        TestPatient patient = PatientSteps.createPatient(spec, request);

        // Шаг 2. GET /patient/{uuid}?v=full: адрес, телефон и имена совпадают с отправленными
        PatientResponse saved = PatientSteps.getPatient(spec, patient.getUuid());
        PersonResponse savedPerson = saved.getPerson();
        softly.check(() -> StepLogger.log("Проверить соответствие данных пациента запросу", () -> {
            ModelAssertions.assertThatModels(request, saved).match();
        }));
        softly.check(() -> StepLogger.log("Проверить второе имя пациента", () -> {
            assertThat(savedPerson.getPreferredName().getMiddleName()).isEqualTo(middleName);
        }));
        softly.check(() -> StepLogger.log("Проверить адрес пациента", () -> {
            assertThat(savedPerson.getAddresses()).isEqualTo(addresses);
        }));
        softly.check(() -> StepLogger.log("Проверить телефон пациента", () -> {
            assertThat(savedPerson.getAttributes())
                    .extracting(PersonAttributeResponse::getValue)
                    .isEqualTo(phones);
        }));
    }

    @Test
    @Tag("P1")
    @DisplayName("PAT-15: полный тёзка регистрируется как другой пациент")
    @WithPatient // ПУ-4: существующий пациент
    public void namesakeIsRegisteredAsAnotherPatient(TestPatient existing) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();

        // Шаг 1. POST /patient с теми же именем, фамилией, полом и датой рождения и новым OpenMRS ID: ответ 201.
        // По правилу R14 пациента отличает идентификатор, а не персональные данные
        CreatePatientRequest request = PatientSteps.createPatientRequest(spec);
        PersonRequest person = request.getPerson();
        person.getNames().get(0).setGivenName(existing.getGivenName());
        person.getNames().get(0).setFamilyName(existing.getFamilyName());
        person.setGender(existing.getGender());
        person.setBirthdate(existing.getBirthdate());
        TestPatient namesake = PatientSteps.createPatient(spec, request);

        softly.check(() -> StepLogger.log("Проверить, что UUID тёзки отличается от UUID существующего пациента", () -> {
            assertThat(namesake.getUuid()).isNotEqualTo(existing.getUuid());
        }));
        softly.check(() -> StepLogger.log("Проверить, что OpenMRS ID тёзки отличается от OpenMRS ID существующего пациента", () -> {
            assertThat(namesake.getOpenMrsId()).isNotEqualTo(existing.getOpenMrsId());
        }));

        // Шаг 2. GET /patient?q={фамилия}: найдены оба пациента
        List<PatientResponse> found = PatientSteps.searchByName(spec, existing.getFamilyName());
        softly.check(() -> StepLogger.log("Проверить, что поиск по фамилии находит обоих пациентов", () -> {
            assertThat(found).extracting(PatientResponse::getUuid)
                    .containsExactlyInAnyOrder(existing.getUuid(), namesake.getUuid());
        }));
    }

    @Test
    @Tag("P2")
    @DisplayName("PAT-16: изменённая фамилия сохраняется и находится поиском")
    @WithPatient // ПУ-4: пациент создан через API
    public void changedFamilyNameIsSaved(TestPatient patient) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();
        String nameUuid = PatientSteps.getPatient(spec, patient.getUuid()).getPerson().getPreferredName().getUuid();
        // Уникальный суффикс: поиск по новой фамилии не должен находить пациентов других тестов
        String newFamilyName = "Renamed" + RandomData.getUniqueSuffix();

        // Шаг 1. POST /person/{uuid}/name/{uuid} только с новой фамилией: ответ 200
        PatientSteps.updateName(spec, patient.getUuid(), nameUuid,
                PersonNameRequest.builder().familyName(newFamilyName).build());

        // Шаг 2. Получить пациента: фамилия новая, имя прежнее
        PersonNameResponse savedName = PatientSteps.getPatient(spec, patient.getUuid()).getPerson().getPreferredName();
        softly.check(() -> StepLogger.log("Проверить, что у пациента новая фамилия, а имя прежнее", () -> {
            assertThat(savedName)
                    .extracting(PersonNameResponse::getGivenName, PersonNameResponse::getFamilyName)
                    .containsExactly(patient.getGivenName(), newFamilyName);
        }));
        // Найти пациента по новой фамилии
        List<PatientResponse> found = PatientSteps.searchByName(spec, newFamilyName);
        softly.check(() -> StepLogger.log("Проверить, что пациент находится поиском по новой фамилии", () -> {
            assertThat(found).extracting(PatientResponse::getUuid).containsExactly(patient.getUuid());
        }));
    }

    // Проверка удаления без права удаления — после согласования матрицы ролей (AUTH-08)
    @Test
    @Tag("P1")
    @DisplayName("PAT-17: удалённый пациент исключается из поиска, запись о нём сохраняется")
    @WithPatient // ПУ-4: пациент создан через API
    public void deletedPatientIsExcludedFromSearch(TestPatient patient) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();

        // Шаг 1. DELETE /patient/{uuid}: ответ 204
        PatientSteps.deletePatient(spec, patient.getUuid());

        // Шаг 2. GET /patient?q={фамилия}: пациент не найден. Фамилия уникальна, поэтому список пуст
        List<PatientResponse> found = PatientSteps.searchByName(spec, patient.getFamilyName());
        softly.check(() -> StepLogger.log("Проверить, что удалённый пациент не находится поиском", () -> {
            assertThat(found).isEmpty();
        }));

        // Шаг 3. GET /patient/{uuid}?v=full: запись сохранена и помечена удалённой
        PatientResponse saved = PatientSteps.getPatient(spec, patient.getUuid());
        softly.check(() -> StepLogger.log("Проверить, что пациент возвращается с признаком voided = true", () -> {
            assertThat(saved.getVoided()).isTrue();
        }));
    }
}