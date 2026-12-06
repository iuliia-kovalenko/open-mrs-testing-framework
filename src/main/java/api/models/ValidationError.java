package api.models;

import lombok.AllArgsConstructor;
import lombok.Getter;

// Тексты ошибок валидации OpenMRS из ответа 400 (error.fieldErrors, error.globalErrors, error.message).
// Тексты взяты из ответов стенда: сервер отдаёт их на английском.
@Getter
@AllArgsConstructor
public enum ValidationError {
    NAME_REQUIRED("Person must have at least one non-deleted name"),
    GENDER_REQUIRED("Please select a gender"),
    DATE_IN_FUTURE("Cannot be a date in the future"),
    DATE_NONSENSICAL("Nonsensical date, please check."),
    NAME_TOO_LONG("This value exceeds the maximum length of 50 permitted for this field."),
    IDENTIFIER_IN_USE("Identifier %s already in use by another patient"),
    VISIT_OVERLAPS("This visit overlaps with another visit of the same patient."),
    // Для показателей вне допустимого диапазона сервер вместо текста отдаёт ключ сообщения
    VALUE_TOO_HIGH("error.value.outOfRange.high"),
    VALUE_TOO_LOW("error.value.outOfRange.low"),
    APPOINTMENT_PATIENT_REQUIRED("Appointment cannot be created without Patient"),
    APPOINTMENT_SERVICE_REQUIRED("Appointment cannot be created without Service"),
    // Сейчас сервер отдаёт этот текст с ответом 500 (дефект, тест APT-14 отключён)
    START_DATE_REQUIRED("StartDate is not provided");

    private final String message;

    // Текст с подставленными значениями: IDENTIFIER_IN_USE.format("10009JG")
    public String format(Object... args) {
        return String.format(message, args);
    }
}
