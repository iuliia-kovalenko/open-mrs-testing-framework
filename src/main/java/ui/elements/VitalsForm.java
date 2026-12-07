package ui.elements;

import com.codeborne.selenide.SelenideElement;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.value;
import static com.codeborne.selenide.Condition.visible;

public class VitalsForm extends BaseElement {

    // Префикс id генерируется при открытии формы, суффикс соответствует полю.
    private final SelenideElement temperatureField = find("input[id$='-temperature']");
    private final SelenideElement weightField = find("input[id$='-weight']");
    private final SelenideElement heightField = find("input[id$='-height']");

    public VitalsForm(SelenideElement element) {
        super(element);
    }

    public VitalsForm fill(String temperature, String weight, String height) {
        // Форма перерисовывает поле при вводе, поэтому отправляем значения через type().
        temperatureField.type(temperature);
        weightField.type(weight);
        heightField.type(height);
        return this;
    }

    public void save() {
        element.$$("button").findBy(exactText("Save and close")).click();
    }

    public void checkValues(String temperature, String weight, String height) {
        temperatureField.shouldBe(visible).shouldHave(value(temperature));
        weightField.shouldBe(visible).shouldHave(value(weight));
        heightField.shouldBe(visible).shouldHave(value(height));
    }
}
