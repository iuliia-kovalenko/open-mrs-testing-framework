package common.annotations;

import common.extensions.TestDataExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// ПУ-10: перед тестом через API создаётся учётная запись без ролей со случайными логином и паролем.
// Тест получает её параметром TestUser. Удаляет учётную запись очистка в BaseTest.
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(TestDataExtension.class)
public @interface WithUser {
}
