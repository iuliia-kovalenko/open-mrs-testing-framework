package api.requests.skeleton.requests;

import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.HttpRequest;
import api.requests.skeleton.interfaces.SessionEndpointInterface;

import static io.restassured.RestAssured.given;

// GET /session — вход, DELETE /session — выход. Возвращает ответ целиком: тесту нужны и тело, и cookie JSESSIONID.
public class SessionRequester extends HttpRequest implements SessionEndpointInterface {

    public SessionRequester(RequestSpecification requestSpecification, Endpoint endpoint, ResponseSpecification responseSpecification) {
        super(requestSpecification, endpoint, responseSpecification);
    }

    @Override
    public ValidatableResponse get() {
        return given()
                .spec(requestSpecification)
                .get(endpoint.getUrl())
                .then()
                .assertThat()
                .spec(responseSpecification);
    }

    // Завершает сессию, cookie которой передан в спецификации запроса
    @Override
    public ValidatableResponse delete() {
        return given()
                .spec(requestSpecification)
                .delete(endpoint.getUrl())
                .then()
                .assertThat()
                .spec(responseSpecification);
    }
}
