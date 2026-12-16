package common.extensions;

import com.codeborne.selenide.Configuration;
import common.annotations.Browsers;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.util.Arrays;

// Пропускает тест, если текущий браузер (Configuration.browser) не входит в @Browsers
public class BrowserMatchExtension implements ExecutionCondition {

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
        Browsers annotation = context.getElement()
                .map(element -> element.getAnnotation(Browsers.class))
                .orElse(null);

        if (annotation == null) {
            return ConditionEvaluationResult.enabled("Нет ограничений к браузеру");
        }

        String currentBrowser = Configuration.browser;
        boolean matches = Arrays.stream(annotation.value())
                .anyMatch(browser -> browser.equalsIgnoreCase(currentBrowser));

        if (matches) {
            return ConditionEvaluationResult.enabled("Текущий браузер удовлетворяет условиям: " + currentBrowser);
        }

        return ConditionEvaluationResult.disabled("Тест пропущен: текущий браузер " + currentBrowser
                + " не входит в список допустимых: " + Arrays.toString(annotation.value()));
    }
}
