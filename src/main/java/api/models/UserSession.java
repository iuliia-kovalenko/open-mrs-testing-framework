package api.models;

import lombok.AllArgsConstructor;
import lombok.Data;

// Результат входа: cookie сессии и признак входа из тела GET /session.
// Сервер выдаёт cookie и при неверном пароле — тогда это сессия без входа (authenticated = false)
@Data
@AllArgsConstructor
public class UserSession {
    private String sessionId;
    private Boolean authenticated;
}
