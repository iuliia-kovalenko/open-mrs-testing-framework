package ui.pages;

import api.models.AppointmentStatus;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import common.reporting.StepLogger;
import ui.elements.AppointmentForm;
import ui.elements.AppointmentRowElement;
import ui.elements.StartVisitForm;

import java.time.LocalTime;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

// Раздел «Appointments»: список встреч на сегодня
public class AppointmentsPage extends BasePage<AppointmentsPage> {

    private static final String FACILITY_VISIT = "Facility Visit";

    private final SelenideElement filterTable = $("input[placeholder='Filter table']");
    private final ElementsCollection appointmentRows = $$("tr.cds--parent-row");
    private final ElementsCollection buttons = $$("button");
    // Боковая панель, в которой открываются формы (встреча, визит)
    private final SelenideElement workspace = $("#omrs-workspaces-container");
    private final ElementsCollection dialogButtons = $$(".cds--modal-container button");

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

    public AppointmentsPage checkAppointmentStatus(String patientName, AppointmentStatus status) {
        StepLogger.log("Проверить статус встречи пациента " + patientName + " в списке: " + status.getLabel(), () -> {
            appointmentOf(patientName).shouldHaveStatus(status);
        });
        return this;
    }

    // Встреча на сегодня: дата в форме по умолчанию — текущая
    public AppointmentsPage createAppointment(String patientName, String service, LocalTime start, int durationMinutes) {
        StepLogger.log("Записать пациента " + patientName + " на «" + service + "» сегодня в " + start
                + " на " + durationMinutes + " минут", () -> {
            buttons.findBy(exactText("Create new appointment")).click();
            AppointmentForm form = new AppointmentForm(workspace);
            form.selectPatient(patientName);
            form.fill(service, start, durationMinutes);
            form.save();
        });
        return this;
    }

    // Форма осталась открытой после ошибки — сохранить её ещё раз
    public AppointmentsPage saveAppointmentAgain() {
        StepLogger.log("Сохранить встречу повторно", () -> {
            new AppointmentForm(workspace).save();
        });
        return this;
    }

    public AppointmentsPage checkAppointmentFormOpen() {
        StepLogger.log("Проверить, что форма встречи не закрылась", () -> {
            new AppointmentForm(workspace).shouldBeOpen();
        });
        return this;
    }

    // «Check out» и подтверждение: встреча завершается (Completed), визит пациента закрывается
    public AppointmentsPage checkOut(String patientName) {
        StepLogger.log("Завершить приём пациента " + patientName + " (Check out)", () -> {
            appointmentOf(patientName).checkOut();
            dialogButtons.findBy(exactText("Check out")).click();
        });
        return this;
    }

    // Фильтр по имени: на стенде могут быть встречи других тестов, таблица показывает 25 строк на странице
    private AppointmentRowElement appointmentOf(String patientName) {
        filterTable.setValue(patientName);
        return new AppointmentRowElement(appointmentRows.findBy(text(patientName)));
    }
}
