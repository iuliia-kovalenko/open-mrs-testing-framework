package api.models;

import api.generators.GeneratingRule;
import api.generators.NotGenerated;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Тело POST /user. Логин и пароль генерирует RandomModelGenerator. Пароль подходит под парольную политику стенда:
// не короче 8 символов, есть заглавные и строчные буквы и цифры, не совпадает с логином
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CreateUserRequest extends BaseModel {
    @GeneratingRule(regex = "^autotest[a-z]{8}$")
    private String username;
    @GeneratingRule(regex = "^[A-Z][a-z]{7}[0-9]{2}$")
    private String password;
    // Персона пользователя (имя и пол) создаётся вместе с ним; её задаёт UserSteps
    @NotGenerated
    private PersonRequest person;
}
