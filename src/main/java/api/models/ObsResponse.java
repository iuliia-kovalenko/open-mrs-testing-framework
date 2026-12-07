package api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


// Показатель в ответе
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ObsResponse extends BaseModel {
    private String uuid;
    private RefResponse concept;
    private RefResponse encounter;
    // Число для показателей (вес, температура) или текст для заметки, поэтому Object
    private Object value;

    // Сервер отдаёт числа то с дробной частью (70.0), то без неё (давление 120) —
    // приводим любое число к Double, чтобы 120 и 120.0 сравнивались как равные. Текст остаётся текстом.
    public void setValue(Object value) {
        this.value = value instanceof Number number ? number.doubleValue() : value;
    }
}
