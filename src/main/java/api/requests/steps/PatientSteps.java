package api.requests.steps;

import api.generators.RandomData;
import api.generators.RandomModelGenerator;
import api.generators.TestDates;
import io.restassured.specification.RequestSpecification;
import api.models.CreatePatientRequest;
import api.models.GeneratedIdentifierResponse;
import api.models.PatientIdentifierRequest;
import api.models.PatientResponse;
import api.models.PersonAttributeRequest;
import api.models.PersonNameRequest;
import api.models.PersonNameResponse;
import api.models.PersonRequest;
import api.models.TestPatient;
import common.reporting.StepLogger;
import api.requests.skeleton.Endpoint;
import api.requests.skeleton.requests.CrudRequester;
import api.requests.skeleton.requests.ValidatedActionRequester;
import api.requests.skeleton.requests.ValidatedCrudRequester;
import api.requests.skeleton.requests.ValidatedSearchRequester;
import api.specs.ResponseSpecs;

import java.util.List;
import java.util.Map;

public class PatientSteps {

    // Получение нового OpenMRS ID
    public static String generateOpenMrsId(RequestSpecification spec) {
        return StepLogger.log("Получить новый OpenMRS ID", () -> {
            GeneratedIdentifierResponse response =
                    new ValidatedActionRequester<GeneratedIdentifierResponse>(
                            spec,
                            Endpoint.IDGEN_IDENTIFIER,
                            ResponseSpecs.entityWasCreated())
                            .post(null, ReferenceSteps.getIdgenSourceUuid());

            return response.getIdentifier();
        });
    }

    // Случайные данные человека: имя, фамилия с уникальным окончанием, пол, дата рождения.
    // Нужны и запросу регистрации через API, и форме регистрации в UI
    public static PersonRequest createPersonRequest() {
        PersonNameRequest name =
                RandomModelGenerator.generate(PersonNameRequest.class);

        name.setFamilyName(name.getFamilyName() + RandomData.getUniqueSuffix());

        return PersonRequest.builder()
                .names(List.of(name))
                .gender(RandomData.getGender())
                .birthdate(TestDates.birthdateForAge(RandomData.getAge()))
                .build();
    }

    // Формирование запроса на регистрацию пациента
    public static CreatePatientRequest createPatientRequest(String openMrsId) {
        PersonRequest person = createPersonRequest();

        PatientIdentifierRequest identifier = PatientIdentifierRequest.builder()
                .identifier(openMrsId)
                .identifierType(ReferenceSteps.getIdentifierTypeUuid())
                .location(ReferenceSteps.getLocationUuid())
                .preferred(true)
                .build();

        return CreatePatientRequest.builder()
                .person(person)
                .identifiers(List.of(identifier))
                .build();
    }

    // Запрос на регистрацию со случайными данными и новым OpenMRS ID.
    // Кейсы валидации меняют в нём одно поле и отправляют сами
    public static CreatePatientRequest createPatientRequest(RequestSpecification spec) {
        return createPatientRequest(generateOpenMrsId(spec));
    }

    // Телефон пациента: атрибут типа «Telephone Number»
    public static PersonAttributeRequest createPhoneAttribute(String phoneNumber) {
        return PersonAttributeRequest.builder()
                .attributeType(ReferenceSteps.getTelephoneAttributeTypeUuid())
                .value(phoneNumber)
                .build();
    }

    // ПУ-4: создание пациента со случайными данными
    public static TestPatient createPatient(RequestSpecification spec) {
        return createPatient(spec, createPatientRequest(spec));
    }

    // Создание пациента по готовому запросу
    public static TestPatient createPatient(
            RequestSpecification spec, CreatePatientRequest request) {

        return StepLogger.log("Создать тестового пациента", () -> {
            PatientResponse response =
                    new ValidatedCrudRequester<PatientResponse>(
                            spec,
                            Endpoint.PATIENT,
                            ResponseSpecs.entityWasCreated())
                            .post(request);

            return toTestPatient(request, response);
        });
    }

    // UUID из ответа, остальные данные из запроса
    private static TestPatient toTestPatient(
            CreatePatientRequest request, PatientResponse response) {

        PersonNameRequest name = request.getPerson().getNames().get(0);

        return new TestPatient(
                response.getUuid(),
                request.getIdentifiers().get(0).getIdentifier(),
                name.getGivenName(),
                name.getFamilyName(),
                request.getPerson().getGender(),
                request.getPerson().getBirthdate());
    }

    // Удаление пациента: DELETE /patient/{uuid}. OpenMRS не стирает запись, а помечает её удалённой (voided).
    // Пациент остаётся в списке на очистку: после теста его сотрёт purge
    public static void deletePatient(RequestSpecification spec, String uuid) {
        StepLogger.log("Удалить пациента",
                () -> new CrudRequester(spec, Endpoint.PATIENT, ResponseSpecs.requestReturnsNoContent())
                        .delete(uuid));
    }

    // Изменение имени пациента: POST /person/{uuid}/name/{uuid}. UUID персоны совпадает с UUID пациента.
    // Сервер меняет только поля, переданные в запросе
    public static PersonNameResponse updateName(RequestSpecification spec, String patientUuid, String nameUuid,
                                                PersonNameRequest request) {
        return StepLogger.log("Изменить имя пациента",
                () -> new ValidatedActionRequester<PersonNameResponse>(spec, Endpoint.PERSON_NAME,
                        ResponseSpecs.requestReturnsOk())
                        .post(request, patientUuid, nameUuid));
    }

    // Получение пациента по UUID
    public static PatientResponse getPatient(
            RequestSpecification spec, String uuid) {

        return new ValidatedCrudRequester<PatientResponse>(
                spec,
                Endpoint.PATIENT,
                ResponseSpecs.requestReturnsOk())
                .get(uuid);
    }

    // Поиск пациента по OpenMRS ID
    public static List<PatientResponse> searchByIdentifier(
            RequestSpecification spec, String identifier) {

        return new ValidatedSearchRequester<PatientResponse>(
                spec,
                Endpoint.PATIENT,
                ResponseSpecs.requestReturnsOk())
                .search(Map.of("identifier", identifier));
    }

    // Поиск пациента по имени или фамилии
    public static List<PatientResponse> searchByName(
            RequestSpecification spec, String name) {

        return new ValidatedSearchRequester<PatientResponse>(
                spec,
                Endpoint.PATIENT,
                ResponseSpecs.requestReturnsOk())
                .search(Map.of("q", name));
    }
}