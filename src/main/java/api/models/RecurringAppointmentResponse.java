package api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


// Элемент ответа POST /recurring-appointments: сервер возвращает массив, в каждом элементе — одна созданная встреча
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RecurringAppointmentResponse extends BaseModel {
    private AppointmentResponse appointmentDefaultResponse;
}
