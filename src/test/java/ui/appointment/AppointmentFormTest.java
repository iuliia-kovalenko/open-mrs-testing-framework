package ui.appointment;

import api.generators.TestDates;
import api.models.AppointmentResponse;
import api.models.AppointmentStatus;
import api.models.TestPatient;
import api.requests.steps.AppointmentSteps;
import api.requests.steps.ReferenceSteps;
import api.specs.RequestSpecs;
import com.codeborne.selenide.proxy.RequestMatcher.HttpMethod;
import common.annotations.AdminSession;
import common.annotations.WithAppointment;
import common.annotations.WithPatient;
import common.annotations.WithProxy;
import common.assertions.AppointmentAssert;
import common.reporting.StepLogger;
import org.apache.http.HttpStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ui.BaseUiTest;
import ui.mocks.NetworkMocks;
import ui.pages.AppointmentsPage;
import ui.pages.PatientChartPage;
import ui.pages.Snackbar;

import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// Запись на встречу через форму в разделе Appointments.
// Встреча — сегодня: список встреч по умолчанию показывает текущую дату. Время — 10:00, как у встречи
// из @WithAppointment(today = true), чтобы в APT-10 время совпало
public class AppointmentFormTest extends BaseUiTest {

    private static final LocalTime START = LocalTime.of(10, 0);
    private static final int DURATION_MINUTES = 30;

    @Test
    @Tag("P0")
    @DisplayName("APT-01: встреча, созданная в интерфейсе, отображается в расписании на дату и в карте пациента")
    @AdminSession   // ПУ-7: браузер открыт, вход выполнен, локация выбрана
    @WithPatient    // ПУ-4: пациент создан через API
    public void appointmentCreatedInFormIsShownInScheduleAndChart(TestPatient patient) {
        String patientName = patient.getGivenName() + " " + patient.getFamilyName();

        // Шаги 1–3. Открыть раздел встреч, создать встречу: пациент, сервис Outpatient Department,
        // сегодня в 10:00; сохранить. Встреча отображается в расписании на сегодня
        new AppointmentsPage()
                .open()
                .createAppointment(patientName, ReferenceSteps.OUTPATIENT_SERVICE, START, DURATION_MINUTES)
                .checkSnackbar(Snackbar.APPOINTMENT_SCHEDULED)
                .checkAppointmentStatus(patientName, AppointmentStatus.SCHEDULED);

        // ... и в карте пациента
        new PatientChartPage(patient.getUuid())
                .openAppointments()
                .checkTodayAppointment(ReferenceSteps.OUTPATIENT_SERVICE, AppointmentStatus.SCHEDULED);

        // POST /appointments/search на сегодня: одна встреча в статусе Scheduled на выбранные сервис и время
        List<AppointmentResponse> found = searchTodayAppointments(patient);
        softly.check(() -> StepLogger.log("Проверить через API встречу: Scheduled, Outpatient Department, сегодня в 10:00", () -> {
            assertThat(found).singleElement().satisfies(appointment -> {
                AppointmentAssert.assertThatAppointment(appointment).hasStatus(AppointmentStatus.SCHEDULED);
                assertThat(appointment.getService().getName()).isEqualTo(ReferenceSteps.OUTPATIENT_SERVICE);
                assertThat(TestDates.fromEpochMillis(appointment.getStartDateTime()))
                        .isEqualTo(TestDates.todayAt(START.getHour()));
            });
        }));
    }

    @Test
    @Tag("P1")
    @DisplayName("APT-10: двойная запись в интерфейсе: форма выводит ошибку и встречу не создаёт")
    @AdminSession                   // ПУ-7: браузер открыт, вход выполнен, локация выбрана
    @WithPatient                    // пациент для ПУ-5
    @WithAppointment(today = true)  // ПУ-5: встреча сегодня в 10:00 на 30 минут, Outpatient Department
    public void doubleBookingIsRejectedByForm(TestPatient patient, AppointmentResponse appointment) {
        String patientName = patient.getGivenName() + " " + patient.getFamilyName();

        // Шаги 1–3. Создать встречу того же пациента на тот же сервис и время и сохранить:
        // сообщение «Patient already booked for an appointment at this time», форма не закрыта
        new AppointmentsPage()
                .open()
                .createAppointment(patientName, ReferenceSteps.OUTPATIENT_SERVICE, START, DURATION_MINUTES)
                .checkSnackbar(Snackbar.PATIENT_ALREADY_BOOKED)
                .checkAppointmentFormOpen();

        // Шаг 4. Поиск встреч пациента: одна встреча — та, что была до теста
        List<AppointmentResponse> found = searchTodayAppointments(patient);
        softly.check(() -> StepLogger.log("Проверить через API, что у пациента одна встреча", () -> {
            assertThat(found).extracting(AppointmentResponse::getUuid).containsExactly(appointment.getUuid());
        }));
    }

    // Встречу сохраняет POST /openmrs/ws/rest/v1/appointment (проверка конфликтов — /appointments/conflicts)
    private static final String APPOINTMENT_URL_END = "/ws/rest/v1/appointment";
    // Ответ 500 в формате ошибок OpenMRS
    private static final String SERVER_ERROR_RESPONSE = """
            {"error": {"message": "[Internal Server Error]", "code": "", "detail": ""}}""";

    @Test
    @Tag("P1")
    @DisplayName("APT-16: при ответе сервера 500 на сохранение встречи интерфейс сообщает об ошибке; "
            + "повторное сохранение не создаёт дубликат")
    @WithProxy      // ПУ-8: ответ сервера подменяется через прокси
    @AdminSession   // ПУ-7: браузер открыт, вход выполнен, локация выбрана
    @WithPatient    // ПУ-4: пациент создан через API
    public void serverErrorOnSaveIsReportedAndRetryCreatesOneAppointment(TestPatient patient) {
        String patientName = patient.getGivenName() + " " + patient.getFamilyName();

        // ПУ-8: POST /appointment отвечает 500, до сервера запрос не доходит
        NetworkMocks.respondWith(HttpMethod.POST, APPOINTMENT_URL_END, HttpStatus.SC_INTERNAL_SERVER_ERROR,
                SERVER_ERROR_RESPONSE);

        // Шаг 1. Создать встречу в интерфейсе и сохранить: сообщение об ошибке, сообщения об успехе нет
        AppointmentsPage appointmentsPage = new AppointmentsPage()
                .open()
                .createAppointment(patientName, ReferenceSteps.OUTPATIENT_SERVICE, START, DURATION_MINUTES)
                .checkSnackbar(Snackbar.APPOINTMENT_SAVE_ERROR)
                .checkNoSnackbar(Snackbar.APPOINTMENT_SCHEDULED)
                .checkAppointmentFormOpen();

        // Шаг 2. Отключить подмену ответа и сохранить повторно: встреча сохранена
        NetworkMocks.reset();
        appointmentsPage
                .saveAppointmentAgain()
                .checkSnackbar(Snackbar.APPOINTMENT_SCHEDULED);

        // Шаг 3. Поиск встреч пациента: ровно одна встреча
        List<AppointmentResponse> found = searchTodayAppointments(patient);
        softly.check(() -> StepLogger.log("Проверить через API, что у пациента ровно одна встреча", () -> {
            assertThat(found).hasSize(1);
        }));
    }

    private static List<AppointmentResponse> searchTodayAppointments(TestPatient patient) {
        return AppointmentSteps.searchByDate(RequestSpecs.adminSpec(), patient.getUuid(), TestDates.todayAt(START.getHour()));
    }
}
