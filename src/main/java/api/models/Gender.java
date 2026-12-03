package api.models;

import lombok.AllArgsConstructor;
import lombok.Getter;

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
}
