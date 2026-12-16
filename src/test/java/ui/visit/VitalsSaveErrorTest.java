package ui.visit;

import api.configs.Config;
import api.generators.RandomModelGenerator;
import api.models.TestPatient;
import api.models.VitalsData;
import api.requests.skeleton.Endpoint;
import api.requests.steps.EncounterSteps;
import api.specs.RequestSpecs;
import common.annotations.AdminSession;
import common.annotations.WithActiveVisit;
import common.annotations.WithPatient;
import common.annotations.WithProxy;
import common.reporting.StepLogger;
import org.apache.http.HttpStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ui.BaseUiTest;
import ui.mocks.NetworkMocks;
import ui.pages.PatientChartPage;
import ui.pages.Snackbar;

import static com.codeborne.selenide.proxy.RequestMatcher.HttpMethod.POST;
import static org.assertj.core.api.Assertions.assertThat;

public class VitalsSaveErrorTest extends BaseUiTest {

    private static final String SERVER_ERROR_RESPONSE = """
            {"error":{"message":"Unable to save encounter"}}""";

    @Test
    @Tag("P1")
    @DisplayName("VIS-12: ошибка сохранения показателей оставляет введённые данные в форме")
    @WithProxy
    @AdminSession
    @WithPatient
    @WithActiveVisit
    public void vitalsRemainInFormWhenSaveFails(TestPatient patient) {
        VitalsData vitals = RandomModelGenerator.generate(VitalsData.class);
        PatientChartPage chart = new PatientChartPage(patient.getUuid()).open();
        String encounterPath = Config.getProperty("apiVersion") + Endpoint.ENCOUNTER.getUrl();

        NetworkMocks.respondWith(POST, encounterPath, HttpStatus.SC_INTERNAL_SERVER_ERROR, SERVER_ERROR_RESPONSE);

        chart.recordVitals(vitals.getTemperature(), vitals.getWeight(), vitals.getHeight())
                .checkSnackbar(Snackbar.VITALS_SAVE_ERROR)
                .checkNoSnackbar(Snackbar.VITALS_SAVED)
                .checkVitalsFormValues(vitals.getTemperature(), vitals.getWeight(), vitals.getHeight());

        StepLogger.log("Проверить через API, что показатели не записаны", () -> {
            assertThat(EncounterSteps.getObservations(RequestSpecs.adminSpec(), patient.getUuid())).isEmpty();
        });
    }
}
