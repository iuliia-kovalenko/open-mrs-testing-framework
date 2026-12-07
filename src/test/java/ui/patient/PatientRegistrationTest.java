package ui.patient;

import api.models.PatientResponse;
import api.models.PersonNameRequest;
import api.models.PersonRequest;
import api.models.PersonResponse;
import api.requests.steps.PatientSteps;
import api.specs.RequestSpecs;
import com.codeborne.selenide.proxy.RequestMatcher.HttpMethod;
import common.annotations.AdminSession;
import common.annotations.WithProxy;
import common.reporting.StepLogger;
import io.restassured.specification.RequestSpecification;
import org.apache.http.HttpStatus;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ui.BaseUiTest;
import ui.mocks.NetworkMocks;
import ui.pages.PatientChartPage;
import ui.pages.PatientRegistrationPage;
import ui.pages.Snackbar;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// Регистрация пациента через форму. Данные — случайные, как у пациентов API-тестов (PatientSteps.createPersonRequest)
public class PatientRegistrationTest extends BaseUiTest {

    @Test
    @Tag("P0")
    @DisplayName("PAT-01: регистрация пациента через форму открывает карту пациента с присвоенным OpenMRS ID")
    @AdminSession   // ПУ-7: браузер открыт, вход выполнен, локация выбрана
    public void registrationFormOpensChartWithOpenMrsId() {
        PersonRequest person = PatientSteps.createPersonRequest();
        PersonNameRequest name = person.getNames().get(0);

        // Шаги 1–3. Открыть форму регистрации, заполнить имя, фамилию, пол, дату рождения и сохранить:
        // открыта карта нового пациента, в баннере — его имя и OpenMRS ID
        PatientChartPage chart = new PatientRegistrationPage()
                .open()
                .fillForm(person)
                .register()
                .checkSnackbar(Snackbar.PATIENT_CREATED)
                .checkPatientName(name.getGivenName() + " " + name.getFamilyName());
        String openMrsId = chart.getOpenMrsId();

        // GET /patient?identifier={ID}: ровно один пациент — тот, чья карта открыта
        RequestSpecification adminSpec = RequestSpecs.adminSpec();
        List<PatientResponse> found = PatientSteps.searchByIdentifier(adminSpec, openMrsId);
        softly.check(() -> StepLogger.log("Проверить через API, что по OpenMRS ID " + openMrsId + " найден один пациент", () -> {
            assertThat(found).extracting(PatientResponse::getUuid).containsExactly(chart.getPatientUuid());
        }));

        // У пациента сохранены введённые данные
        PersonResponse saved = PatientSteps.getPatient(adminSpec, chart.getPatientUuid()).getPerson();
        softly.check(() -> StepLogger.log("Проверить через API имя, пол и дату рождения пациента", () -> {
            assertThat(saved.getPreferredName().getGivenName()).isEqualTo(name.getGivenName());
            assertThat(saved.getPreferredName().getFamilyName()).isEqualTo(name.getFamilyName());
            assertThat(saved.getGender()).isEqualTo(person.getGender());
            assertThat(saved.getBirthdate()).startsWith(person.getBirthdate());
        }));
    }

    // Подписи полей — как в уведомлении интерфейса: дата рождения подписана именем поля формы
    private static final String[] REQUIRED_FIELDS = {"First Name", "Family Name", "Sex", "birthdate"};

    @Test
    @Tag("P1")
    @DisplayName("PAT-18: незаполненные обязательные поля выделяются, форма не отправляется")
    @AdminSession   // ПУ-7: браузер открыт, вход выполнен, локация выбрана
    public void emptyRequiredFieldsAreHighlighted() {
        // Шаги 1–2. Открыть форму регистрации и, не заполняя полей, нажать «Register patient».
        // Сообщения интерфейс выводит не у каждого поля, а одним уведомлением со списком полей;
        // пустые поля имени отмечает браузер (обязательные поля формы)
        new PatientRegistrationPage()
                .open()
                .submit()
                .checkFieldsWithErrors(REQUIRED_FIELDS)
                .checkNameFieldsHighlighted()
                // Форма не отправлена: пациент не создан, форма осталась открытой
                .checkNoSnackbar(Snackbar.PATIENT_CREATED)
                .checkOpened();
    }

    // Форма отправляет POST на адрес со слешем в конце: /openmrs/ws/rest/v1/patient/
    private static final String PATIENT_URL_END = "/ws/rest/v1/patient/";
    private static final String BIRTHDATE_ERROR = "Cannot be a date in the future";
    // Копия ответа сервера на регистрацию с датой рождения в будущем
    private static final String BIRTHDATE_ERROR_RESPONSE = """
            {"error": {"message": "Invalid Submission", "code": "webservices.rest.error.invalid.submission",
            "globalErrors": [], "fieldErrors": {"birthdate": [{"code": "error.date.future",
            "message": "Cannot be a date in the future"}]}}}""";

    // Фактически: форма остаётся открытой с введёнными данными, но ошибку не показывает — ни у поля,
    // ни уведомлением. Так же интерфейс ведёт себя и с настоящим ответом сервера 400
    // (проверено вручную: дата рождения в запросе заменена на дату в будущем).
    // После исправления дефекта аннотацию @Disabled нужно снять.
    @Disabled("Дефект: при ответе сервера 400 форма регистрации не показывает ошибку — ни у поля, ни уведомлением")
    @Test
    @Tag("P1")
    @DisplayName("PAT-19: при ответе сервера 400 форма показывает сообщение у поля и сохраняет введённые данные")
    @WithProxy      // ПУ-8: ответ сервера подменяется через прокси
    @AdminSession   // ПУ-7: браузер открыт, вход выполнен, локация выбрана
    public void serverValidationErrorIsShownAtField() {
        PersonRequest person = PatientSteps.createPersonRequest();

        // ПУ-8: POST /patient отвечает 400 с ошибкой поля даты рождения
        NetworkMocks.respondWith(HttpMethod.POST, PATIENT_URL_END, HttpStatus.SC_BAD_REQUEST, BIRTHDATE_ERROR_RESPONSE);

        // Шаги 1–2. Заполнить форму регистрации и сохранить:
        // введённые данные остались в форме, у поля даты рождения — сообщение об ошибке
        new PatientRegistrationPage()
                .open()
                .fillForm(person)
                .submit()
                .checkFormValues(person)
                .checkBirthdateError(BIRTHDATE_ERROR);
    }
}
