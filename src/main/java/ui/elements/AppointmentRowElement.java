package ui.elements;

import com.codeborne.selenide.SelenideElement;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.text;

// Строка таблицы «Appointments for: Today»: пациент, сервис, время, статус и кнопка действия
public class AppointmentRowElement extends BaseElement {

    public AppointmentRowElement(SelenideElement element) {
        super(element);
    }

    // Кнопка «Check In» открывает панель «Start a visit»
    public void checkIn() {
        element.$$("button").findBy(exactText("Check In")).click();
    }

    // Статус в таблице пишется словами: Scheduled, Checked in, Completed
    public void shouldHaveStatus(String status) {
        element.shouldHave(text(status));
    }
}
