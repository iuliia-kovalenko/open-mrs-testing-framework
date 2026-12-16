package common.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// ПУ-7: перед UI-тестом браузер уже вошёл под admin, локация Outpatient Clinic выбрана.
// Обрабатывает AdminSessionExtension, подключён в BaseUiTest.
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface AdminSession {
}
