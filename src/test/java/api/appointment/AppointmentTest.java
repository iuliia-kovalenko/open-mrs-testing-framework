package api.appointment;

import base.BaseTest;
import api.generators.TestDates;
import io.restassured.specification.RequestSpecification;
import api.models.AppointmentConflictsResponse;
import api.models.AppointmentRequest;
import api.models.AppointmentResponse;
import api.models.AppointmentStatus;
import api.models.TestPatient;
import api.models.comparison.ModelAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import common.reporting.StepLogger;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.ValidatedActionRequester;
import api.requests.steps.AppointmentSteps;
import api.specs.RequestSpecs;
import common.annotations.WithAppointment;
import common.annotations.WithPatient;
import api.specs.ResponseSpecs;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

public class AppointmentTest extends BaseTest {

    // APT-15: сколько еженедельных встреч создаём
    private static final int WEEKLY_COUNT = 4;

    @Test
    @Tag("P0")
    @DisplayName("APT-02: создание встречи в статусе Scheduled")
    @WithPatient // ПУ-4: пациент создан через API
    public void appointmentIsCreated(TestPatient patient) {

        RequestSpecification spec = RequestSpecs.adminSpec();

        // Формируем запрос
        AppointmentRequest request = AppointmentSteps.createAppointmentRequest(patient);

        // POST /appointment, ожидаем 200
        AppointmentResponse created = new ValidatedActionRequester<AppointmentResponse>(
                spec, Endpoint.APPOINTMENT, ResponseSpecs.requestReturnsOk()
        ).post(request);

        softly.check(() -> StepLogger.log("Проверить, что UUID созданной встречи не пустой", () -> {
            assertThat(created.getUuid()).isNotBlank();}));
        softly.check(() -> StepLogger.log("Проверить, что встреча имеет статус Scheduled", () -> {
            assertThat(created.getStatus()).isEqualTo(AppointmentStatus.SCHEDULED.getValue());}));
        softly.check(() -> StepLogger.log("Проверить соответствие данных встречи запросу", () -> {
            ModelAssertions.assertThatModels(request, created).match();}));
        softly.check(() -> StepLogger.log("Проверить время начала встречи", () -> {
            assertThat(created.getStartDateTime()).isEqualTo(TestDates.toEpochMillis(request.getStartDateTime()));}));
        softly.check(() -> StepLogger.log("Проверить время окончания встречи", () -> {
            assertThat(created.getEndDateTime()).isEqualTo(TestDates.toEpochMillis(request.getEndDateTime()));}));
    }

    @Test
    @Tag("P0")
    @DisplayName("APT-03: встреча находится поиском на дату")
    @WithPatient     // ПУ-4: пациент создан через API
    @WithAppointment // ПУ-5: для пациента создана встреча на завтра в 10:00
    public void appointmentFoundByDate(TestPatient patient, AppointmentResponse appointment) {

        RequestSpecification spec = RequestSpecs.adminSpec();

        // Для поиска берём дату созданной встречи
        ZonedDateTime appointmentDate = Instant.ofEpochMilli(appointment.getStartDateTime()).atZone(ZoneOffset.UTC);

        List<AppointmentResponse> found = AppointmentSteps.searchByDate(spec, patient.getUuid(), appointmentDate);

        softly.check(() -> StepLogger.log("Проверить наличие созданной встречи в результатах поиска", () -> {
            assertThat(found).extracting(AppointmentResponse::getUuid).contains(appointment.getUuid());}));
    }

    @Test
    @Tag("P1")
    @DisplayName("APT-05: перенос встречи на другое время")
    @WithPatient     // ПУ-4: пациент создан через API
    @WithAppointment // ПУ-5: для пациента создана встреча на завтра в 10:00
    public void appointmentIsRescheduled(TestPatient patient, AppointmentResponse appointment) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();

        // Шаг 1. POST /appointment с UUID встречи и новым временем: на 5 часов позже, ожидаем 200
        ZonedDateTime newStart = TestDates.fromEpochMillis(appointment.getStartDateTime()).plusHours(5);
        AppointmentRequest request = AppointmentSteps.createAppointmentRequest(patient, newStart);
        request.setUuid(appointment.getUuid());
        AppointmentSteps.updateAppointment(spec, request);

        // Шаг 2. Получить встречу: время новое, статус Scheduled, UUID прежний
        AppointmentResponse saved = AppointmentSteps.getAppointment(spec, appointment.getUuid());
        softly.check(() -> StepLogger.log("Проверить новое время, статус и UUID встречи", () -> {
            assertThat(saved)
                    .returns(appointment.getUuid(), AppointmentResponse::getUuid)
                    .returns(TestDates.toEpochMillis(request.getStartDateTime()), AppointmentResponse::getStartDateTime)
                    .returns(TestDates.toEpochMillis(request.getEndDateTime()), AppointmentResponse::getEndDateTime)
                    .returns(AppointmentStatus.SCHEDULED.getValue(), AppointmentResponse::getStatus);
        }));
    }

    @Test
    @Tag("P1")
    @DisplayName("APT-06: отменённая встреча получает статус Cancelled и исключается из встреч в статусе Scheduled")
    @WithPatient     // ПУ-4: пациент создан через API
    @WithAppointment // ПУ-5: для пациента создана встреча на завтра в 10:00
    public void cancelledAppointmentIsExcludedFromScheduled(TestPatient patient, AppointmentResponse appointment) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();

        // Шаг 1. Сменить статус на Cancelled, ожидаем 200
        AppointmentSteps.changeStatus(spec, appointment.getUuid(), AppointmentStatus.CANCELLED);

        // Шаг 2. Получить встречу и встречи пациента в статусе Scheduled на её дату
        AppointmentResponse saved = AppointmentSteps.getAppointment(spec, appointment.getUuid());
        List<AppointmentResponse> scheduled = AppointmentSteps.searchByDate(spec, patient.getUuid(),
                TestDates.fromEpochMillis(appointment.getStartDateTime()), AppointmentStatus.SCHEDULED);

        softly.check(() -> StepLogger.log("Проверить статус Cancelled", () -> {
            assertThat(saved.getStatus()).isEqualTo(AppointmentStatus.CANCELLED.getValue());
        }));
        softly.check(() -> StepLogger.log("Проверить, что встречи нет среди встреч в статусе Scheduled", () -> {
            assertThat(scheduled).extracting(AppointmentResponse::getUuid).doesNotContain(appointment.getUuid());
        }));
    }

    @Test
    @Tag("P1")
    @DisplayName("APT-09: двойная запись — сервер предупреждает о конфликте PATIENT_DOUBLE_BOOKING, но вторую встречу создаёт")
    @WithPatient     // ПУ-4: пациент создан через API
    @WithAppointment // ПУ-5: для пациента создана встреча на завтра в 10:00
    public void doubleBookingIsWarnedButAllowed(TestPatient patient, AppointmentResponse appointment) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();

        // Запрос на то же время, что у существующей встречи
        ZonedDateTime start = TestDates.fromEpochMillis(appointment.getStartDateTime());
        AppointmentRequest request = AppointmentSteps.createAppointmentRequest(patient, start);

        // Шаг 1. POST /appointments/conflicts: конфликт PATIENT_DOUBLE_BOOKING с существующей встречей
        AppointmentConflictsResponse conflicts = AppointmentSteps.getConflicts(spec, request);
        softly.check(() -> StepLogger.log("Проверить конфликт PATIENT_DOUBLE_BOOKING с существующей встречей", () -> {
            assertThat(conflicts.getPatientDoubleBooking())
                    .extracting(AppointmentResponse::getUuid)
                    .containsExactly(appointment.getUuid());
        }));
        softly.check(() -> StepLogger.log("Проверить, что других конфликтов нет", () -> {
            assertThat(conflicts.getServiceUnavailable()).isNullOrEmpty();
        }));

        // Шаг 2. POST /appointment на то же время: ответ 200, вторая встреча создана (R8)
        AppointmentResponse second = AppointmentSteps.createAppointment(spec, request);
        List<AppointmentResponse> found = AppointmentSteps.searchByDate(spec, patient.getUuid(), start);
        softly.check(() -> StepLogger.log("Проверить, что у пациента две встречи на это время", () -> {
            assertThat(found).extracting(AppointmentResponse::getUuid)
                    .containsExactlyInAnyOrder(appointment.getUuid(), second.getUuid());
        }));
    }

    @Test
    @Tag("P2")
    @DisplayName("APT-12: встреча на прошедшее время создаётся и есть в расписании")
    @WithPatient // ПУ-4: пациент создан через API
    public void appointmentInPastIsCreated(TestPatient patient) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();

        // Шаг 1. POST /appointment со временем начала на 2 часа раньше текущего: ответ 200 (R9)
        ZonedDateTime start = TestDates.now().minusHours(2).withNano(0);
        AppointmentResponse created = AppointmentSteps.createAppointment(spec, patient, start);

        // Шаг 2. Поиск встреч на дату встречи. Обычно это текущая дата, а с 00:00 до 02:00 UTC — вчерашняя
        List<AppointmentResponse> found = AppointmentSteps.searchByDate(spec, patient.getUuid(), start);
        softly.check(() -> StepLogger.log("Проверить, что встреча есть в расписании", () -> {
            assertThat(found).extracting(AppointmentResponse::getUuid).contains(created.getUuid());
        }));
    }

    @Test
    @Tag("P2")
    @DisplayName("APT-15: еженедельные встречи (4 раза) создаются на правильные даты")
    @WithPatient // ПУ-4: пациент создан через API
    public void weeklyAppointmentsAreCreatedOnCorrectDates(TestPatient patient) {
        // ПУ-2: запросы от имени admin
        RequestSpecification spec = RequestSpecs.adminSpec();
        ZonedDateTime start = TestDates.dayFromTodayAt(7, 10);

        // Шаг 1. POST /recurring-appointments: еженедельно, 4 встречи, ожидаем 200
        AppointmentSteps.createRecurringAppointments(spec,
                AppointmentSteps.createWeeklyAppointmentsRequest(patient, start, WEEKLY_COUNT));

        // Шаг 2. Поиск встреч пациента на 4 недели с даты первой встречи
        List<AppointmentResponse> found = AppointmentSteps.searchByDays(spec, patient.getUuid(), start, WEEKLY_COUNT * 7);

        // Ожидаем 4 встречи через 7 дней в одно и то же время; поиск возвращает их по возрастанию времени начала
        List<Long> expectedStarts = IntStream.range(0, WEEKLY_COUNT)
                .mapToObj(week -> start.plusWeeks(week).toInstant().toEpochMilli())
                .toList();
        softly.check(() -> StepLogger.log("Проверить 4 встречи с интервалом 7 дней в одно время", () -> {
            assertThat(found).extracting(AppointmentResponse::getStartDateTime)
                    .containsExactlyElementsOf(expectedStarts);
        }));
    }
}
