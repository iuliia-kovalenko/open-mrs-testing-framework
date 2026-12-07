package ui.e2e;

import api.configs.Config;
import api.generators.RandomData;
import api.generators.RandomModelGenerator;
import api.generators.TestDates;
import api.models.AppointmentResponse;
import api.models.AppointmentStatus;
import api.models.ObsResponse;
import api.models.PatientResponse;
import api.models.PersonRequest;
import api.models.SessionResponse;
import api.models.VisitResponse;
import api.models.VitalsData;
import api.requests.steps.AppointmentSteps;
import api.requests.steps.EncounterSteps;
import api.requests.steps.PatientSteps;
import api.requests.steps.ReferenceSteps;
import api.requests.steps.SessionSteps;
import api.requests.steps.VisitSteps;
import api.specs.RequestSpecs;
import common.annotations.Browsers;
import common.assertions.AppointmentAssert;
import common.assertions.ObservationsAssert;
import common.reporting.StepLogger;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ui.BaseUiTest;
import ui.pages.AppointmentsPage;
import ui.pages.BasePage;
import ui.pages.LoginPage;
import ui.pages.PatientChartPage;
import ui.pages.PatientRegistrationPage;
import ui.pages.Snackbar;

import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// Основной сквозной сценарий (раздел 7.1 тест-плана): сценарии 1–3 клиники в интерфейсе подряд,
// каждый шаг подтверждается запросом к API. Данные создаёт сам сценарий, браузер — без сессии.
// E2E-01 и E2E-03 — один сценарий в разных браузерах: браузер прогона задаёт -Dbrowser,
// тест другого браузера пропускается (@Browsers)
public class ClinicJourneyUiTest extends BaseUiTest {

    // Встреча — сегодня: список встреч по умолчанию показывает текущую дату
    private static final LocalTime START = LocalTime.of(10, 0);
    private static final int DURATION_MINUTES = 30;
    // Заметка визита не сохраняется без основного диагноза — берём любой из словаря, как в VIS-04
    private static final String DIAGNOSIS = "Malaria";

    @Test
    @Tag("P0")
    @Browsers({"chrome"})
    @DisplayName("E2E-01: основной сквозной сценарий: вход, регистрация, запись на встречу, отметка о приходе, "
            + "показатели, завершение приёма; встреча в статусе Completed")
    public void clinicJourneyInChrome() {
        runClinicJourney();
    }

    @Test
    @Tag("P2")
    @Browsers({"firefox"})
    @DisplayName("E2E-03: основной сквозной сценарий в браузере Firefox")
    public void clinicJourneyInFirefox() {
        runClinicJourney();
    }

    private void runClinicJourney() {
        RequestSpecification adminSpec = RequestSpecs.adminSpec();

        // Шаг 1. Вход с выбором локации Outpatient Clinic.
        // GET /session с cookie браузера: пользователь аутентифицирован, локация выбрана
        new LoginPage()
                .open()
                .login(Config.getProperty("admin.username"), Config.getProperty("admin.password"),
                        ReferenceSteps.OUTPATIENT_CLINIC)
                .checkLocation(ReferenceSteps.OUTPATIENT_CLINIC);

        SessionResponse session = SessionSteps.getSession(BasePage.getBrowserSessionId());
        softly.check(() -> StepLogger.log("Проверить через API, что сессия аутентифицирована, локация — "
                + ReferenceSteps.OUTPATIENT_CLINIC, () -> {
            assertThat(session.getAuthenticated()).isTrue();
            assertThat(session.getSessionLocation().getDisplay()).isEqualTo(ReferenceSteps.OUTPATIENT_CLINIC);
        }));

        // Шаг 2. Регистрация пациента. GET /patient?identifier={OpenMRS ID}: найден ровно один пациент
        PersonRequest person = PatientSteps.createPersonRequest();
        String patientName = person.getNames().get(0).getGivenName() + " " + person.getNames().get(0).getFamilyName();

        PatientChartPage chart = new PatientRegistrationPage()
                .open()
                .fillForm(person)
                .register()
                .checkSnackbar(Snackbar.PATIENT_CREATED)
                .checkPatientName(patientName);
        String patientUuid = chart.getPatientUuid();
        String openMrsId = chart.getOpenMrsId();

        List<PatientResponse> found = PatientSteps.searchByIdentifier(adminSpec, openMrsId);
        softly.check(() -> StepLogger.log("Проверить через API, что по OpenMRS ID " + openMrsId + " найден один пациент", () -> {
            assertThat(found).extracting(PatientResponse::getUuid).containsExactly(patientUuid);
        }));

        // Шаг 3. Запись на встречу в Outpatient Department сегодня в 10:00. Встреча в статусе Scheduled
        AppointmentsPage appointmentsPage = new AppointmentsPage()
                .open()
                .createAppointment(patientName, ReferenceSteps.OUTPATIENT_SERVICE, START, DURATION_MINUTES)
                .checkSnackbar(Snackbar.APPOINTMENT_SCHEDULED)
                .checkAppointmentStatus(patientName, AppointmentStatus.SCHEDULED);

        String appointmentUuid = findTodayAppointmentUuid(adminSpec, patientUuid);
        checkAppointmentStatus(adminSpec, appointmentUuid, AppointmentStatus.SCHEDULED);

        // Шаг 4. Отметка о приходе: статус CheckedIn, у пациента активный визит
        appointmentsPage
                .checkIn(patientName)
                .checkSnackbar(Snackbar.CHECKED_IN)
                .checkAppointmentStatus(patientName, AppointmentStatus.CHECKED_IN);

        checkAppointmentStatus(adminSpec, appointmentUuid, AppointmentStatus.CHECKED_IN);
        List<VisitResponse> activeVisits = VisitSteps.getActiveVisits(adminSpec, patientUuid);
        StepLogger.log("Проверить через API, что у пациента открыт визит", () -> {
            assertThat(activeVisits).as("Активные визиты пациента").hasSize(1);
        });
        String visitUuid = activeVisits.get(0).getUuid();

        // Шаг 5. Ввод показателей и заметки визита: показатели сохранены
        VitalsData vitals = RandomModelGenerator.generate(VitalsData.class);
        String note = "autotest note " + RandomData.getUniqueSuffix();

        new PatientChartPage(patientUuid)
                .open()
                .recordVitals(vitals.getTemperature(), vitals.getWeight(), vitals.getHeight())
                .checkSnackbar(Snackbar.VITALS_SAVED)
                .addVisitNote(DIAGNOSIS, note)
                .checkSnackbar(Snackbar.VISIT_NOTE_SAVED);

        List<ObsResponse> observations = EncounterSteps.getObservations(adminSpec, patientUuid);
        softly.check(() -> StepLogger.log("Проверить через API сохранённые показатели и заметку визита", () -> {
            ObservationsAssert.assertThatObservations(observations)
                    .hasNumericValue(ReferenceSteps.TEMPERATURE_CONCEPT, vitals.getTemperature())
                    .hasNumericValue(ReferenceSteps.WEIGHT_CONCEPT, vitals.getWeight())
                    .hasNumericValue(ReferenceSteps.HEIGHT_CONCEPT, vitals.getHeight())
                    .hasTextValue(ReferenceSteps.ENCOUNTER_NOTE_CONCEPT, note);
        }));

        // Шаги 6–7. Завершение визита и перевод встречи в Completed: в интерфейсе это одно действие —
        // «Check out» в списке встреч. У визита заполнено время окончания, встреча в статусе Completed
        new AppointmentsPage()
                .open()
                .checkOut(patientName)
                .checkSnackbar(Snackbar.APPOINTMENT_ENDED)
                .checkAppointmentStatus(patientName, AppointmentStatus.COMPLETED);

        VisitResponse visit = VisitSteps.getVisit(adminSpec, visitUuid);
        softly.check(() -> StepLogger.log("Проверить через API, что визит закрыт: заполнено время окончания", () -> {
            assertThat(visit.getStopDatetime()).isNotNull();
        }));
        checkAppointmentStatus(adminSpec, appointmentUuid, AppointmentStatus.COMPLETED);
    }

    // Встречу создал интерфейс: её uuid находим поиском встреч пациента на сегодня.
    // Без встречи сценарий дальше не имеет смысла, поэтому проверка жёсткая
    private static String findTodayAppointmentUuid(RequestSpecification spec, String patientUuid) {
        List<AppointmentResponse> found = AppointmentSteps.searchByDate(spec, patientUuid, TestDates.todayAt(START.getHour()));
        StepLogger.log("Проверить через API, что у пациента одна встреча на сегодня", () -> {
            assertThat(found).as("Встречи пациента на сегодня").hasSize(1);
        });
        return found.get(0).getUuid();
    }

    // GET /appointment?uuid={uuid}
    private void checkAppointmentStatus(RequestSpecification spec, String appointmentUuid, AppointmentStatus status) {
        AppointmentResponse appointment = AppointmentSteps.getAppointment(spec, appointmentUuid);
        softly.check(() -> StepLogger.log("Проверить через API статус встречи " + status.getValue(), () -> {
            AppointmentAssert.assertThatAppointment(appointment).hasStatus(status);
        }));
    }
}
