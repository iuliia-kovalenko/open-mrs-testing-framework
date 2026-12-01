package api.models;

import lombok.AllArgsConstructor;
import lombok.Getter;

// Статус встречи — значения и порядок как в enum AppointmentStatus модуля appointments.
// Не путать с типом встречи (AppointmentKind): у них совпадает значение "Scheduled".
@Getter
@AllArgsConstructor
public enum AppointmentStatus {
    REQUESTED("Requested"),
    WAIT_LIST("WaitList"),
    SCHEDULED("Scheduled"),
    ARRIVED("Arrived"),
    CHECKED_IN("CheckedIn"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    MISSED("Missed");

    private final String value;
}
