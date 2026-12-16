package api.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

// Ответ POST /appointments/conflicts: встречи, с которыми пересекается новая, по типу конфликта.
// Сервер присылает только те типы, по которым конфликт есть: {"PATIENT_DOUBLE_BOOKING": [...]}
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AppointmentConflictsResponse extends BaseModel {
    // У пациента уже есть встреча на это время
    @JsonProperty("PATIENT_DOUBLE_BOOKING")
    private List<AppointmentResponse> patientDoubleBooking;
    // Сервис в это время не работает
    @JsonProperty("SERVICE_UNAVAILABLE")
    private List<AppointmentResponse> serviceUnavailable;
}
