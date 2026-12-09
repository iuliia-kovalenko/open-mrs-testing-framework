package api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


// Тело POST /recurring-appointments: первая встреча и шаблон, по которому сервер создаёт остальные
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RecurringAppointmentRequest extends BaseModel {
    private AppointmentRequest appointmentRequest;
    private RecurringPattern recurringPattern;
}
