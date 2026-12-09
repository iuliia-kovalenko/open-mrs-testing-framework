package api.db;

import java.util.List;

// Удаление всего, что тесты создают у пациента, по uuid пациента (person.uuid).
// Через API так не получится: у встреч нет DELETE (404), а пациента со связанными данными сервер не удаляет.
// Порядок важен: сначала дочерние строки, потом родительские, иначе не пустит внешний ключ.
// Если тесты начнут создавать строки в новых таблицах, очистка упадёт на внешнем ключе с именем таблицы —
// тогда запрос для неё добавляется сюда.
public class DbCleanupQueries {

    // person_id пациента по его uuid; у пациента patient_id = person_id
    private static final String PATIENT_ID = "(SELECT person_id FROM person WHERE uuid = ?)";

    public static final List<String> DELETE_PATIENT_DATA = List.of(
            // показатели: сначала референсные диапазоны, которые OpenMRS сам создаёт для числовых obs
            "DELETE FROM obs_reference_range WHERE obs_id IN (SELECT obs_id FROM obs WHERE person_id = " + PATIENT_ID + ")",
            "DELETE FROM obs WHERE person_id = " + PATIENT_ID,
            // встречи: сначала история смены статусов, врачи встречи (их добавляет форма встречи в UI)
            // и связь повторяющихся встреч с шаблоном, потом сами встречи
            "DELETE FROM patient_appointment_audit WHERE appointment_id IN "
                    + "(SELECT patient_appointment_id FROM patient_appointment WHERE patient_id = " + PATIENT_ID + ")",
            "DELETE FROM patient_appointment_provider WHERE patient_appointment_id IN "
                    + "(SELECT patient_appointment_id FROM patient_appointment WHERE patient_id = " + PATIENT_ID + ")",
            "DELETE FROM patient_appointment_occurrence WHERE patient_appointment_id IN "
                    + "(SELECT patient_appointment_id FROM patient_appointment WHERE patient_id = " + PATIENT_ID + ")",
            "DELETE FROM patient_appointment WHERE patient_id = " + PATIENT_ID,
            // диагнозы и врачи приёма (их создаёт заметка к визиту в UI) ссылаются на приём
            "DELETE FROM encounter_diagnosis WHERE patient_id = " + PATIENT_ID,
            "DELETE FROM encounter_provider WHERE encounter_id IN "
                    + "(SELECT encounter_id FROM encounter WHERE patient_id = " + PATIENT_ID + ")",
            // приёмы ссылаются на визит, поэтому удаляются раньше визитов
            "DELETE FROM encounter WHERE patient_id = " + PATIENT_ID,
            "DELETE FROM visit WHERE patient_id = " + PATIENT_ID);

    // Шаблон повторения встреч не ссылается ни на пациента, ни на встречу: связь с ними хранит
    // patient_appointment_occurrence. После очистки пациентов шаблон остаётся без связей — удаляем такие шаблоны.
    // Запрос выполняется один раз после очистки всех пациентов теста, без параметров
    public static final String DELETE_UNUSED_RECURRING_PATTERNS =
            "DELETE FROM patient_appointment_recurring_time WHERE patient_appointment_timings_id NOT IN "
                    + "(SELECT patient_appointment_timings_id FROM patient_appointment_occurrence "
                    + "WHERE patient_appointment_timings_id IS NOT NULL)";

    private DbCleanupQueries() {
    }
}
