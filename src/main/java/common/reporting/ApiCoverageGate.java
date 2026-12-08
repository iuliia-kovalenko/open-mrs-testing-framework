package common.reporting;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Quality Gate покрытия API: читает итоги отчёта swagger-coverage и завершает сборку ошибкой,
// если покрытие ниже порога. Запуск после отчёта: mvn exec:java@api-coverage-gate.
// Аргументы: файл итогов, порог по методам и порог по условиям в процентах (свойства api.coverage.min.* в pom.xml)
public final class ApiCoverageGate {
    private ApiCoverageGate() {
    }

    public static void main(String[] args) throws IOException {
        Path resultsFile = Path.of(args[0]);
        double minOperations = Double.parseDouble(args[1]);
        double minConditions = Double.parseDouble(args[2]);
        if (!Files.exists(resultsFile)) {
            throw new IllegalStateException("Нет итогов отчёта " + resultsFile + ": сначала mvn exec:java@swagger-coverage");
        }
        JsonNode results = new ObjectMapper().readTree(resultsFile.toFile());

        // методы из описания API, которые тесты вызвали хотя бы раз: полное и частичное покрытие
        JsonNode operations = results.path("coverageOperationMap").path("counter");
        int calledOperations = operations.path("full").asInt() + operations.path("party").asInt();
        // условия внутри методов: коды ответов, параметры и тело запроса из описания
        JsonNode conditions = results.path("conditionCounter");

        List<String> failures = new ArrayList<>();
        check("методы, вызванные тестами", calledOperations, operations.path("all").asInt(), minOperations, failures);
        check("проверенные условия", conditions.path("covered").asInt(), conditions.path("all").asInt(), minConditions, failures);
        // методы без вызовов: сразу видно, где пропало покрытие
        results.path("zeroCall").forEach(operation -> System.out.println(
                "Без вызовов: " + operation.path("httpMethod").asText() + " " + operation.path("path").asText()));

        if (!failures.isEmpty()) {
            throw new IllegalStateException("Покрытие API ниже порога: " + String.join("; ", failures));
        }
    }

    private static void check(String metric, int covered, int all, double min, List<String> failures) {
        // пустые итоги (другой формат отчёта) дают 0% и не проходят проверку
        double percent = all == 0 ? 0 : 100.0 * covered / all;
        String line = String.format(Locale.ROOT, "%s: %d из %d (%.1f%%), порог %.1f%%", metric, covered, all, percent, min);
        System.out.println("Покрытие API, " + line);
        if (percent < min) {
            failures.add(line);
        }
    }
}
