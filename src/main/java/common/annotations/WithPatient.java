package common.annotations;

import common.extensions.TestDataExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// ПУ-4: перед тестом через API создаётся пациент со случайными данными.
// Тест получает его параметром TestPatient. Удаляет пациента очистка в BaseTest.
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(TestDataExtension.class)
public @interface WithPatient {
}
