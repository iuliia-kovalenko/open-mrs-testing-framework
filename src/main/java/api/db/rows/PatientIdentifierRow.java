package api.db.rows;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Строка таблицы patient_identifier
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PatientIdentifierRow {
    private String identifier;
}
