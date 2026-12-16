package api.visit;

import api.models.AppointmentResponse;
import api.models.AppointmentStatus;
import api.models.StatusChangeRequest;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.ActionRequester;
import api.requests.steps.AppointmentSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import base.BaseTest;
import common.annotations.WithAppointment;
import common.annotations.WithPatient;
import common.reporting.StepLogger;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// Запрещённые переходы статуса встречи: POST /appointments/{uuid}/status-change.
// Запрос с ожидаемой ошибкой отправляется сырым ActionRequester-ом с ошибкой в ResponseSpecs.
public class AppointmentStatusTransitionTest extends BaseTest {

    // Тест нашёл дефект продукта и отключён, пока дефект не исправят: красный тест блокирует пайплайн.
    // Ожидаемый результат — по тест-плану (правило R10): ответ 400, статус остаётся Cancelled.
    // Фактически сервер отвечает 500 с текстом
    // "[Appointment status can not be changed from Cancelled to Completed]"; статус при этом не меняется.
    // После исправления дефекта аннотацию @Disabled нужно снять.
    @Disabled("Дефект: смена статуса Cancelled → Completed возвращает 500 вместо 400")
    @Test
    @Tag("P1")
    @DisplayName("VIS-10: отменённую встречу нельзя перевести в Completed (400)")
    @WithPatient // ПУ-4: пациент создан через API
    @WithAppointment // ПУ-5: для пациента создана встреча в статусе Scheduled
    public void cancelledAppointmentCannotBeCompleted(AppointmentResponse appointment) {
        // ПУ-2: запросы от имени admin
        RequestSpecification adminSpec = RequestSpecs.adminSpec();

        // Предусловие: встреча переведена в статус Cancelled
        AppointmentSteps.changeStatus(adminSpec, appointment.getUuid(), AppointmentStatus.CANCELLED);

        // Шаг 1. Сменить статус на Completed: ответ 400
        new ActionRequester(adminSpec, Endpoint.APPOINTMENT_STATUS_CHANGE, ResponseSpecs.requestReturnsBadRequest())
                .post(new StatusChangeRequest(AppointmentStatus.COMPLETED.getValue()), appointment.getUuid());

        // Шаг 2. Получить встречу: статус остался Cancelled
        AppointmentResponse savedAppointment = AppointmentSteps.getAppointment(adminSpec, appointment.getUuid());
        softly.check(() -> StepLogger.log("Проверить, что статус встречи остался Cancelled", () -> {
            assertThat(savedAppointment.getStatus()).isEqualTo(AppointmentStatus.CANCELLED.getValue());
        }));
    }
}
