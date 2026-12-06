package api.generators;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// Необязательное поле модели: RandomModelGenerator оставляет его пустым (null), значение задаёт тест.
// Без аннотации генератор заполнил бы поле случайной строкой, и оно ушло бы в каждый запрос
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface NotGenerated {
}
