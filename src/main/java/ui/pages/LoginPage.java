package ui.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import common.reporting.StepLogger;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;
import static com.codeborne.selenide.Selenide.webdriver;
import static com.codeborne.selenide.SetValueOptions.withText;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;

// Страница входа. Вход в три шага на одной кнопке type=submit: логин → Continue, пароль → Log in,
// локация → Confirm. Флажок «Remember my location» не трогаем: иначе следующий вход пропустит выбор локации
public class LoginPage extends BasePage<LoginPage> {

    private final SelenideElement usernameInput = $("#username");
    private final SelenideElement passwordInput = $("#password");
    private final SelenideElement submitButton = $("button[type='submit']");
    private final ElementsCollection locations = $$(".cds--radio-button__label");

    @Override
    public String url() {
        return "/login";
    }

    @Override
    protected String pageName() {
        return "страницу входа";
    }

    public HomePage login(String username, String password, String location) {
        StepLogger.log("Войти под " + username + " и выбрать локацию " + location, () -> {
            usernameInput.setValue(username);
            submitButton.click();
            // sensitive: пароль не попадает в отчёт Allure
            passwordInput.setValue(withText(password).sensitive());
            submitButton.click();
            locations.findBy(exactText(location)).click();
            submitButton.click();
        });
        return getPage(HomePage.class);
    }

    public LoginPage checkOpened() {
        StepLogger.log("Проверить, что открыта страница входа", () -> {
            webdriver().shouldHave(urlContaining("/login"));
            usernameInput.shouldBe(visible);
        });
        return this;
    }
}
