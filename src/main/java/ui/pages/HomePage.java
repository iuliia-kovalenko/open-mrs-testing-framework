package ui.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import common.reporting.StepLogger;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;
import static com.codeborne.selenide.Selenide.webdriver;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;

// Главная страница. Шапка с текущей локацией, поиском пациента и меню пользователя есть на всех страницах,
// но тесты начинают с главной, поэтому её действия здесь
public class HomePage extends BasePage<HomePage> {

    private final SelenideElement currentLocation = $("button[aria-label='Change location']");
    private final SelenideElement searchPatientButton = $("button[aria-label='Search patient']");
    private final SelenideElement searchInput = $("[data-testid='patientSearchBar']");
    private final ElementsCollection searchResults = $$("a[class*='patientSearchResult']");
    private final SelenideElement userMenuButton = $("button[aria-label='My Account']");
    private final ElementsCollection buttons = $$("button");

    @Override
    public String url() {
        return "/home";
    }

    @Override
    protected String pageName() {
        return "главную страницу";
    }

    public HomePage checkLocation(String location) {
        StepLogger.log("Проверить, что открыта главная страница и в шапке локация " + location, () -> {
            webdriver().shouldHave(urlContaining("/home"));
            currentLocation.shouldHave(exactText(location));
        });
        return this;
    }

    public LoginPage logout() {
        StepLogger.log("Выйти из системы через меню пользователя", () -> {
            userMenuButton.click();
            buttons.findBy(exactText("Logout")).click();
        });
        return getPage(LoginPage.class);
    }

    // Результаты появляются под полем сами, без Enter
    public HomePage searchPatient(String query) {
        StepLogger.log("Ввести «" + query + "» в поиск пациента", () -> {
            searchPatientButton.click();
            searchInput.setValue(query);
        });
        return this;
    }

    public PatientChartPage openSearchResult(String patientName) {
        StepLogger.log("Открыть карту пациента " + patientName + " из результатов поиска", () -> {
            searchResults.findBy(text(patientName)).click();
        });
        return PatientChartPage.openedByApp();
    }
}
