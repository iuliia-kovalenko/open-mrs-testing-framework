package common.storage;

import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.CrudRequester;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import common.reporting.StepLogger;

import java.util.LinkedHashMap;
import java.util.Map;

// Очистка учётных записей, созданных тестом. Хранится пара «uuid пользователя → uuid его персоны».
// Обе записи удаляются через API с purge=true: сначала пользователь, потом персона,
// которая создаётся вместе с ним и после его удаления ни на что не ссылается
public class CreatedUserStorage {

    // У каждого потока свой список — как в CreatedPatientStorage
    private static final ThreadLocal<Map<String, String>> users = ThreadLocal.withInitial(LinkedHashMap::new);

    public static void add(String userUuid, String personUuid) {
        users.get().put(userUuid, personUuid);
    }

    public static void deleteAll() {
        Map<String, String> created = users.get();
        if (created.isEmpty()) {
            return;
        }

        StepLogger.log("Удалить тестовые учётные записи", () -> {
            try {
                created.forEach((userUuid, personUuid) -> {
                    new CrudRequester(RequestSpecs.adminSpec(), Endpoint.USER, ResponseSpecs.requestReturnsNoContent())
                            .purge(userUuid);
                    new CrudRequester(RequestSpecs.adminSpec(), Endpoint.PERSON, ResponseSpecs.requestReturnsNoContent())
                            .purge(personUuid);
                });
            } finally {
                // список чистим, даже если удаление упало, — как в CreatedPatientStorage
                created.clear();
            }
        });
    }
}
