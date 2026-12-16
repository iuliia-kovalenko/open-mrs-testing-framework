package api.visit;

import common.annotations.WithActiveVisit;
import common.annotations.WithPatient;
import base.BaseTest;
import io.restassured.specification.RequestSpecification;
import api.generators.TestDates;
import api.models.CreateVisitRequest;
import api.models.TestPatient;
import api.models.ValidationError;
import api.models.VisitResponse;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.CrudRequester;
import api.specs.ResponseSpecs;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import common.reporting.StepLogger;
import api.requests.steps.VisitSteps;
import api.specs.RequestSpecs;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.SoftAssertions.assertSoftly;

public class VisitTest extends BaseTest {

    @Test
    @Tag("P0")
    @DisplayName("VIS-03: создание визита — у пациента появляется активный визит")
    @WithPatient // ПУ-4. Пациент создан через API
    public void startedVisitIsActive(TestPatient patient) {
        // ПУ-2. Запросы от имени admin
        RequestSpecification adminSpec = RequestSpecs.adminSpec();

        // Шаг 1. POST /visit с пациентом, типом Facility Visit и локацией. Ожидаем 201.
        VisitResponse visit = VisitSteps.startVisit(adminSpec, patient);

        // UUID из ответа нужен, чтобы найти именно созданный визит в списке.
        assertThat(visit.getUuid()).isNotBlank();

        // Шаг 2. GET /visit?patient={uuid}&includeInactive=false&v=default
        StepLogger.log("Проверить, что созданный визит активен", () -> {
            List<VisitResponse> activeVisits = VisitSteps.getActiveVisits(adminSpec, patient.getUuid());
            // Проверяем размер списка перед обращением к единственному элементу.
            assertThat(activeVisits).hasSize(1);
            VisitResponse activeVisit = activeVisits.get(0);
            assertSoftly(check -> {
                check.assertThat(activeVisit.getUuid()).isEqualTo(visit.getUuid());
                check.assertThat(activeVisit.getStopDatetime()).isNull();
            });
        });
    }

    @Test
    @Tag("P0")
    @DisplayName("VIS-06: завершение визита — время окончания заполнено, визит неактивен")
    @WithPatient // ПУ-4. Пациент создан через API
    @WithActiveVisit // ПУ-6. Для пациента открыт активный визит
    public void closedVisitIsNotActive(TestPatient patient, VisitResponse visit) {
        // ПУ-2. Запросы от имени admin
        RequestSpecification adminSpec = RequestSpecs.adminSpec();

        // Проверяем UUID для запроса на закрытие и отсутствие времени окончания до запроса.
        assertThat(visit.getUuid()).isNotBlank();
        assertThat(visit.getStopDatetime()).isNull();

        // Шаг 1. POST /visit/{uuid} с текущим временем в stopDatetime. Ожидаем 200.
        VisitSteps.closeVisit(adminSpec, visit.getUuid());

        // Шаг 2. Читаем сохранённый визит по UUID и получаем список активных визитов пациента.
        softly.check(() -> StepLogger.log("Проверить сохранённое время окончания визита", () -> {
            VisitResponse savedVisit = VisitSteps.getVisit(adminSpec, visit.getUuid());
            assertThat(savedVisit.getStopDatetime()).isNotBlank();
        }));
        softly.check(() -> StepLogger.log("Проверить отсутствие активных визитов", () -> {
            List<VisitResponse> activeVisits = VisitSteps.getActiveVisits(adminSpec, patient.getUuid());
            assertThat(activeVisits).isEmpty();
        }));
    }

    @Test
    @Tag("P1")
    @DisplayName("VIS-09: второй активный визит того же пациента отклоняется (400)")
    @WithPatient // ПУ-4. Пациент создан через API
    @WithActiveVisit // ПУ-6. Для пациента уже открыт активный визит
    public void secondActiveVisitIsRejected(TestPatient patient, VisitResponse visit) {
        // ПУ-2. Запросы от имени admin
        RequestSpecification adminSpec = RequestSpecs.adminSpec();

        // Второй визит того же пациента с началом «сейчас»
        CreateVisitRequest request = VisitSteps.createVisitRequest(patient);
        request.setStartDatetime(TestDates.format(TestDates.now()));

        // POST /visit: ответ 400, визиты одного пациента не пересекаются (R7)
        new CrudRequester(adminSpec, Endpoint.VISIT,
                ResponseSpecs.requestReturnsFieldError("startDatetime", ValidationError.VISIT_OVERLAPS.getMessage()))
                .post(request);

        // Второй визит не создан: активен только визит из предусловия
        List<VisitResponse> activeVisits = VisitSteps.getActiveVisits(adminSpec, patient.getUuid());
        softly.check(() -> StepLogger.log("Проверить, что активен только прежний визит", () -> {
            assertThat(activeVisits).extracting(VisitResponse::getUuid).containsExactly(visit.getUuid());
        }));
    }
}
