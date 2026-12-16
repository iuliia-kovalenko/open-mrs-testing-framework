package api.models;

import lombok.AllArgsConstructor;
import lombok.Getter;

// Статус встречи — значения и порядок как в enum AppointmentStatus модуля appointments.
// Не путать с типом встречи (AppointmentKind): у них совпадает значение "Scheduled".
//
// value — значение в API и в базе; label — как статус подписан в UI.
// Подпись UI берёт из английского перевода esm-appointments-app по ключу, равному value.
// Для WaitList и Arrived перевода нет — UI показывает само значение.
@Getter
@AllArgsConstructor
public enum AppointmentStatus {
    REQUESTED("Requested", "Requested"),
    WAIT_LIST("WaitList", "WaitList"),
    SCHEDULED("Scheduled", "Scheduled"),
    ARRIVED("Arrived", "Arrived"),
    CHECKED_IN("CheckedIn", "Checked in"),
    COMPLETED("Completed", "Completed"),
    CANCELLED("Cancelled", "Cancelled"),
    MISSED("Missed", "Missed");

    private final String value;
    private final String label;
}
