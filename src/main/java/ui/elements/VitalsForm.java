package ui.elements;

import com.codeborne.selenide.SelenideElement;

import static com.codeborne.selenide.Condition.exactText;

// Форма «Record vitals» в боковой панели карты пациента.
// У полей id вида ":r2g:-temperature": начало меняется, окончание стабильно.
public class VitalsForm extends BaseElement {

    public VitalsForm(SelenideElement element) {
        super(element);
    }

    // type(), а не setValue(): форма перерисовывает поле при каждом изменении,
    // и при быстром вводе setValue() в поле остаётся только последняя цифра
    public void save(String temperature, String weight, String height) {
        find("input[id$='-temperature']").type(temperature);
        find("input[id$='-weight']").type(weight);
        find("input[id$='-height']").type(height);
        element.$$("button").findBy(exactText("Save and close")).click();
    }
}
