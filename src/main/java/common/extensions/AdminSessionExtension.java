package common.extensions;

import common.annotations.AdminSession;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.AnnotationSupport;
import ui.pages.BasePage;

// Вход под admin перед тестом с @AdminSession (над методом или классом)
public class AdminSessionExtension implements BeforeEachCallback {

    @Override
    public void beforeEach(ExtensionContext context) {
        boolean adminSession = AnnotationSupport.isAnnotated(context.getTestMethod(), AdminSession.class)
                || AnnotationSupport.isAnnotated(context.getTestClass(), AdminSession.class);

        if (adminSession) {
            BasePage.authAsAdmin();
        }
    }
}
