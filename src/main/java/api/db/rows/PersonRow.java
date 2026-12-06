package api.db.rows;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Строка таблицы person — только столбцы, которые проверяет E2E-02
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PersonRow {
    private String gender;
    private String birthdate;
}
