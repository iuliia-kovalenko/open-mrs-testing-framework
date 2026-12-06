package ui.visit;

import api.generators.RandomData;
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
import ui.pages.PatientChartPage;
import ui.pages.Snackbar;

import java.util.List;

public class VitalsAndVisitNoteTest extends BaseUiTest {

    // Форма заметки не сохраняется без основного диагноза, в тест-плане диагноз не задан — берём любой из словаря
    private static final String DIAGNOSIS = "Malaria";

    @Test
    @Tag("P0")
    @DisplayName("VIS-04: показатели и заметка, введённые в визите, отображаются в карте пациента")
    @AdminSession       // ПУ-7: браузер открыт, вход выполнен, локация выбрана
    @WithPatient        // пациент для ПУ-6
    @WithActiveVisit    // ПУ-6: для пациента открыт активный визит
    public void vitalsAndVisitNoteAreShownInChart(TestPatient patient) {
        VitalsData vitals = RandomModelGenerator.generate(VitalsData.class);
        String note = "autotest note " + RandomData.getUniqueSuffix();

        // Шаги 1–3. Открыть карту, ввести вес, рост, температуру и сохранить; добавить заметку и сохранить
        new PatientChartPage(patient.getUuid())
                .open()
                .recordVitals(vitals.getTemperature(), vitals.getWeight(), vitals.getHeight())
                .checkSnackbar(Snackbar.VITALS_SAVED)
                .checkVitals(vitals.getTemperature())
                .checkBiometrics(vitals.getWeight(), vitals.getHeight())
                .addVisitNote(DIAGNOSIS, note)
                .checkSnackbar(Snackbar.VISIT_NOTE_SAVED)
                .openVisits()
                .checkVisitNote(note);

        // GET /obs?patient={uuid} возвращает введённые значения
        List<ObsResponse> observations = EncounterSteps.getObservations(RequestSpecs.adminSpec(), patient.getUuid());
        softly.check(() -> StepLogger.log("Проверить через API сохранённые показатели", () -> {
            ObservationsAssert.assertThatObservations(observations)
                    .hasNumericValue(ReferenceSteps.TEMPERATURE_CONCEPT, vitals.getTemperature())
                    .hasNumericValue(ReferenceSteps.WEIGHT_CONCEPT, vitals.getWeight())
                    .hasNumericValue(ReferenceSteps.HEIGHT_CONCEPT, vitals.getHeight());
        }));
        softly.check(() -> StepLogger.log("Проверить через API сохранённую заметку визита", () -> {
            ObservationsAssert.assertThatObservations(observations)
                    .hasTextValue(ReferenceSteps.ENCOUNTER_NOTE_CONCEPT, note);
        }));
    }
}
