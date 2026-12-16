package api.db.rows;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Строка таблицы patient_appointment
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AppointmentRow {
    private String status;
}
