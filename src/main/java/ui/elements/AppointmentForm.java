package ui.elements;

import api.models.AppointmentKind;
import com.codeborne.selenide.SelenideElement;
import org.openqa.selenium.Keys;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

// Боковая панель «Create new appointment»: сначала поиск пациента, затем форма встречи.
// Дата встречи в форме по умолчанию — сегодня, её не меняем
public class AppointmentForm extends BaseElement {

    // Время в форме — 12-часовое: поле «10:00» и список AM/PM
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("hh:mm", Locale.ENGLISH);
    private static final DateTimeFormatter AM_PM = DateTimeFormatter.ofPattern("a", Locale.ENGLISH);

    public AppointmentForm(SelenideElement element) {
        super(element);
    }

    public void selectPatient(String patientName) {
        find("input[type='search']").setValue(patientName).pressEnter();
        element.$$("button[class*='patientBannerButton']").findBy(text(patientName)).click();
    }

    public void fill(String service, LocalTime start, int durationMinutes) {
        find("select#service").selectOption(service);
        find("select#appointmentType").selectOption(AppointmentKind.SCHEDULED.getValue());
        retype(find("#time-picker"), start.format(TIME));
        find("#time-picker-select-1").selectOption(start.format(AM_PM));
        retype(find("#duration"), String.valueOf(durationMinutes));
    }

    public void save() {
        element.$$("button").findBy(exactText("Save and close")).click();
    }

    public void shouldBeOpen() {
        find("select#service").shouldBe(visible);
    }

    // Поля времени и длительности уже заполнены и перерисовываются при каждом изменении:
    // при быстром вводе первая цифра теряется. Очищаем поле и набираем по одному символу (type)
    private static void retype(SelenideElement input, String text) {
        input.click();
        input.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
        input.type(text);
    }
}
