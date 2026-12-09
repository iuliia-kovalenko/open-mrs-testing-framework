package ui.pages;

import api.models.Gender;
import api.models.PersonNameRequest;
import api.models.PersonRequest;
import com.codeborne.selenide.SelenideElement;
import common.reporting.StepLogger;
import common.storage.CreatedPatientStorage;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import static com.codeborne.selenide.Condition.checked;
import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.value;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;
import static com.codeborne.selenide.Selenide.webdriver;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;

// Форма регистрации пациента (Add patient). Обязательные поля: имя, фамилия, пол, дата рождения
public class PatientRegistrationPage extends BasePage<PatientRegistrationPage> {

    // Дата рождения — три сегмента: день, месяц, год. Набранные цифры сами переходят в следующий сегмент,
    // но Firefox при быстром вводе одной строкой теряет день и месяц — поэтому каждый сегмент заполняем отдельно
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MM");
    private static final DateTimeFormatter YEAR = DateTimeFormatter.ofPattern("yyyy");

    private final SelenideElement givenNameInput = $("#givenName");
    private final SelenideElement familyNameInput = $("#familyName");
    private final SelenideElement birthdateField = $("[data-testid='birthdate']");
    private final SelenideElement birthdateDay = birthdateField.$("[data-type='day']");
    private final SelenideElement birthdateMonth = birthdateField.$("[data-type='month']");
    private final SelenideElement birthdateYear = birthdateField.$("[data-type='year']");
    // Скрытое поле, в котором форма хранит выбранную дату: 1990-06-15
    private final SelenideElement birthdateValue = birthdateField.$("input[name='birthdate']");
    private final SelenideElement registerButton = $$("button").findBy(exactText("Register patient"));
    // Пустые обязательные поля имени браузер отмечает сам: у input атрибут required
    private final SelenideElement invalidGivenName = $("#givenName:invalid");
    private final SelenideElement invalidFamilyName = $("#familyName:invalid");

    @Override
    public String url() {
        return "/patient-registration";
    }

    @Override
    protected String pageName() {
        return "форму регистрации пациента";
    }

    public PatientRegistrationPage fillForm(PersonRequest person) {
        PersonNameRequest name = person.getNames().get(0);
        StepLogger.log("Заполнить форму: " + name.getGivenName() + " " + name.getFamilyName()
                + ", пол " + person.getGender() + ", дата рождения " + person.getBirthdate(), () -> {
            givenNameInput.setValue(name.getGivenName());
            familyNameInput.setValue(name.getFamilyName());
            genderOption(person.getGender()).click();
            LocalDate birthdate = LocalDate.parse(person.getBirthdate());
            fillSegment(birthdateDay, birthdate.format(DAY));
            fillSegment(birthdateMonth, birthdate.format(MONTH));
            fillSegment(birthdateYear, birthdate.format(YEAR));
        });
        return this;
    }

    // Нажать «Register patient», когда форма должна остаться открытой (ошибка проверки или ответа сервера)
    public PatientRegistrationPage submit() {
        StepLogger.log("Нажать «Register patient»", () -> {
            registerButton.click();
        });
        return this;
    }

    // Успешная регистрация: интерфейс открывает карту нового пациента.
    // Пациент создан не через API, поэтому записываем его UUID для очистки после теста
    public PatientChartPage register() {
        StepLogger.log("Зарегистрировать пациента", () -> {
            registerButton.click();
        });
        PatientChartPage chart = PatientChartPage.openedByApp();
        CreatedPatientStorage.add(chart.getPatientUuid());
        return chart;
    }

    public PatientRegistrationPage checkOpened() {
        StepLogger.log("Проверить, что форма регистрации осталась открытой", () -> {
            webdriver().shouldHave(urlContaining(url()));
            registerButton.shouldBe(visible);
        });
        return this;
    }

    // Интерфейс перечисляет поля с ошибками в одном уведомлении: «The following fields have errors: …»
    public PatientRegistrationPage checkFieldsWithErrors(String... fields) {
        StepLogger.log("Проверить, что в уведомлении перечислены поля: " + String.join(", ", fields), () -> {
            SelenideElement notification = snackbars.findBy(text(Snackbar.FORM_HAS_ERRORS.getMessage()));
            for (String field : fields) {
                notification.shouldHave(text(field));
            }
        });
        return this;
    }

    public PatientRegistrationPage checkNameFieldsHighlighted() {
        StepLogger.log("Проверить, что поля имени и фамилии отмечены как незаполненные", () -> {
            invalidGivenName.shouldBe(visible);
            invalidFamilyName.shouldBe(visible);
        });
        return this;
    }

    public PatientRegistrationPage checkFormValues(PersonRequest person) {
        PersonNameRequest name = person.getNames().get(0);
        StepLogger.log("Проверить, что введённые данные остались в форме", () -> {
            givenNameInput.shouldHave(value(name.getGivenName()));
            familyNameInput.shouldHave(value(name.getFamilyName()));
            $("#" + genderOptionId(person.getGender())).shouldBe(checked);
            birthdateValue.shouldHave(value(person.getBirthdate()));
        });
        return this;
    }

    public PatientRegistrationPage checkBirthdateError(String message) {
        StepLogger.log("Проверить сообщение у поля даты рождения: " + message, () -> {
            birthdateField.$(".cds--form-requirement").shouldHave(text(message));
        });
        return this;
    }

    // Пол в форме — радиокнопки gender-option-male/female/other/unknown, в API — буква M/F/O/U
    private static String genderOptionId(String genderValue) {
        return "gender-option-" + Gender.fromValue(genderValue).name().toLowerCase();
    }

    private static SelenideElement genderOption(String genderValue) {
        return $("label[for='" + genderOptionId(genderValue) + "']");
    }

    private static void fillSegment(SelenideElement segment, String digits) {
        segment.click();
        segment.sendKeys(digits);
    }
}
