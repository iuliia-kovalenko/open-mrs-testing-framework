package ui.pages;

import com.codeborne.selenide.WebDriverRunner;
import common.reporting.StepLogger;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

public class LoginPage extends BasePage<LoginPage> {

    @Override
    public String url() {
        return "/login";
    }

    @Override
    protected String pageName() {
        return "страницу входа";
    }

    public String signIn(String username, String password, String location) {
        StepLogger.log("Войти в OpenMRS и выбрать локацию " + location, () -> {
            $("#username").setValue(username);
            $$("button").findBy(exactText("Continue")).click();
            // Не включаем пароль в шаг Selenide и отчёт Allure.
            $("#password").shouldBe(visible).getWrappedElement().sendKeys(password);
            $$("button").findBy(exactText("Log in")).click();
            $$("label").findBy(exactText(location)).click();
            $$("button").findBy(exactText("Confirm")).click();
            $("header[aria-label='OpenMRS']").shouldHave(text(location));
        });
        return WebDriverRunner.getWebDriver().manage().getCookieNamed("JSESSIONID").getValue();
    }
}
