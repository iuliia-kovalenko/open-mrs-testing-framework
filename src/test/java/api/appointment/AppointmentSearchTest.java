package api.appointment;

import api.generators.TestDates;
import api.models.AppointmentRequest;
import api.models.AppointmentResponse;
import api.models.TestPatient;
import api.requests.steps.AppointmentSteps;
import api.requests.steps.ReferenceSteps;
import api.specs.RequestSpecs;
import base.BaseTest;
import common.annotations.WithPatient;
import common.reporting.StepLogger;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

// Поиск встреч: POST /appointments/search
public class AppointmentSearchTest extends BaseTest {

    // Дата D для APT-04 — любая будущая: пациент новый, других встреч у него нет
    private static final int SEARCH_DAY = 7;

    // Отклонение от тест-плана, шаг 2: фильтра по сервису в POST /appointments/search нет —
    // сервер не учитывает serviceUuid и возвращает встречи всех сервисов (проверено на стенде).
    // Расписание фильтрует по сервису сам интерфейс, по сервису каждой встречи в ответе.
    // Поэтому вместо фильтра проверяем, что у каждой найденной встречи указан её сервис.
    @Test
    @Tag("P1")
    @DisplayName("APT-04: поиск на дату возвращает только встречи этой даты по возрастанию времени начала")
    @WithPatient // ПУ-4: пациент создан через API
    public void searchReturnsOnlyAppointmentsOfDateSortedByTime(TestPatient patient) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();
        String outpatientService = ReferenceSteps.getAppointmentServiceUuid();
        String generalMedicineService =
                ReferenceSteps.getAppointmentServiceUuid(ReferenceSteps.GENERAL_MEDICINE_SERVICE);

        // Предусловие: на дату D две встречи в разных сервисах, сначала поздняя (11:00), потом ранняя (09:00);
        // на D+1 — ещё одна
        AppointmentRequest lateRequest = AppointmentSteps.createAppointmentRequest(patient,
                TestDates.dayFromTodayAt(SEARCH_DAY, 11));
        lateRequest.setServiceUuid(generalMedicineService);
        AppointmentResponse late = AppointmentSteps.createAppointment(spec, lateRequest);
        ZonedDateTime day = TestDates.dayFromTodayAt(SEARCH_DAY, 9);
        AppointmentResponse early = AppointmentSteps.createAppointment(spec, patient, day);
        AppointmentSteps.createAppointment(spec, patient, TestDates.dayFromTodayAt(SEARCH_DAY + 1, 10));

        // Шаг 1. Поиск встреч на дату D
        List<AppointmentResponse> found = AppointmentSteps.searchByDate(spec, patient.getUuid(), day);

        softly.check(() -> StepLogger.log("Проверить: найдены только встречи даты D, по возрастанию времени начала", () -> {
            assertThat(found).extracting(AppointmentResponse::getUuid)
                    .containsExactly(early.getUuid(), late.getUuid());
        }));
        softly.check(() -> StepLogger.log("Проверить сервис каждой найденной встречи", () -> {
            assertThat(found).extracting(AppointmentResponse::getUuid, appointment -> appointment.getService().getUuid())
                    .containsExactly(
                            tuple(early.getUuid(), outpatientService),
                            tuple(late.getUuid(), generalMedicineService));
        }));
    }
}
