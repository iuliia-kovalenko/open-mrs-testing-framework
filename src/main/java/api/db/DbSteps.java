package api.db;

import api.db.rows.AppointmentRow;
import api.db.rows.PatientIdentifierRow;
import api.db.rows.PersonNameRow;
import api.db.rows.PersonRow;
import api.db.rows.VisitRow;

// Чтение строк таблиц в модели. Названия столбцов — только здесь, в тестах их нет.
// Столбцы должны совпадать с SELECT соответствующего запроса из DbQueries.
public class DbSteps {

    private DbSteps() {
    }

    public static PersonRow getPerson(String personUuid) {
        return DbClient.getRow(DbQueries.PERSON, personUuid, rs -> PersonRow.builder()
                .gender(rs.getString("gender"))
                .birthdate(rs.getString("birthdate"))
                .build());
    }

    public static PersonNameRow getPersonName(String personUuid) {
        return DbClient.getRow(DbQueries.PERSON_NAME, personUuid, rs -> PersonNameRow.builder()
                .givenName(rs.getString("given_name"))
                .familyName(rs.getString("family_name"))
                .build());
    }

    public static PatientIdentifierRow getPatientIdentifier(String patientUuid) {
        return DbClient.getRow(DbQueries.PATIENT_IDENTIFIER, patientUuid, rs -> PatientIdentifierRow.builder()
                .identifier(rs.getString("identifier"))
                .build());
    }

    public static VisitRow getVisit(String visitUuid) {
        return DbClient.getRow(DbQueries.VISIT, visitUuid, rs -> VisitRow.builder()
                .dateStopped(rs.getString("date_stopped"))
                .build());
    }

    public static AppointmentRow getAppointment(String appointmentUuid) {
        return DbClient.getRow(DbQueries.APPOINTMENT, appointmentUuid, rs -> AppointmentRow.builder()
                .status(rs.getString("status"))
                .build());
    }
}
