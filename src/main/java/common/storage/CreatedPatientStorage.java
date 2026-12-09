package common.storage;

import api.db.DbCleanupQueries;
import api.db.DbClient;
import common.reporting.StepLogger;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.CrudRequester;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;

import java.util.ArrayList;
import java.util.List;

// Полная очистка тестовых данных. Хранится только uuid пациента: визиты, приёмы, показатели и встречи
// находятся по пациенту в SQL. Сначала SQL удаляет связанные строки, потом пациент удаляется через API с purge=true
// (без связанных данных сервер удаляет его вместе с именем и идентификатором).
public class CreatedPatientStorage {

    // У каждого потока свой список: тест и его @AfterEach в JUnit 5 выполняются в одном потоке,
    // поэтому при параллельном запуске очистка удаляет только пациентов своего теста
    private static final ThreadLocal<List<String>> patientUuids = ThreadLocal.withInitial(ArrayList::new);

    public static void add(String uuid) {
        patientUuids.get().add(uuid);
    }

    public static void remove(String uuid) {
        patientUuids.get().remove(uuid);
    }

    public static void deleteAll() {
        List<String> uuids = patientUuids.get();
        if (uuids.isEmpty()) {
            return;
        }

        StepLogger.log("Удалить тестовых пациентов и их данные", () -> {
            try {
                for (String uuid : uuids) {
                    for (String sql : DbCleanupQueries.DELETE_PATIENT_DATA) {
                        DbClient.update(sql, uuid);
                    }
                    new CrudRequester(RequestSpecs.adminSpec(), Endpoint.PATIENT, ResponseSpecs.requestReturnsNoContent())
                            .purge(uuid);
                }
                DbClient.update(DbCleanupQueries.DELETE_UNUSED_RECURRING_PATTERNS);
            } finally {
                // список чистим, даже если удаление упало: иначе следующий тест в этом потоке снова споткнётся о тех же пациентов
                uuids.clear();
            }
        });
    }
}
