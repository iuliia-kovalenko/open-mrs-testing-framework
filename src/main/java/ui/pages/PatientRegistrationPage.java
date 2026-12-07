package ui.pages;

import com.codeborne.selenide.SelenideElement;
import common.reporting.StepLogger;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;
import static com.codeborne.selenide.Selenide.webdriver;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;

public class PatientRegistrationPage extends BasePage<PatientRegistrationPage> {

    private static final Pattern CHART_URL = Pattern.compile("/patient/([a-f0-9-]{36})/chart(?:[/?#]|$)");

    @Override
    public String url() {
        return "/patient-registration";
    }

    @Override
    protected String pageName() {
        return "форму регистрации пациента";
    }

    public String registerPatient(String givenName, String familyName, LocalDate birthdate) {
        return StepLogger.log("Зарегистрировать пациента " + givenName + " " + familyName, () -> {
            SelenideElement submit = $$("button[type='submit']").findBy(exactText("Register patient"));
            submit.shouldBe(enabled);
            $("#givenName").setValue(givenName);
            $("#familyName").setValue(familyName);
            $("label[for='gender-option-female']").click();

            SelenideElement date = $("#birthdate");
            date.$("[data-type='day']").sendKeys(birthdate.format(DateTimeFormatter.ofPattern("dd")));
            date.$("[data-type='month']").sendKeys(birthdate.format(DateTimeFormatter.ofPattern("MM")));
            date.$("[data-type='year']").sendKeys(Integer.toString(birthdate.getYear()));
            submit.click();

            webdriver().shouldHave(urlContaining("/chart"));
            Matcher chartUrl = CHART_URL.matcher(webdriver().object().getCurrentUrl());
            if (!chartUrl.find()) {
                throw new IllegalStateException("В адресе карты пациента отсутствует UUID");
            }
            return chartUrl.group(1);
        });
    }
}
