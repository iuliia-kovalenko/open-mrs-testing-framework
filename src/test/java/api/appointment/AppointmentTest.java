package api.appointment;

import base.BaseTest;
import api.generators.TestDates;
import io.restassured.specification.RequestSpecification;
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

import static org.assertj.core.api.Assertions.assertThat;

public class AppointmentTest extends BaseTest {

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
}