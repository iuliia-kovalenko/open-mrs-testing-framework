package api.models;

import api.generators.GeneratingRule;
import api.generators.NotGenerated;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Имя пациента. Значения генерирует RandomModelGenerator по регулярному выражению
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PersonNameRequest extends BaseModel {
    @GeneratingRule(regex = "^[A-Z][a-z]{5,9}$")
    private String givenName;
    // Второе имя необязательно: у пациента по умолчанию его нет, тест задаёт его сам
    @NotGenerated
    private String middleName;
    @GeneratingRule(regex = "^[A-Z][a-z]{5,9}$")
    private String familyName;
}
