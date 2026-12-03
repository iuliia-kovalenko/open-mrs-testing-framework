package api.requests.steps;

import api.generators.TestDates;
import io.restassured.specification.RequestSpecification;
import api.models.*;
import common.reporting.StepLogger;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.ActionRequester;
import api.requests.skeleton.requests.SearchRequester;
import api.requests.skeleton.requests.ValidatedActionRequester;
import api.specs.ResponseSpecs;

import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class AppointmentSteps {

    // Формирование запроса встречи на завтра в 10:00 на 30 минут
    public static AppointmentRequest createAppointmentRequest(
            TestPatient patient) {

        return createAppointmentRequest(patient, TestDates.tomorrowAt(10));
    }

    // Формирование запроса встречи на 30 минут с указанного времени
    public static AppointmentRequest createAppointmentRequest(
            TestPatient patient, ZonedDateTime start) {

        return AppointmentRequest.builder()
                .patientUuid(patient.getUuid())
                .serviceUuid(ReferenceSteps.getAppointmentServiceUuid())
                .locationUuid(ReferenceSteps.getLocationUuid())
                .startDateTime(TestDates.format(start))
                .endDateTime(TestDates.format(start.plusMinutes(30)))
                .appointmentKind(AppointmentKind.SCHEDULED.getValue())
                .comments("autotest")
                .build();
    }

    // ПУ-5: создание встречи в статусе Scheduled
    public static AppointmentResponse createAppointment(
            RequestSpecification spec, TestPatient patient) {

        return createAppointment(spec,
                createAppointmentRequest(patient));
    }

    // ПУ-5 с выбранным временем начала, например на сегодня для списка встреч в UI (VIS-01)
    public static AppointmentResponse createAppointment(
            RequestSpecification spec, TestPatient patient, ZonedDateTime start) {

        return createAppointment(spec,
                createAppointmentRequest(patient, start));
    }

    // Создание встречи по готовому запросу
    public static AppointmentResponse createAppointment(
            RequestSpecification spec, AppointmentRequest request) {

        return StepLogger.log("Создать запись на приём",
                () -> new ValidatedActionRequester<AppointmentResponse>(
                        spec,
                        Endpoint.APPOINTMENT,
                        ResponseSpecs.requestReturnsOk())
                        .post(request));
    }

    // Изменение статуса встречи
    public static AppointmentResponse changeStatus(
            RequestSpecification spec,
            String appointmentUuid,
            AppointmentStatus status) {

        return StepLogger.log("Изменить статус записи на " + status.getValue(),
                () -> new ValidatedActionRequester<AppointmentResponse>(
                        spec,
                        Endpoint.APPOINTMENT_STATUS_CHANGE,
                        ResponseSpecs.requestReturnsOk())
                        .post(new StatusChangeRequest(status.getValue()),
                                appointmentUuid));
    }

    // Получение встречи по UUID
    public static AppointmentResponse getAppointment(
            RequestSpecification spec, String uuid) {

        return new SearchRequester(
                spec,
                Endpoint.APPOINTMENT,
                ResponseSpecs.requestReturnsOk())
                .search(Map.of("uuid", uuid))
                .extract()
                .as(AppointmentResponse.class);
    }

    // Поиск встреч пациента на указанную дату
    public static List<AppointmentResponse> searchByDate(
            RequestSpecification spec,
            String patientUuid,
            ZonedDateTime day) {

        ZonedDateTime start = day.toLocalDate()
                .atStartOfDay(day.getZone());

        AppointmentSearchRequest request =
                AppointmentSearchRequest.builder()
                        .patientUuid(patientUuid)
                        .startDate(TestDates.format(start))
                        .endDate(TestDates.format(
                                start.plusDays(1).minusSeconds(1)))
                        .build();

        AppointmentResponse[] responses =
                new ActionRequester(
                        spec,
                        Endpoint.APPOINTMENT_SEARCH,
                        ResponseSpecs.requestReturnsOk())
                        .post(request)
                        .extract()
                        .as(AppointmentResponse[].class);

        return Arrays.asList(responses);
    }

    // Если конфликтов нет, сервер отвечает 204 без тела — это и проверяет спецификация
    public static void checkNoConflicts(RequestSpecification spec, AppointmentRequest request) {
        new ActionRequester(spec, Endpoint.APPOINTMENT_CONFLICTS, ResponseSpecs.requestReturnsNoContent())
                .post(request);
    }
}