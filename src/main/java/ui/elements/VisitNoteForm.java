package ui.elements;

import com.codeborne.selenide.SelenideElement;

import static com.codeborne.selenide.Condition.exactText;

// Форма «Add visit note». Без основного (Primary) диагноза форма не сохраняется.
public class VisitNoteForm extends BaseElement {

    public VisitNoteForm(SelenideElement element) {
        super(element);
    }

    public void save(String diagnosis, String note) {
        find("#diagnosisSearch").setValue(diagnosis);
        element.$$("button[class*='diagnosisButton']").findBy(exactText(diagnosis)).click();
        // флажок Primary у добавленного диагноза (id вида diagnosis-1-primary)
        find("label[for$='-primary']").click();
        find("#additionalNote").setValue(note);
        element.$$("button").findBy(exactText("Save and close")).click();
    }
}
