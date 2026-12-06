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
    VISIT_NOTE_SAVED("Visit note saved");

    private final String message;
}
