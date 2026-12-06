package common.assertions;

import api.models.AppointmentResponse;
import api.models.AppointmentStatus;
import org.assertj.core.api.AbstractAssert;

import static org.assertj.core.api.Assertions.assertThat;

// Проверки встречи, прочитанной через API
public class AppointmentAssert extends AbstractAssert<AppointmentAssert, AppointmentResponse> {

    private AppointmentAssert(AppointmentResponse actual) {
        super(actual, AppointmentAssert.class);
    }

    public static AppointmentAssert assertThatAppointment(AppointmentResponse actual) {
        return new AppointmentAssert(actual);
    }

    public AppointmentAssert hasStatus(AppointmentStatus expectedStatus) {
        isNotNull();

        assertThat(actual.getStatus())
                .as("Статус встречи")
                .isEqualTo(expectedStatus.getValue());

        return this;
    }
}
