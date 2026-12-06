package api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Настройка сервера (global property): имя и значение строкой
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SystemSettingResponse extends BaseModel {
    private String property;
    private String value;
}
