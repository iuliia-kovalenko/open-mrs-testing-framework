package api.models;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

// Пол в OpenMRS — одна буква. Набор значений задаёт форма регистрации O3 (male, female, other, unknown → M, F, O, U):
// сервер список не проверяет, у пациента пол только обязателен.
@Getter
@AllArgsConstructor
public enum Gender {
    MALE("M"),
    FEMALE("F"),
    OTHER("O"),
    UNKNOWN("U");

    private final String value;

    // Пол по букве из API (M, F, O, U)
    public static Gender fromValue(String value) {
        return Arrays.stream(values())
                .filter(gender -> gender.getValue().equals(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Неизвестный пол: " + value));
    }
}
