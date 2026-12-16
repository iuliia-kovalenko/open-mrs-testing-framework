package api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Атрибут пациента в запросе (например, телефон): тип атрибута передаётся строкой-UUID
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PersonAttributeRequest extends BaseModel {
    private String attributeType;
    private String value;
}
