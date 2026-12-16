package api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

// Пользователь в ответе. userProperties приходят при ?v=full: в них сервер хранит
// счётчик неверных паролей и отметку о блокировке (см. UserProperty)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserResponse extends BaseModel {
    private String uuid;
    private String username;
    private String systemId;
    private RefResponse person;
    private Map<String, String> userProperties;
}
