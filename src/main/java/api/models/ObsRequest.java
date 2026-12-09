package api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


// Один показатель: понятие (что измерили) и значение.
// Внутри приёма (POST /encounter) достаточно понятия и значения — пациента и время берёт приём.
// Отдельный показатель (POST /obs) передаёт пациента и время сам: person и obsDatetime.
// В приёме они пустые и в запрос не попадают (BaseModel: null не отправляется).
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ObsRequest extends BaseModel {
    private String concept;
    private Double value;
    private String person;
    private String obsDatetime;

    // Показатель внутри приёма
    public ObsRequest(String concept, Double value) {
        this.concept = concept;
        this.value = value;
    }
}
