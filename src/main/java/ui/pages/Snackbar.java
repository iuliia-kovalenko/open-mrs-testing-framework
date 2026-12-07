package ui.pages;

import lombok.AllArgsConstructor;
import lombok.Getter;

// Заголовки всплывающих уведомлений OpenMRS (аналог BankAlert в nbank)
@Getter
@AllArgsConstructor
public enum Snackbar {

    VISIT_STARTED("Visit started"),
    CHECKED_IN("Checked in"),
    VITALS_SAVED("Vitals and Biometrics saved"),
    VITALS_SAVE_ERROR("Error saving Vitals and Biometrics"),
    VISIT_NOTE_SAVED("Visit note saved"),
    APPOINTMENT_SCHEDULED("Appointment scheduled"),
    APPOINTMENT_ENDED("Appointment ended"),
    VISIT_ENDED("Ended current visit successfully");

    private final String message;
}
