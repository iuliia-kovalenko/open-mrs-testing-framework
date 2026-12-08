package common.annotations;

import org.junit.jupiter.api.parallel.ResourceAccessMode;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// ПУ-8: браузер теста работает через прокси Selenide, ответы сервера можно подменить (NetworkMocks).
// Обрабатывает ProxyExtension, подключён в BaseUiTest.
// Прокси включается общей настройкой Selenide: пока идёт такой тест, с прокси открылся бы браузер любого UI-теста.
// Поэтому при параллельном запуске тест занимает настройку на запись (READ_WRITE), а остальные UI-тесты —
// на чтение (BaseUiTest): тест с прокси ждёт, пока закончатся идущие UI-тесты, и новые не начинаются до его конца.
// API-тесты настройку не занимают и идут параллельно с ним.
@ResourceLock(value = WithProxy.SELENIDE_PROXY, mode = ResourceAccessMode.READ_WRITE)
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface WithProxy {

    // Имя общей настройки для @ResourceLock
    String SELENIDE_PROXY = "selenide.proxy";
}
