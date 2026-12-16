package ui.elements;

import com.codeborne.selenide.SelenideElement;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.exactValue;

// Форма «Record vitals» в боковой панели карты пациента.
// У полей id вида ":r2g:-temperature": начало меняется, окончание стабильно.
public class VitalsForm extends BaseElement {

    public VitalsForm(SelenideElement element) {
        super(element);
    }

    // type(), а не setValue(): форма перерисовывает поле при каждом изменении,
    // и при быстром вводе setValue() в поле остаётся только последняя цифра
    public void save(String temperature, String weight, String height) {
        enter(temperature, weight);
        height().type(height);
        save();
    }

    public void enter(String temperature, String weight) {
        temperature().type(temperature);
        weight().type(weight);
    }

    public void save() {
        element.$$("button").findBy(exactText("Save and close")).click();
    }

    public void shouldHaveValues(String temperature, String weight) {
        temperature().shouldHave(exactValue(temperature));
        weight().shouldHave(exactValue(weight));
    }

    public void shouldHaveValues(String temperature, String weight, String height) {
        shouldHaveValues(temperature, weight);
        height().shouldHave(exactValue(height));
    }

    private SelenideElement temperature() {
        return find("input[id$='-temperature']");
    }

    private SelenideElement weight() {
        return find("input[id$='-weight']");
    }

    private SelenideElement height() {
        return find("input[id$='-height']");
    }
}
