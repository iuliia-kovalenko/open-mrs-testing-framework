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
    VISIT_NOTE_SAVED("Visit note saved"),
    VITALS_SAVE_ERROR("Error saving vitals and biometrics"),
    PATIENT_CREATED("New Patient Created"),
    // Форма регистрации не прошла проверку: в уведомлении перечислены поля с ошибками
    FORM_HAS_ERRORS("The following fields have errors"),
    APPOINTMENT_SCHEDULED("Appointment scheduled"),
    APPOINTMENT_SAVE_ERROR("Error scheduling appointment"),
    PATIENT_ALREADY_BOOKED("Patient already booked for an appointment at this time"),
    // «Check out» в списке встреч: встреча завершена (Completed), визит закрыт
    APPOINTMENT_ENDED("Appointment ended");

    private final String message;
}
