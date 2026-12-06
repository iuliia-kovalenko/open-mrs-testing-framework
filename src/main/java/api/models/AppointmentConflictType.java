package api.models;

// Тип конфликта в ответе POST /appointments/conflicts — ключ объекта ответа:
// {"PATIENT_DOUBLE_BOOKING": [встречи, с которыми пересекается новая]}
public enum AppointmentConflictType {
    // У пациента уже есть встреча на это время
    PATIENT_DOUBLE_BOOKING,
    // Сервис в это время не работает
    SERVICE_UNAVAILABLE
}
