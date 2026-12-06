package api.generators;

import api.models.Gender;
import org.apache.commons.lang3.RandomStringUtils;

import java.util.Random;

// Как в nbank-tests: случайные значения для тестовых данных.
public class RandomData {
    private static final Random random = new Random();

    private RandomData() {
    }

    // Добавляется к фамилии, чтобы поиск по фамилии не находил пациентов других тестов.
    // Только строчные буквы — цифры в имени могли бы повлиять на проверки поиска.
    public static String getUniqueSuffix() {
        return RandomStringUtils.insecure().nextAlphabetic(8).toLowerCase();
    }

    // Случайно только M или F: OTHER и UNKNOWN тест задаёт явно, если они нужны
    public static String getGender() {
        return random.nextBoolean() ? Gender.MALE.getValue() : Gender.FEMALE.getValue();
    }

    public static int getAge() {
        return 18 + random.nextInt(60);
    }

    // Имя заданной длины из латинских букв: первая заглавная, остальные строчные (граничные длины имени)
    public static String getName(int length) {
        return RandomStringUtils.insecure().nextAlphabetic(1).toUpperCase()
                + RandomStringUtils.insecure().nextAlphabetic(length - 1).toLowerCase();
    }

    // Случайное значение в формате JSESSIONID сервера: 32 шестнадцатеричных символа.
    // Такой сессии на сервере нет
    public static String getSessionId() {
        return RandomStringUtils.insecure().next(32, "0123456789ABCDEF");
    }

    // Телефон в международном формате: + и 11 цифр. Сервер формат не проверяет
    public static String getPhoneNumber() {
        return "+" + RandomStringUtils.insecure().nextNumeric(11);
    }
}
