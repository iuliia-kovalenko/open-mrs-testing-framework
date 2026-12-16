package api.models;

import lombok.AllArgsConstructor;
import lombok.Data;

// Учётная запись, созданная тестом. Как и TestPatient, собирает данные из запроса и ответа:
// пароль есть только в запросе, а uuid пользователя и его персоны сервер возвращает в ответе
@Data
@AllArgsConstructor
public class TestUser {
    private String uuid;
    private String personUuid;
    private String username;
    private String password;
}
