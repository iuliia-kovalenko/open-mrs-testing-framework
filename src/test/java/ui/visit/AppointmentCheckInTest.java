package ui.visit;

import api.models.AppointmentResponse;
import api.models.AppointmentStatus;
import api.models.TestPatient;
import api.models.VisitResponse;
import api.requests.steps.AppointmentSteps;
import api.requests.steps.VisitSteps;
import api.specs.RequestSpecs;
import common.annotations.AdminSession;
import common.annotations.WithAppointment;
import common.annotations.WithPatient;
import common.assertions.AppointmentAssert;
import common.reporting.StepLogger;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ui.BaseUiTest;
import ui.pages.AppointmentsPage;
import ui.pages.Snackbar;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class AppointmentCheckInTest extends BaseUiTest {

    @Test
    @Tag("P0")
    @DisplayName("VIS-01: отметка о приходе из списка встреч — статус CheckedIn, визит открыт")
    @AdminSession                   // ПУ-7: браузер открыт, вход выполнен, локация выбрана
    @WithPatient                    // ПУ-4: пациент создан через API
    @WithAppointment(today = true)  // ПУ-5: встреча на текущую дату
    public void checkInFromAppointmentListStartsVisit(TestPatient patient, AppointmentResponse appointment) {
        String patientName = patient.getGivenName() + " " + patient.getFamilyName();

        // Шаги 1–2. Открыть список встреч на текущую дату, отметить приход пациента
        new AppointmentsPage()
                .open()
                .checkIn(patientName)
                .checkSnackbar(Snackbar.CHECKED_IN)
                .checkAppointmentStatus(patientName, AppointmentStatus.CHECKED_IN);

        // Статус встречи CheckedIn; визит при отметке о приходе открывает интерфейс (R12)
        RequestSpecification adminSpec = RequestSpecs.adminSpec();

        AppointmentResponse savedAppointment = AppointmentSteps.getAppointment(adminSpec, appointment.getUuid());
        softly.check(() -> StepLogger.log("Проверить через API статус встречи CheckedIn", () -> {
            AppointmentAssert.assertThatAppointment(savedAppointment).hasStatus(AppointmentStatus.CHECKED_IN);
        }));

        List<VisitResponse> activeVisits = VisitSteps.getActiveVisits(adminSpec, patient.getUuid());
        softly.check(() -> StepLogger.log("Проверить через API, что у пациента открыт визит", () -> {
            assertThat(activeVisits).as("Активные визиты пациента").hasSize(1);
        }));
    }
}
