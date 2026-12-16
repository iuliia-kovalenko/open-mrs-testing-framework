package api.models;

import lombok.AllArgsConstructor;
import lombok.Getter;

// Свойства пользователя (userProperties), в которых сервер ведёт учёт неверных паролей
@Getter
@AllArgsConstructor
public enum UserProperty {
    // Число неверных паролей подряд; после успешного входа сбрасывается в 0
    LOGIN_ATTEMPTS("loginAttempts"),
    // Время блокировки учётной записи; появляется, когда неверных паролей больше допустимого
    LOCKOUT_TIMESTAMP("lockoutTimestamp");

    private final String value;
}
