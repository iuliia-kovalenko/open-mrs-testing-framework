package api.generators;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

// Даты для запросов. Стенд работает в часовом поясе UTC.
// OpenMRS принимает два формата:
// дата рождения — 1990-05-10
// дата и время — 2026-11-24T10:00:00.000+0000
public class TestDates {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSZ");

    private TestDates() {
    }

    public static ZonedDateTime now() {
        return ZonedDateTime.now(ZoneOffset.UTC);
    }

    // Дата рождения человека, которому сейчас age лет
    public static String birthdateForAge(int age) {
        return birthdateForAge(age, 0);
    }

    // Дата рождения человека, которому сейчас years лет и months месяцев.
    // Так интерфейс регистрации рассчитывает дату рождения по примерному возрасту
    public static String birthdateForAge(int years, int months) {
        return now().toLocalDate().minusYears(years).minusMonths(months).format(DATE);
    }

    // Дата рождения человека, которому завтра исполнится age лет: сегодня ему age лет без одного дня
    public static String birthdateForAgeMinusOneDay(int age) {
        return now().toLocalDate().minusYears(age).plusDays(1).format(DATE);
    }

    // Дата без времени через days дней от сегодня (0 — сегодня, отрицательное — в прошлом)
    public static String dateFromToday(int days) {
        return now().toLocalDate().plusDays(days).format(DATE);
    }

    // Сегодня в указанный час (встреча в прошлом допустима — правило R9)
    public static ZonedDateTime todayAt(int hour) {
        return dayFromTodayAt(0, hour);
    }

    // Завтра в указанный час
    public static ZonedDateTime tomorrowAt(int hour) {
        return dayFromTodayAt(1, hour);
    }

    // Через days дней от сегодня в указанный час
    public static ZonedDateTime dayFromTodayAt(int days, int hour) {
        return now().toLocalDate().plusDays(days)
                .atTime(hour, 0).atZone(ZoneOffset.UTC);
    }

    // Время из ответа встречи (миллисекунды Unix epoch) — в дату и время по UTC
    public static ZonedDateTime fromEpochMillis(long epochMillis) {
        return Instant.ofEpochMilli(epochMillis).atZone(ZoneOffset.UTC);
    }

    public static String format(ZonedDateTime dateTime) {
        return dateTime.format(DATE_TIME);
    }

    // Преобразование даты OpenMRS в миллисекунды Unix epoch
    public static long toEpochMillis(String dateTime) {
        return OffsetDateTime.parse(dateTime, DATE_TIME)
                .toInstant()
                .toEpochMilli();
    }
}