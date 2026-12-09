package api.db;

import api.configs.Config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// ПУ-9: SQL-запросы к базе стенда через JDBC.
// Каждый метод открывает соединение, выполняет один запрос и закрывает соединение (try-with-resources).
// Значения подставляются через «?» (PreparedStatement), а не склейкой строк — так нет SQL-инъекций.
public class DbClient {

    // READ COMMITTED вместо уровня по умолчанию (REPEATABLE READ): запросы тестов не блокируют «промежутки» индексов.
    // Иначе DELETE очистки блокирует промежуток в конце индекса obs по пациенту, куда сервер в соседнем потоке
    // вставляет показатели нового пациента, а сам ждёт строку, которую этот сервер ещё не сохранил.
    // MariaDB видит взаимное ожидание (deadlock) и обрывает запрос сервера: тест соседа получает 500
    private static Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection(
                Config.getProperty("db.url"),
                Config.getProperty("db.user"),
                Config.getProperty("db.password"));
        connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
        return connection;
    }

    // Количество строк, которые вернул запрос
    public static int countRows(String sql, String uuid) {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid);
            try (ResultSet resultSet = statement.executeQuery()) {
                int count = 0;
                while (resultSet.next()) {
                    count++;
                }
                return count;
            }
        } catch (SQLException e) {
            throw new RuntimeException("SQL failed: " + sql, e);
        }
    }

    // DELETE, UPDATE или INSERT без параметров; возвращает количество затронутых строк
    public static int update(String sql) {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("SQL failed: " + sql, e);
        }
    }

    // DELETE, UPDATE или INSERT; возвращает количество затронутых строк
    public static int update(String sql, String uuid) {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid);
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("SQL failed: " + sql, e);
        }
    }

    // Первая строка результата, разложенная в модель через mapper. Нет строк — падаем с понятным текстом, а не NullPointerException в тесте
    public static <T> T getRow(String sql, String uuid, RowMapper<T> mapper) {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new IllegalStateException("No rows for uuid " + uuid + ": " + sql);
                }
                return mapper.map(resultSet);
            }
        } catch (SQLException e) {
            throw new RuntimeException("SQL failed: " + sql, e);
        }
    }
}
