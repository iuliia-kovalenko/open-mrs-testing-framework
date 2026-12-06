package api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentSearchRequest extends BaseModel {
    private String patientUuid;
    private String startDate;
    private String endDate;
    // Значение из AppointmentStatus; без него сервер возвращает встречи в любом статусе
    private String status;
}