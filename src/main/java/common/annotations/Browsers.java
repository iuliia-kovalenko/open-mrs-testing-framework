package common.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// Браузеры, в которых тест имеет смысл: @Browsers({"chrome"}).
// В остальных тест пропускается (BrowserMatchExtension, подключён в BaseUiTest).
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Browsers {
    String[] value();
}
