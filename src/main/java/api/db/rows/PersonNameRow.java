package api.db.rows;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Строка таблицы person_name
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PersonNameRow {
    private String givenName;
    private String familyName;
}
