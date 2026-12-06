package common.annotations;

import common.extensions.TestDataExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// ПУ-6: для пациента из @WithPatient открыт активный визит.
// Тест получает его параметром VisitResponse. Работает только вместе с @WithPatient.
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(TestDataExtension.class)
public @interface WithActiveVisit {
}
