package ui.elements;

import com.codeborne.selenide.SelenideElement;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Selectors.byText;

// Боковая панель «Start a visit». Открытая из строки встречи, она сама привязывает визит к этой встрече.
public class StartVisitForm extends BaseElement {

    public StartVisitForm(SelenideElement element) {
        super(element);
    }

    public void startVisit(String visitType) {
        find(byText(visitType)).click();
        element.$$("button").findBy(exactText("Start visit")).click();
    }
}
