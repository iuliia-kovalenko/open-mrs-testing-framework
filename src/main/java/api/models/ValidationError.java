package api.models;

import lombok.AllArgsConstructor;
import lombok.Getter;

// Тексты ошибок валидации OpenMRS из ответа 400 (error.fieldErrors и error.globalErrors).
// Тексты взяты из ответов стенда: сервер отдаёт их на английском.
@Getter
@AllArgsConstructor
public enum ValidationError {
    NAME_REQUIRED("Person must have at least one non-deleted name"),
    GENDER_REQUIRED("Please select a gender"),
    DATE_IN_FUTURE("Cannot be a date in the future"),
    DATE_NONSENSICAL("Nonsensical date, please check."),
    NAME_TOO_LONG("This value exceeds the maximum length of 50 permitted for this field.");

    private final String message;
}
