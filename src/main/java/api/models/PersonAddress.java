package api.models;

import api.generators.GeneratingRule;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Адрес пациента. Одна модель и для запроса, и для ответа: поля адреса в них одинаковые,
// а служебные поля ответа (uuid, preferred) тестам не нужны. Значения генерирует RandomModelGenerator
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PersonAddress extends BaseModel {
    @GeneratingRule(regex = "^[A-Z][a-z]{4,9} street [1-9][0-9]?$")
    private String address1;
    @GeneratingRule(regex = "^[A-Z][a-z]{4,9}$")
    private String cityVillage;
    @GeneratingRule(regex = "^[A-Z][a-z]{4,9}$")
    private String stateProvince;
    @GeneratingRule(regex = "^[A-Z][a-z]{4,9}$")
    private String country;
    @GeneratingRule(regex = "^[0-9]{5}$")
    private String postalCode;
}
