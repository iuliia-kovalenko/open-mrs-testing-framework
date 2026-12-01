package common.extensions;

import common.annotations.WithActiveVisit;
import common.annotations.WithAppointment;
import common.annotations.WithPatient;
import io.restassured.specification.RequestSpecification;
import api.models.AppointmentResponse;
import api.models.TestPatient;
import api.models.VisitResponse;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.platform.commons.support.AnnotationSupport;
import api.requests.steps.AppointmentSteps;
import api.requests.steps.PatientSteps;
import api.requests.steps.VisitSteps;
import api.specs.RequestSpecs;

import java.lang.annotation.Annotation;
import java.util.Map;

// Готовит данные по аннотациям @WithPatient, @WithActiveVisit, @WithAppointment
// и передаёт их в параметры теста.
// Один extension на все аннотации: порядок «пациент → визит / встреча» задан здесь,
// а не порядком аннотаций над тестом.
//
// BeforeTestExecutionCallback, а не BeforeEachCallback: если упадёт BeforeEachCallback,
// JUnit не вызовет @AfterEach, и очистка в BaseTest не удалит уже созданного пациента.
// После BeforeTestExecutionCallback @AfterEach выполняется всегда.
public class TestDataExtension implements BeforeTestExecutionCallback, ParameterResolver {

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(TestDataExtension.class);

    // Тип параметра → аннотация, которая его создаёт (для понятной ошибки)
    private static final Map<Class<?>, Class<? extends Annotation>> SUPPORTED_TYPES = Map.of(
            TestPatient.class, WithPatient.class,
            VisitResponse.class, WithActiveVisit.class,
            AppointmentResponse.class, WithAppointment.class);

    @Override
    public void beforeTestExecution(ExtensionContext context) {
        boolean withPatient = isAnnotated(context, WithPatient.class);
        boolean withVisit = isAnnotated(context, WithActiveVisit.class);
        boolean withAppointment = isAnnotated(context, WithAppointment.class);

        if (!withPatient) {
            if (withVisit || withAppointment) {
                throw new ExtensionConfigurationException(
                        "@WithActiveVisit и @WithAppointment работают только вместе с @WithPatient");
            }
            return;
        }

        // ПУ-2: запросы от имени admin
        RequestSpecification adminSpec = RequestSpecs.adminSpec();
        ExtensionContext.Store store = context.getStore(NAMESPACE);

        TestPatient patient = PatientSteps.createPatient(adminSpec);
        store.put(TestPatient.class, patient);

        if (withVisit) {
            store.put(VisitResponse.class, VisitSteps.startVisit(adminSpec, patient));
        }
        if (withAppointment) {
            store.put(AppointmentResponse.class, AppointmentSteps.createAppointment(adminSpec, patient));
        }
    }

    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        return SUPPORTED_TYPES.containsKey(parameterContext.getParameter().getType());
    }

    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        Class<?> type = parameterContext.getParameter().getType();
        Object value = extensionContext.getStore(NAMESPACE).get(type, type);
        if (value == null) {
            throw new ParameterResolutionException("Параметр " + type.getSimpleName()
                    + " не подготовлен: добавьте над тестом @" + SUPPORTED_TYPES.get(type).getSimpleName());
        }
        return value;
    }

    // Аннотация над методом или над классом теста
    private static boolean isAnnotated(ExtensionContext context, Class<? extends Annotation> annotation) {
        return AnnotationSupport.isAnnotated(context.getTestMethod(), annotation)
                || AnnotationSupport.isAnnotated(context.getTestClass(), annotation);
    }
}
