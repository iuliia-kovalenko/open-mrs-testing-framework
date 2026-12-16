package api.visit;

import common.annotations.WithAppointment;
import common.annotations.WithPatient;
import base.BaseTest;
import io.restassured.specification.RequestSpecification;
import api.models.AppointmentResponse;
import api.models.AppointmentStatus;
import api.models.TestPatient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import common.reporting.StepLogger;
import api.requests.steps.AppointmentSteps;
import api.requests.steps.VisitSteps;
import api.specs.RequestSpecs;

import static org.assertj.core.api.Assertions.assertThat;

public class AppointmentCheckInWithoutVisitTest extends BaseTest {

    @Test
    @Tag("P0")
    @DisplayName("VIS-02: запись проходит Scheduled → CheckedIn → Completed, отметка о приходе не открывает визит")
    @WithPatient // ПУ-4: пациент создан через API
    @WithAppointment // ПУ-5: для пациента создана встреча в статусе Scheduled
    public void appointmentCompletesWithoutOpeningVisitOnCheckIn(TestPatient patient, AppointmentResponse appointment) {
        // ПУ-2: запросы от имени admin
        RequestSpecification adminSpec = RequestSpecs.adminSpec();

        // Шаг 1. Сменить статус на CheckedIn: POST /appointments/{uuid}/status-change, ожидаем 200
        AppointmentSteps.changeStatus(adminSpec, appointment.getUuid(), AppointmentStatus.CHECKED_IN);

        // Шаг 3 тест-плана после шага 1: получить встречу — статус CheckedIn
        softly.check(() -> StepLogger.log("Проверить сохранённый статус CheckedIn", () -> {
            AppointmentResponse savedAppointment = AppointmentSteps.getAppointment(adminSpec, appointment.getUuid());
            assertThat(savedAppointment.getStatus()).isEqualTo(AppointmentStatus.CHECKED_IN.getValue());
        }));
        // правило R12: отметка о приходе через API визит не создаёт
        softly.check(() -> StepLogger.log("Проверить, что отметка о приходе не открыла визит", () -> {
            assertThat(VisitSteps.getActiveVisits(adminSpec, patient.getUuid())).isEmpty();
        }));

        // Шаг 2. Сменить статус на Completed, ожидаем 200
        AppointmentSteps.changeStatus(adminSpec, appointment.getUuid(), AppointmentStatus.COMPLETED);

        // Шаг 3 тест-плана после шага 2: получить встречу — статус Completed
        softly.check(() -> StepLogger.log("Проверить сохранённый статус Completed", () -> {
            AppointmentResponse savedAppointment = AppointmentSteps.getAppointment(adminSpec, appointment.getUuid());
            assertThat(savedAppointment.getStatus()).isEqualTo(AppointmentStatus.COMPLETED.getValue());
        }));
    }
}
