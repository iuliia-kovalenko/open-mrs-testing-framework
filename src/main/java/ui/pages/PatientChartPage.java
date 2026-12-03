package ui.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import ui.elements.VisitNoteForm;
import ui.elements.VitalsForm;

import java.math.BigDecimal;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.text;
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

    public PatientChartPage recordVitals(double temperature, double weight, double height) {
        buttons.findBy(exactText("Record vitals")).click();
        new VitalsForm($("input[id$='-weight']").closest("form"))
                .save(format(temperature), format(weight), format(height));
        return this;
    }

    // Последние показатели — первая строка таблиц Vitals и Biometrics
    public PatientChartPage checkVitals(double temperature) {
        vitalsWidget.$("tbody tr").shouldHave(text(format(temperature)));
        return this;
    }

    public PatientChartPage checkBiometrics(double weight, double height) {
        biometricsWidget.$("tbody tr").shouldHave(text(format(weight)), text(format(height)));
        return this;
    }

    public PatientChartPage addVisitNote(String diagnosis, String note) {
        visitNoteButton.click();
        new VisitNoteForm($("#additionalNote").closest("form")).save(diagnosis, note);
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
