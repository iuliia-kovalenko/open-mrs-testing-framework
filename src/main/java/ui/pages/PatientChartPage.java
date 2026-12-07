package ui.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import common.reporting.StepLogger;
import ui.elements.VisitNoteForm;
import ui.elements.VitalsForm;

import java.math.BigDecimal;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

// Карта пациента, вкладка «Patient summary»
public class PatientChartPage extends BasePage<PatientChartPage> {

    private final String patientUuid;

    private final ElementsCollection buttons = $$("button");
    private final SelenideElement visitNoteButton = $("button[aria-label='Visit note']");
    // классы CSS-модулей: хеш в конце меняется от сборки к сборке, начало стабильно
    private final SelenideElement vitalsWidget = $("[class*='vitals-overview__widgetCard']");
    private final SelenideElement biometricsWidget = $("[class*='biometrics-base__widgetCard']");

    public PatientChartPage(String patientUuid) {
        this.patientUuid = patientUuid;
    }

    @Override
    public String url() {
        return "/patient/" + patientUuid + "/chart/patient-summary";
    }

    @Override
    protected String pageName() {
        return "карту пациента";
    }

    public PatientChartPage recordVitals(double temperature, double weight, double height) {
        StepLogger.log("Ввести и сохранить показатели: температура " + format(temperature)
                + ", вес " + format(weight) + ", рост " + format(height), () -> {
            buttons.findBy(exactText("Record vitals")).click();
            vitalsForm().fill(format(temperature), format(weight), format(height)).save();
        });
        return this;
    }

    public PatientChartPage checkVitalsFormValues(double temperature, double weight, double height) {
        StepLogger.log("Проверить значения в открытой форме показателей", () -> {
            vitalsForm().checkValues(format(temperature), format(weight), format(height));
        });
        return this;
    }

    private VitalsForm vitalsForm() {
        return new VitalsForm($("input[id$='-weight']").closest("form"));
    }

    public PatientChartPage endVisit() {
        StepLogger.log("Завершить активный визит", () -> {
            SelenideElement banner = $("header[aria-label='patient banner']");
            banner.$("button[id^='patient-actions-menu-trigger-']").click();
            $$("[role='menuitem']").filter(visible).findBy(exactText("End active visit")).click();
            $$("[role='dialog']").findBy(visible)
                    .$$("button").findBy(exactText("End Visit")).click();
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

    public PatientVisitsPage openVisits() {
        return new PatientVisitsPage(patientUuid).open();
    }

    // Интерфейс показывает 70 и 36.6, а не 70.0
    private static String format(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
