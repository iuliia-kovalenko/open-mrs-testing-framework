package ui.patient;

import api.models.TestPatient;
import common.annotations.AdminSession;
import common.annotations.WithPatient;
import common.reporting.StepLogger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ui.BaseUiTest;
import ui.pages.HomePage;
import ui.pages.PatientChartPage;

import static org.assertj.core.api.Assertions.assertThat;

public class PatientSearchUiTest extends BaseUiTest {

    @Test
    @Tag("P0")
    @DisplayName("SRCH-01: поиск пациента по имени в интерфейсе и открытие карты")
    @AdminSession   // ПУ-7: браузер открыт, вход выполнен, локация выбрана
    @WithPatient    // ПУ-4: пациент создан через API
    public void patientFoundByNameAndChartOpened(TestPatient patient) {
        String patientName = patient.getGivenName() + " " + patient.getFamilyName();

        // Шаги 1–2. Ввести фамилию пациента в поиск, выбрать пациента в результатах:
        // открыта карта выбранного пациента, OpenMRS ID совпадает с созданным
        PatientChartPage chart = new HomePage()
                .open()
                .searchPatient(patient.getFamilyName())
                .openSearchResult(patientName)
                .checkPatientName(patientName)
                .checkOpenMrsId(patient.getOpenMrsId());

        softly.check(() -> StepLogger.log("Проверить, что открыта карта созданного пациента", () -> {
            assertThat(chart.getPatientUuid()).isEqualTo(patient.getUuid());
        }));
    }
}
