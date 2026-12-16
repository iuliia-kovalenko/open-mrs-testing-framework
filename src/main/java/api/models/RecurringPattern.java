package api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


// Шаблон повторения встречи: type — WEEK или DAY, period — каждые сколько недель (дней),
// frequency — сколько встреч создать, daysOfWeek — дни недели: MONDAY, TUESDAY...
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RecurringPattern extends BaseModel {
    private String type;
    private Integer period;
    private Integer frequency;
    private List<String> daysOfWeek;
}
