package api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Атрибут пациента в ответе: тип атрибута приходит ссылкой {uuid, display}
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PersonAttributeResponse extends BaseModel {
    private RefResponse attributeType;
    private String value;
}
