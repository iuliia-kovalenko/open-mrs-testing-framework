package ui.auth;

import api.generators.RandomModelGenerator;
import api.models.ObsResponse;
import api.models.TestPatient;
import api.models.VitalsData;
import api.requests.steps.EncounterSteps;
import api.requests.steps.ReferenceSteps;
import api.specs.RequestSpecs;
import common.annotations.AdminSession;
import common.annotations.WithActiveVisit;
import common.annotations.WithPatient;
import common.assertions.ObservationsAssert;
import common.reporting.StepLogger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ui.BaseUiTest;
import ui.pages.BasePage;
import ui.pages.PatientChartPage;
import ui.pages.Snackbar;

import java.util.List;

// Сессия заканчивается, пока открыта форма показателей.
// Истечение сессии моделируется удалением cookie JSESSIONID: для сервера браузер становится неизвестным.
// Повторный вход — новая сессия admin через API, cookie добавляется без перехода со страницы,
// чтобы форма с введёнными значениями осталась открытой
public class SessionExpiryTest extends BaseUiTest {

    @Test
    @Tag("P1")
    @DisplayName("AUTH-07: при истечении сессии введённые в форму показатели не теряются "
            + "и сохраняются после повторного входа")
    @AdminSession       // ПУ-7: браузер открыт, вход выполнен, локация выбрана
    @WithPatient        // ПУ-4: пациент создан через API
    @WithActiveVisit    // ПУ-6: для пациента открыт активный визит
    public void vitalsEnteredBeforeSessionExpiryAreSavedAfterLoginAgain(TestPatient patient) {
        VitalsData vitals = RandomModelGenerator.generate(VitalsData.class);

        // Шаги 1–4. Открыть карту и форму показателей, ввести вес и температуру, удалить cookie сессии
        // и сохранить: показатели не сохранены, интерфейс сообщает об ошибке, введённые значения остались в форме.
        // Интерфейс не говорит, что сессия закончилась: показывает «Error saving vitals and biometrics»
        // с пояснением «Some of the values entered are invalid»
        PatientChartPage chartPage = new PatientChartPage(patient.getUuid())
                .open()
                .enterVitals(vitals.getTemperature(), vitals.getWeight());
        BasePage.deleteSessionCookie();
        chartPage
                .saveVitals()
                .checkSnackbar(Snackbar.VITALS_SAVE_ERROR)
                .checkNoSnackbar(Snackbar.VITALS_SAVED)
                .checkVitalsFormValues(vitals.getTemperature(), vitals.getWeight());

        // Шаг 5. Войти повторно и сохранить ту же форму: показатели сохранены
        BasePage.loginAgainAsAdmin();
        chartPage
                .saveVitals()
                .checkSnackbar(Snackbar.VITALS_SAVED);

        // GET /obs?patient={uuid}: сохранены значения, введённые до истечения сессии
        List<ObsResponse> observations = EncounterSteps.getObservations(RequestSpecs.adminSpec(), patient.getUuid());
        softly.check(() -> StepLogger.log("Проверить через API, что сохранены введённые температура и вес", () -> {
            ObservationsAssert.assertThatObservations(observations)
                    .hasNumericValue(ReferenceSteps.TEMPERATURE_CONCEPT, vitals.getTemperature())
                    .hasNumericValue(ReferenceSteps.WEIGHT_CONCEPT, vitals.getWeight());
        }));
    }
}
