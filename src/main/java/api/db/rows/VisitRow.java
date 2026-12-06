package api.db.rows;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Строка таблицы visit: date_stopped заполнен — визит закрыт
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VisitRow {
    private String dateStopped;
}
