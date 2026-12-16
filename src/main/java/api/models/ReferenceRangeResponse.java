package api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


// Допустимые границы значения показателя для конкретного пациента (GET /conceptreferencerange).
// hiAbsolute и lowAbsolute — абсолютные границы: значение за ними сервер не сохраняет (ответ 400).
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ReferenceRangeResponse extends BaseModel {
    private String uuid;
    private Double hiAbsolute;
    private Double lowAbsolute;
    private String units;
}
