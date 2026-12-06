package common.annotations;

import common.extensions.TestDataExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// ПУ-5: для пациента из @WithPatient создана встреча в статусе Scheduled.
// По умолчанию — завтра в 10:00; today = true — сегодня в 10:00 (список встреч на текущую дату в UI).
// Тест получает её параметром AppointmentResponse. Работает только вместе с @WithPatient.
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(TestDataExtension.class)
public @interface WithAppointment {
    boolean today() default false;
}
