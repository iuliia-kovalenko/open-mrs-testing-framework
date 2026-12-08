package api.requests.skeleton;

import lombok.AllArgsConstructor;
import lombok.Getter;
import api.models.AppointmentConflictsResponse;
import api.models.AppointmentRequest;
import api.models.AppointmentResponse;
import api.models.AppointmentSearchRequest;
import api.models.AppointmentService;
import api.models.BaseModel;
import api.models.CreatePatientRequest;
import api.models.CreateUserRequest;
import api.models.CreateVisitRequest;
import api.models.EncounterRequest;
import api.models.EncounterResponse;
import api.models.GeneratedIdentifierResponse;
import api.models.ObsRequest;
import api.models.ObsResponse;
import api.models.PatientResponse;
import api.models.PersonNameRequest;
import api.models.PersonNameResponse;
import api.models.PersonResponse;
import api.models.RecurringAppointmentRequest;
import api.models.RecurringAppointmentResponse;
import api.models.RefResponse;
import api.models.ReferenceRangeResponse;
import api.models.SessionResponse;
import api.models.StatusChangeRequest;
import api.models.SystemSettingResponse;
import api.models.UserResponse;
import api.models.VisitResponse;

@Getter
@AllArgsConstructor
public enum Endpoint {

    // Сессия и справочники
    SESSION("/session", BaseModel.class, SessionResponse.class),
    LOCATION("/location", BaseModel.class, RefResponse.class),
    PATIENT_IDENTIFIER_TYPE("/patientidentifiertype", BaseModel.class, RefResponse.class),
    IDGEN_SOURCE("/idgen/identifiersource", BaseModel.class, RefResponse.class),
    VISIT_TYPE("/visittype", BaseModel.class, RefResponse.class),
    ENCOUNTER_TYPE("/encountertype", BaseModel.class, RefResponse.class),
    APPOINTMENT_SERVICE("/appointmentService/all/default", BaseModel.class, AppointmentService.class),
    CONCEPT_REFERENCE_RANGE("/conceptreferencerange", BaseModel.class, ReferenceRangeResponse.class),
    PERSON_ATTRIBUTE_TYPE("/personattributetype", BaseModel.class, RefResponse.class),
    SYSTEM_SETTING("/systemsetting", BaseModel.class, SystemSettingResponse.class),

    // Пациент
    PATIENT("/patient", CreatePatientRequest.class, PatientResponse.class),
    IDGEN_IDENTIFIER("/idgen/identifiersource/{sourceUuid}/identifier", BaseModel.class, GeneratedIdentifierResponse.class),
    PERSON_NAME("/person/{personUuid}/name/{nameUuid}", PersonNameRequest.class, PersonNameResponse.class),

    // Пользователи. PERSON нужен для удаления персоны, созданной вместе с пользователем
    USER("/user", CreateUserRequest.class, UserResponse.class),
    PERSON("/person", BaseModel.class, PersonResponse.class),

    // Встречи
    APPOINTMENT("/appointment", AppointmentRequest.class, AppointmentResponse.class),
    APPOINTMENT_STATUS_CHANGE("/appointments/{appointmentUuid}/status-change", StatusChangeRequest.class, AppointmentResponse.class),
    APPOINTMENT_SEARCH("/appointments/search", AppointmentSearchRequest.class, AppointmentResponse.class),
    APPOINTMENT_CONFLICTS("/appointments/conflicts", AppointmentRequest.class, AppointmentConflictsResponse.class),
    RECURRING_APPOINTMENT("/recurring-appointments", RecurringAppointmentRequest.class, RecurringAppointmentResponse.class),

    // Приём
    VISIT("/visit", CreateVisitRequest.class, VisitResponse.class),
    ENCOUNTER("/encounter", EncounterRequest.class, EncounterResponse.class),
    OBS("/obs", ObsRequest.class, ObsResponse.class);

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}