package ui.pages;

import com.codeborne.selenide.ElementsCollection;
import common.reporting.StepLogger;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$$;

// Карта пациента, вкладка «Visits»: визиты с диагнозами, заметками и приёмами
public class PatientVisitsPage extends BasePage<PatientVisitsPage> {

    private final String patientUuid;

    // На странице есть и скрытые таблицы (вкладка «All encounters»), поэтому берём только видимые строки.
    // cds--parent-row — строка визита; cds--expandable-row рядом с ней — скрытая строка с подробностями
    private final ElementsCollection visitRows = $$("tr.cds--parent-row").filter(visible);
    private final ElementsCollection tabs = $$("[role='tab']").filter(visible);
    private final ElementsCollection notes = $$("[class*='visit-detail-overview__noteText']");

    public PatientVisitsPage(String patientUuid) {
        this.patientUuid = patientUuid;
    }

    @Override
    public String url() {
        return "/patient/" + patientUuid + "/chart/visits";
    }

    @Override
    protected String pageName() {
        return "вкладку Visits карты пациента";
    }

    // Заметка видна в раскрытом визите на вкладке Notes
    public PatientVisitsPage checkVisitNote(String note) {
        StepLogger.log("Проверить заметку «" + note + "» в последнем визите", () -> {
            visitRows.first().$("button[aria-label='Expand current row']").click();
            tabs.findBy(exactText("Notes")).click();
            notes.findBy(text(note)).shouldBe(visible);
        });
        return this;
    }
}
