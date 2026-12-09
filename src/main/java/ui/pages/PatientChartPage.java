package ui.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.WebDriverRunner;
import common.reporting.StepLogger;
import ui.elements.VisitNoteForm;
import ui.elements.VitalsForm;

import java.math.BigDecimal;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;
import static com.codeborne.selenide.Selenide.webdriver;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;

// Карта пациента, вкладка «Patient summary»
public class PatientChartPage extends BasePage<PatientChartPage> {

    private final String patientUuid;

    private final ElementsCollection buttons = $$("button");
    // Баннер пациента вверху карты: имя, пол, возраст, дата рождения, OpenMRS ID
    private final SelenideElement banner = $("[class*='patient-banner__patientBanner']");
    private final SelenideElement openMrsIdTag = banner.$$(".cds--tag").findBy(text("OpenMRS ID"));
    private final SelenideElement visitNoteButton = $("button[aria-label='Visit note']");
    // классы CSS-модулей: хеш в конце меняется от сборки к сборке, начало стабильно
    private final SelenideElement vitalsWidget = $("[class*='vitals-overview__widgetCard']");
    private final SelenideElement biometricsWidget = $("[class*='biometrics-base__widgetCard']");

    public PatientChartPage(String patientUuid) {
        this.patientUuid = patientUuid;
    }

    // Карта, которую открыл сам интерфейс (после регистрации, из поиска): UUID пациента берём из адреса страницы
    public static PatientChartPage openedByApp() {
        webdriver().shouldHave(urlContaining("/chart/"));
        return new PatientChartPage(WebDriverRunner.url().split("/patient/")[1].split("/")[0]);
    }

    public String getPatientUuid() {
        return patientUuid;
    }

    @Override
    public String url() {
        return "/patient/" + patientUuid + "/chart/patient-summary";
    }

    @Override
    protected String pageName() {
        return "карту пациента";
    }

    public PatientChartPage checkPatientName(String patientName) {
        StepLogger.log("Проверить имя пациента в баннере карты: " + patientName, () -> {
            banner.shouldHave(text(patientName));
        });
        return this;
    }

    public PatientChartPage checkOpenMrsId(String openMrsId) {
        StepLogger.log("Проверить OpenMRS ID в баннере карты: " + openMrsId, () -> {
            openMrsIdTag.shouldHave(text(openMrsId));
        });
        return this;
    }

    // OpenMRS ID, который сервер присвоил пациенту: в баннере он подписан «OpenMRS ID: 1000RCF»
    public String getOpenMrsId() {
        String tagText = openMrsIdTag.shouldBe(visible).getText();
        return tagText.substring(tagText.indexOf(':') + 1).trim();
    }

    public PatientChartPage recordVitals(double temperature, double weight, double height) {
        StepLogger.log("Ввести и сохранить показатели: температура " + format(temperature)
                + ", вес " + format(weight) + ", рост " + format(height), () -> {
            buttons.findBy(exactText("Record vitals")).click();
            vitalsForm().save(format(temperature), format(weight), format(height));
        });
        return this;
    }

    // Ввести значения, не сохраняя форму
    public PatientChartPage enterVitals(double temperature, double weight) {
        StepLogger.log("Открыть форму показателей и ввести температуру " + format(temperature)
                + " и вес " + format(weight), () -> {
            buttons.findBy(exactText("Record vitals")).click();
            vitalsForm().enter(format(temperature), format(weight));
        });
        return this;
    }

    public PatientChartPage saveVitals() {
        StepLogger.log("Сохранить форму показателей", () -> {
            vitalsForm().save();
        });
        return this;
    }

    public PatientChartPage checkVitalsFormValues(double temperature, double weight) {
        StepLogger.log("Проверить, что в форме показателей остались температура " + format(temperature)
                + " и вес " + format(weight), () -> {
            vitalsForm().shouldHaveValues(format(temperature), format(weight));
        });
        return this;
    }

    public PatientChartPage checkVitalsFormValues(double temperature, double weight, double height) {
        StepLogger.log("Проверить, что температура, вес и рост остались в форме показателей", () -> {
            vitalsForm().shouldHaveValues(format(temperature), format(weight), format(height));
        });
        return this;
    }

    // Последние показатели — первая строка таблиц Vitals и Biometrics
    public PatientChartPage checkVitals(double temperature) {
        StepLogger.log("Проверить температуру " + format(temperature) + " в блоке Vitals", () -> {
            vitalsWidget.$("tbody tr").shouldHave(text(format(temperature)));
        });
        return this;
    }

    public PatientChartPage checkBiometrics(double weight, double height) {
        StepLogger.log("Проверить вес " + format(weight) + " и рост " + format(height) + " в блоке Biometrics", () -> {
            biometricsWidget.$("tbody tr").shouldHave(text(format(weight)), text(format(height)));
        });
        return this;
    }

    public PatientChartPage addVisitNote(String diagnosis, String note) {
        StepLogger.log("Добавить заметку визита «" + note + "» с диагнозом " + diagnosis, () -> {
            visitNoteButton.click();
            new VisitNoteForm($("#additionalNote").closest("form")).save(diagnosis, note);
        });
        return this;
    }

    public PatientAppointmentsPage openAppointments() {
        return new PatientAppointmentsPage(patientUuid).open();
    }

    public PatientVisitsPage openVisits() {
        return new PatientVisitsPage(patientUuid).open();
    }

    private static VitalsForm vitalsForm() {
        return new VitalsForm($("input[id$='-weight']").closest("form"));
    }

    // Интерфейс показывает 70 и 36.6, а не 70.0
    private static String format(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
