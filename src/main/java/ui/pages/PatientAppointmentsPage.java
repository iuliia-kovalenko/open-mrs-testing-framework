package ui.pages;

import api.models.AppointmentStatus;
import com.codeborne.selenide.ElementsCollection;
import common.reporting.StepLogger;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Selenide.$$;

// Карта пациента, вкладка «Appointments»: встречи пациента — предстоящие, сегодня и прошедшие
public class PatientAppointmentsPage extends BasePage<PatientAppointmentsPage> {

    private final String patientUuid;

    private final ElementsCollection periodButtons = $$(".cds--content-switcher-btn");
    private final ElementsCollection appointmentRows = $$("[class*='patient-appointments-table__table'] tbody tr");

    public PatientAppointmentsPage(String patientUuid) {
        this.patientUuid = patientUuid;
    }

    @Override
    public String url() {
        return "/patient/" + patientUuid + "/chart/Appointments";
    }

    @Override
    protected String pageName() {
        return "вкладку Appointments карты пациента";
    }

    // Встреча на сегодня — в переключателе «Today»
    public PatientAppointmentsPage checkTodayAppointment(String service, AppointmentStatus status) {
        StepLogger.log("Проверить встречу на сегодня: " + service + ", статус " + status.getLabel(), () -> {
            periodButtons.findBy(exactText("Today")).click();
            appointmentRows.findBy(text(service)).shouldHave(text(status.getLabel()));
        });
        return this;
    }
}
