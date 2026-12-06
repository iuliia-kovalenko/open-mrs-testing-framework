package api.requests.steps;

import api.generators.RandomData;
import api.generators.RandomModelGenerator;
import api.models.CreateUserRequest;
import api.models.PersonNameRequest;
import api.models.PersonRequest;
import api.models.TestUser;
import api.models.UserResponse;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.ValidatedCrudRequester;
import api.specs.ResponseSpecs;
import common.reporting.StepLogger;
import io.restassured.specification.RequestSpecification;

import java.util.List;

// ПУ-10: учётные записи для проверок входа. Пользователь создаётся без ролей: для входа роли не нужны,
// а неверные пароли в тестах блокируют только эту учётную запись, а не admin
public class UserSteps {

    // Запрос со случайными логином, паролем и персоной
    public static CreateUserRequest createUserRequest() {
        CreateUserRequest request = RandomModelGenerator.generate(CreateUserRequest.class);
        request.setPerson(PersonRequest.builder()
                .names(List.of(RandomModelGenerator.generate(PersonNameRequest.class)))
                .gender(RandomData.getGender())
                .build());
        return request;
    }

    // Созданного пользователя запоминает для очистки сырой CrudRequester
    public static TestUser createUser(RequestSpecification spec) {
        CreateUserRequest request = createUserRequest();
        return StepLogger.log("Создать учётную запись без ролей", () -> {
            UserResponse response = new ValidatedCrudRequester<UserResponse>(spec, Endpoint.USER,
                    ResponseSpecs.entityWasCreated())
                    .post(request);
            return new TestUser(response.getUuid(), response.getPerson().getUuid(),
                    request.getUsername(), request.getPassword());
        });
    }

    public static UserResponse getUser(RequestSpecification spec, String uuid) {
        return new ValidatedCrudRequester<UserResponse>(spec, Endpoint.USER, ResponseSpecs.requestReturnsOk())
                .get(uuid);
    }
}
