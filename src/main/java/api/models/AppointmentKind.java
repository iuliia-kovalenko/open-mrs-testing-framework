package api.models;

import lombok.AllArgsConstructor;
import lombok.Getter;

// Тип встречи: по записи, без записи, онлайн — значения как в enum AppointmentKind модуля appointments.
// Не путать со статусом встречи (AppointmentStatus): у них совпадает значение "Scheduled".
@Getter
@AllArgsConstructor
public enum AppointmentKind {
    SCHEDULED("Scheduled"),
    WALK_IN("WalkIn"),
    VIRTUAL("Virtual");

    private final String value;
}
