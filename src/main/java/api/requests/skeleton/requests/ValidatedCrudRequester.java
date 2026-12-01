package api.requests.skeleton.requests;

import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import api.models.BaseModel;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.HttpRequest;
import api.requests.skeleton.interfaces.CrudEndpointInterface;
import common.storage.CreatedPatientStorage;

// сразу возвращает модель ответа. Внутри — сырой CrudRequester.
public class ValidatedCrudRequester<T extends BaseModel> extends HttpRequest implements CrudEndpointInterface {
    CrudRequester crudRequester;

    public ValidatedCrudRequester(RequestSpecification requestSpecification, Endpoint endpoint, ResponseSpecification responseSpecification) {
        super(requestSpecification, endpoint, responseSpecification);
        this.crudRequester = new CrudRequester(requestSpecification, endpoint, responseSpecification);
    }

    // созданного пациента для очистки запоминает сырой CrudRequester
    @Override
    public T post(BaseModel model) {
        return (T) crudRequester.post(model).extract().as(endpoint.getResponseModel());
    }

    @Override
    public T get(String uuid) {
        return (T) crudRequester.get(uuid).extract().as(endpoint.getResponseModel());
    }

    @Override
    public T update(String uuid, BaseModel model) {
        return (T) crudRequester.update(uuid, model).extract().as(endpoint.getResponseModel());
    }

    // Пациент только помечается voided = 1 и остаётся в базе, поэтому из storage его не убираем — его удалит очистка
    @Override
    public String delete(String uuid) {
        return crudRequester.delete(uuid).extract().asString();
    }

    @Override
    public String purge(String uuid) {
        String response = crudRequester.purge(uuid).extract().asString();

        // пациента в базе больше нет — убираем его из storage, чтобы очистка не удаляла его повторно
        if (endpoint == Endpoint.PATIENT) {
            CreatedPatientStorage.remove(uuid);
        }
        return response;
    }
}
