package api.requests.steps;

import api.generators.TestDates;
import io.restassured.specification.RequestSpecification;
import api.models.AppointmentConflictsResponse;
import api.models.AppointmentKind;
import api.models.AppointmentRequest;
import api.models.AppointmentResponse;
import api.models.AppointmentSearchRequest;
import api.models.AppointmentStatus;
import api.models.RecurringAppointmentRequest;
import api.models.RecurringAppointmentResponse;
import api.models.RecurringPattern;
import api.models.StatusChangeRequest;
import api.models.TestPatient;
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

    // Запрос еженедельных встреч: первая — в start, всего count встреч в тот же день недели и в то же время
    public static RecurringAppointmentRequest createWeeklyAppointmentsRequest(
            TestPatient patient, ZonedDateTime start, int count) {

        return RecurringAppointmentRequest.builder()
                .appointmentRequest(createAppointmentRequest(patient, start))
                .recurringPattern(RecurringPattern.builder()
                        .type("WEEK")
                        .period(1)
                        .frequency(count)
                        .daysOfWeek(List.of(start.getDayOfWeek().name()))
                        .build())
                .build();
    }

    // Создание повторяющихся встреч: сервер сам рассчитывает даты по шаблону и возвращает все встречи
    public static List<AppointmentResponse> createRecurringAppointments(
            RequestSpecification spec, RecurringAppointmentRequest request) {

        return StepLogger.log("Создать повторяющиеся записи на приём",
                () -> Arrays.stream(new ActionRequester(
                                spec,
                                Endpoint.RECURRING_APPOINTMENT,
                                ResponseSpecs.requestReturnsOk())
                                .post(request)
                                .extract()
                                .as(RecurringAppointmentResponse[].class))
                        .map(RecurringAppointmentResponse::getAppointmentDefaultResponse)
                        .toList());
    }

    // Изменение встречи (перенос на другое время): тот же POST /appointment, но с UUID встречи в запросе
    public static AppointmentResponse updateAppointment(
            RequestSpecification spec, AppointmentRequest request) {

        return StepLogger.log("Изменить запись на приём",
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

        return search(spec, searchRequestForDays(patientUuid, day, 1).build());
    }

    // Поиск встреч пациента на указанную дату в одном статусе
    public static List<AppointmentResponse> searchByDate(
            RequestSpecification spec,
            String patientUuid,
            ZonedDateTime day,
            AppointmentStatus status) {

        return search(spec, searchRequestForDays(patientUuid, day, 1)
                .status(status.getValue())
                .build());
    }

    // Поиск встреч пациента за days дней, начиная с даты day
    public static List<AppointmentResponse> searchByDays(
            RequestSpecification spec,
            String patientUuid,
            ZonedDateTime day,
            int days) {

        return search(spec, searchRequestForDays(patientUuid, day, days).build());
    }

    // Поиск встреч всех пациентов на указанную дату
    public static List<AppointmentResponse> searchAllByDate(
            RequestSpecification spec,
            ZonedDateTime day) {

        return search(spec, searchRequestForDays(null, day, 1).build());
    }

    // Сервер возвращает встречи по возрастанию времени начала (проверяет APT-04)
    private static List<AppointmentResponse> search(
            RequestSpecification spec,
            AppointmentSearchRequest request) {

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

    // Период поиска: с начала дня day на days дней. Без пациента (null) поле не отправляется —
    // сервер ищет встречи всех пациентов
    private static AppointmentSearchRequest.AppointmentSearchRequestBuilder searchRequestForDays(
            String patientUuid, ZonedDateTime day, int days) {

        ZonedDateTime start = day.toLocalDate()
                .atStartOfDay(day.getZone());

        return AppointmentSearchRequest.builder()
                .patientUuid(patientUuid)
                .startDate(TestDates.format(start))
                .endDate(TestDates.format(
                        start.plusDays(days).minusSeconds(1)));
    }

    // Конфликты новой встречи: встречи, с которыми она пересекается, по типу конфликта (ответ 200).
    // Сервер только предупреждает о конфликте и сохранить встречу не мешает (правило R8)
    public static AppointmentConflictsResponse getConflicts(RequestSpecification spec, AppointmentRequest request) {
        return new ValidatedActionRequester<AppointmentConflictsResponse>(spec, Endpoint.APPOINTMENT_CONFLICTS,
                ResponseSpecs.requestReturnsOk())
                .post(request);
    }

    // Если конфликтов нет, сервер отвечает 204 без тела — это и проверяет спецификация
    public static void checkNoConflicts(RequestSpecification spec, AppointmentRequest request) {
        new ActionRequester(spec, Endpoint.APPOINTMENT_CONFLICTS, ResponseSpecs.requestReturnsNoContent())
                .post(request);
    }
}