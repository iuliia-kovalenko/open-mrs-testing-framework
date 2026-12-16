package api.requests.skeleton.requests;

import io.restassured.response.Response;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import api.models.BaseModel;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.HttpRequest;
import api.requests.skeleton.interfaces.CrudEndpointInterface;
import common.storage.CreatedPatientStorage;
import common.storage.CreatedUserStorage;

import static io.restassured.RestAssured.given;

public class CrudRequester extends HttpRequest implements CrudEndpointInterface {

    public CrudRequester(RequestSpecification requestSpecification, Endpoint endpoint, ResponseSpecification responseSpecification) {
        super(requestSpecification, endpoint, responseSpecification);
    }

    @Override
    public ValidatableResponse post(BaseModel model) {
        Response response = given()
                .spec(requestSpecification)
                .body(model)
                .post(endpoint.getUrl());

        // Запоминаем созданного пациента или пользователя для очистки до проверки статуса: так он не потеряется,
        // даже если негативный кейс ждал ошибку, а сервер его создал и ответил 201
        if (endpoint == Endpoint.PATIENT && response.statusCode() == 201) {
            CreatedPatientStorage.add(response.path("uuid"));
        }
        if (endpoint == Endpoint.USER && response.statusCode() == 201) {
            CreatedUserStorage.add(response.path("uuid"), response.path("person.uuid"));
        }

        return response
                .then()
                .assertThat()
                .spec(responseSpecification);
    }

    // v=full — полное представление объекта: без него OpenMRS возвращает урезанный набор полей
    @Override
    public ValidatableResponse get(String uuid) {
        return given()
                .spec(requestSpecification)
                .queryParam("v", "full")
                .get(endpoint.getUrl() + "/" + uuid)
                .then()
                .assertThat()
                .spec(responseSpecification);
    }

    @Override
    public ValidatableResponse update(String uuid, BaseModel model) {
        return given()
                .spec(requestSpecification)
                .body(model)
                .post(endpoint.getUrl() + "/" + uuid)
                .then()
                .assertThat()
                .spec(responseSpecification);
    }

    // OpenMRS не удаляет запись, а помечает её voided = 1; reason — обязательная причина удаления
    @Override
    public ValidatableResponse delete(String uuid) {
        return given()
                .spec(requestSpecification)
                .queryParam("reason", "autotest")
                .delete(endpoint.getUrl() + "/" + uuid)
                .then()
                .assertThat()
                .spec(responseSpecification);
    }

    // purge=true — запись удаляется из базы совсем. Сервер удалит её, только если на неё не ссылаются другие таблицы
    @Override
    public ValidatableResponse purge(String uuid) {
        return given()
                .spec(requestSpecification)
                .queryParam("purge", true)
                .delete(endpoint.getUrl() + "/" + uuid)
                .then()
                .assertThat()
                .spec(responseSpecification);
    }
}
