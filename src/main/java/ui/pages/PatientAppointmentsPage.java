package ui.pages;

import com.codeborne.selenide.SelenideElement;
import common.reporting.StepLogger;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

public class PatientAppointmentsPage extends BasePage<PatientAppointmentsPage> {

    private final String patientUuid;

    public PatientAppointmentsPage(String patientUuid) {
        this.patientUuid = patientUuid;
    }

    @Override
    public String url() {
        return "/patient/" + patientUuid + "/chart/appointments";
    }

    @Override
    protected String pageName() {
        return "встречи в карте пациента";
    }

    public PatientAppointmentsPage scheduleForToday(String location, String service) {
        StepLogger.log("Записать пациента на сегодня в " + service, () -> {
            $$("button").filter(visible).findBy(exactText("Add")).click();
            SelenideElement form = $("#service").closest("form");
            form.$("#location").selectOption(location);
            form.$("#service").selectOption(service);
            form.$("#appointmentType").selectOption("Scheduled");
            form.$("#time-picker").setValue("10:00");
            form.$("#time-picker-select-1").selectOption("AM");
            form.$("#duration").setValue("30");
            form.$$("button[type='submit']").findBy(exactText("Save and close")).click();
        });
        return this;
    }
}
