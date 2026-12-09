package common.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// ПУ-8: браузер теста работает через прокси Selenide, ответы сервера можно подменить (NetworkMocks).
// Обрабатывает ProxyExtension, подключён в BaseUiTest.
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface WithProxy {
}
