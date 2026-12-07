package ui.pages;

import api.models.AppointmentStatus;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import common.reporting.StepLogger;
import ui.elements.AppointmentRowElement;
import ui.elements.StartVisitForm;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

// Раздел «Appointments»: список встреч на сегодня
public class AppointmentsPage extends BasePage<AppointmentsPage> {

    private static final String FACILITY_VISIT = "Facility Visit";

    private final SelenideElement filterTable = $("input[placeholder='Filter table']");
    private final ElementsCollection appointmentRows = $$("tr.cds--parent-row");

    @Override
    public String url() {
        return "/home/appointments";
    }

    @Override
    protected String pageName() {
        return "список встреч на сегодня";
    }

    // Отметка о приходе: «Check In» в строке встречи, затем визит Facility Visit в панели «Start a visit»
    public AppointmentsPage checkIn(String patientName) {
        StepLogger.log("Отметить приход пациента " + patientName + " и начать визит " + FACILITY_VISIT, () -> {
            appointmentOf(patientName).checkIn();
            new StartVisitForm($$("form").findBy(text("Visit Type"))).startVisit(FACILITY_VISIT);
        });
        return this;
    }

    public AppointmentsPage complete(String patientName) {
        StepLogger.log("Перевести встречу пациента " + patientName + " в Completed", () -> {
            appointmentOf(patientName).checkOut();
            $$("[role='dialog']").findBy(visible).$$("button").findBy(exactText("Check out")).click();
        });
        return this;
    }

    public AppointmentsPage checkAppointmentStatus(String patientName, AppointmentStatus status) {
        StepLogger.log("Проверить статус встречи пациента " + patientName + " в списке: " + status.getLabel(), () -> {
            appointmentOf(patientName).shouldHaveStatus(status);
        });
        return this;
    }

    // Фильтр по имени: на стенде могут быть встречи других тестов, таблица показывает 25 строк на странице
    private AppointmentRowElement appointmentOf(String patientName) {
        filterTable.setValue(patientName);
        return new AppointmentRowElement(appointmentRows.findBy(text(patientName)));
    }
}
