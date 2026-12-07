package ui.e2e;

import api.configs.Config;
import api.generators.RandomData;
import api.generators.RandomModelGenerator;
import api.generators.TestDates;
import api.models.AppointmentResponse;
import api.models.AppointmentStatus;
import api.models.ObsResponse;
import api.models.PatientIdentifierResponse;
import api.models.PatientResponse;
import api.models.SessionResponse;
import api.models.VisitResponse;
import api.models.VitalsData;
import api.requests.steps.AppointmentSteps;
import api.requests.steps.EncounterSteps;
import api.requests.steps.PatientSteps;
import api.requests.steps.ReferenceSteps;
import api.requests.steps.SessionSteps;
import api.requests.steps.VisitSteps;
import api.specs.RequestSpecs;
import common.assertions.AppointmentAssert;
import common.assertions.ObservationsAssert;
import common.reporting.StepLogger;
import common.storage.CreatedPatientStorage;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ui.BaseUiTest;
import ui.pages.AppointmentsPage;
import ui.pages.LoginPage;
import ui.pages.PatientAppointmentsPage;
import ui.pages.PatientChartPage;
import ui.pages.PatientRegistrationPage;
import ui.pages.Snackbar;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class ClinicJourneyUiTest extends BaseUiTest {

    private static final String LOCATION = "Outpatient Clinic";
    private static final String SERVICE = "Outpatient Department";

    @Test
    @Tag("P0")
    @DisplayName("E2E-01: регистрация пациента, запись и завершение приёма в OpenMRS")
    public void clinicJourneyThroughUi() {
        String sessionId = new LoginPage().open().signIn(
                Config.getProperty("admin.username"), Config.getProperty("admin.password"), LOCATION);
        RequestSpecification adminSpec = RequestSpecs.adminSpec();
        SessionResponse session = SessionSteps.getSession(sessionId);
        StepLogger.log("Проверить сессию браузера и выбранную локацию", () -> {
            assertThat(session.getAuthenticated()).isTrue();
            assertThat(session.getSessionLocation()).isNotNull();
            assertThat(session.getSessionLocation().getUuid()).isEqualTo(ReferenceSteps.getLocationUuid());
        });

        String givenName = "Anna";
        String familyName = "Test" + RandomData.getUniqueSuffix();
        String patientName = givenName + " " + familyName;
        LocalDate birthdate = LocalDate.parse(TestDates.birthdateForAge(RandomData.getAge()));
        String patientUuid = new PatientRegistrationPage().open().registerPatient(givenName, familyName, birthdate);
        CreatedPatientStorage.add(patientUuid);

        StepLogger.log("Проверить регистрацию и поиск по OpenMRS ID", () -> {
            PatientResponse patient = PatientSteps.getPatient(adminSpec, patientUuid);
            assertThat(patient.getPerson().getPreferredName().getGivenName()).isEqualTo(givenName);
            assertThat(patient.getPerson().getPreferredName().getFamilyName()).isEqualTo(familyName);
            assertThat(patient.getPerson().getGender()).isEqualTo("F");
            assertThat(patient.getPerson().getBirthdate()).startsWith(birthdate.toString());

            String identifierType = ReferenceSteps.getIdentifierTypeUuid();
            List<String> identifiers = patient.getIdentifiers().stream()
                    .filter(identifier -> identifierType.equals(identifier.getIdentifierType().getUuid()))
                    .map(PatientIdentifierResponse::getIdentifier)
                    .toList();
            assertThat(identifiers).singleElement().asString().isNotBlank();
            assertThat(PatientSteps.searchByIdentifier(adminSpec, identifiers.getFirst()))
                    .extracting(PatientResponse::getUuid).containsExactly(patientUuid);
        });

        ZonedDateTime appointmentDay = TestDates.now();
        new PatientAppointmentsPage(patientUuid).open()
                .scheduleForToday(LOCATION, SERVICE)
                .checkSnackbar(Snackbar.APPOINTMENT_SCHEDULED);

        List<AppointmentResponse> appointments = AppointmentSteps.searchByDate(adminSpec, patientUuid, appointmentDay);
        StepLogger.log("Проверить запись в Outpatient Department со статусом Scheduled", () -> {
            assertThat(appointments).singleElement().satisfies(appointment -> {
                AppointmentAssert.assertThatAppointment(appointment).hasStatus(AppointmentStatus.SCHEDULED);
                assertThat(appointment.getService().getUuid()).isEqualTo(ReferenceSteps.getAppointmentServiceUuid());
            });
        });
        String appointmentUuid = appointments.getFirst().getUuid();

        AppointmentsPage appointmentsPage = new AppointmentsPage().open()
                .checkIn(patientName)
                .checkSnackbar(Snackbar.CHECKED_IN)
                .checkAppointmentStatus(patientName, AppointmentStatus.CHECKED_IN);
        List<VisitResponse> activeVisits = VisitSteps.getActiveVisits(adminSpec, patientUuid);
        StepLogger.log("Проверить отметку о приходе и открытый визит пациента", () -> {
            AppointmentAssert.assertThatAppointment(AppointmentSteps.getAppointment(adminSpec, appointmentUuid))
                    .hasStatus(AppointmentStatus.CHECKED_IN);
            assertThat(activeVisits).singleElement().satisfies(visit -> assertThat(visit.getStopDatetime()).isNull());
        });
        String visitUuid = activeVisits.getFirst().getUuid();

        VitalsData vitals = RandomModelGenerator.generate(VitalsData.class);
        String note = "autotest note " + RandomData.getUniqueSuffix();
        PatientChartPage chart = new PatientChartPage(patientUuid).open()
                .recordVitals(vitals.getTemperature(), vitals.getWeight(), vitals.getHeight())
                .checkSnackbar(Snackbar.VITALS_SAVED)
                .addVisitNote("Malaria", note)
                .checkSnackbar(Snackbar.VISIT_NOTE_SAVED);
        checkVisitObservations(adminSpec, patientUuid, visitUuid, vitals, note);

        chart.endVisit().checkSnackbar(Snackbar.VISIT_ENDED);
        StepLogger.log("Проверить, что визит завершён", () -> {
            assertThat(VisitSteps.getVisit(adminSpec, visitUuid).getStopDatetime()).isNotBlank();
            assertThat(VisitSteps.getActiveVisits(adminSpec, patientUuid)).isEmpty();
        });

        appointmentsPage.open().complete(patientName)
                .checkSnackbar(Snackbar.APPOINTMENT_ENDED)
                .checkAppointmentStatus(patientName, AppointmentStatus.COMPLETED);
        StepLogger.log("Проверить итоговый статус встречи Completed", () -> {
            AppointmentAssert.assertThatAppointment(AppointmentSteps.getAppointment(adminSpec, appointmentUuid))
                    .hasStatus(AppointmentStatus.COMPLETED);
        });
        checkVisitObservations(adminSpec, patientUuid, visitUuid, vitals, note);
    }

    private void checkVisitObservations(RequestSpecification spec, String patientUuid, String visitUuid,
                                        VitalsData vitals, String note) {
        softly.check(() -> StepLogger.log("Проверить сохранённые показатели и заметку в этом визите", () -> {
            List<ObsResponse> observations = EncounterSteps.getObservationsInVisit(spec, patientUuid, visitUuid);
            ObservationsAssert.assertThatObservations(observations)
                    .hasNumericValue(ReferenceSteps.TEMPERATURE_CONCEPT, vitals.getTemperature())
                    .hasNumericValue(ReferenceSteps.WEIGHT_CONCEPT, vitals.getWeight())
                    .hasNumericValue(ReferenceSteps.HEIGHT_CONCEPT, vitals.getHeight())
                    .hasTextValue(ReferenceSteps.ENCOUNTER_NOTE_CONCEPT, note);
        }));
    }
}
