package api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Тело POST /session: выбор локации для текущей сессии (то же, что выбор локации после входа в UI)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SessionLocationRequest extends BaseModel {
    private String sessionLocation;
}
