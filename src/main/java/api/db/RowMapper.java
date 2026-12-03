package api.db;

import java.sql.ResultSet;
import java.sql.SQLException;

// Как разложить текущую строку ResultSet в модель. Свой интерфейс, а не Function:
// методы ResultSet бросают проверяемое SQLException, а Function его не пропускает.
@FunctionalInterface
public interface RowMapper<T> {
    T map(ResultSet resultSet) throws SQLException;
}
