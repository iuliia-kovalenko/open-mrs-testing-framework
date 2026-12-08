package ui.elements;

import api.models.AppointmentStatus;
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

    // Кнопка «Check out» есть у встречи после отметки о приходе; открывает подтверждение
    public void checkOut() {
        element.$$("button").findBy(exactText("Check out")).click();
    }

    // Статус в таблице подписан словами (Scheduled, Checked in, Completed) — берём подпись из enum
    public void shouldHaveStatus(AppointmentStatus status) {
        element.shouldHave(text(status.getLabel()));
    }
}
