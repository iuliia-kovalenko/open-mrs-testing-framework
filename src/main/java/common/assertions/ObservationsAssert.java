package common.assertions;

import api.models.ObsResponse;
import org.assertj.core.api.AbstractAssert;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// Проверки наблюдений пациента (GET /obs?patient=...): показатели и заметки
public class ObservationsAssert extends AbstractAssert<ObservationsAssert, List<ObsResponse>> {

    private ObservationsAssert(List<ObsResponse> actual) {
        super(actual, ObservationsAssert.class);
    }

    public static ObservationsAssert assertThatObservations(List<ObsResponse> actual) {
        return new ObservationsAssert(actual);
    }

    // Показатель с числовым значением, например вес по понятию 5089AAAA...
    public ObservationsAssert hasNumericValue(String conceptUuid, double expectedValue) {
        isNotNull();

        assertThat(actual)
                .as("Наблюдение %s со значением %s", conceptUuid, expectedValue)
                .anySatisfy(obs -> {
                    assertThat(obs.getConcept().getUuid()).isEqualTo(conceptUuid);
                    assertThat(obs.getValue()).isEqualTo(expectedValue);
                });

        return this;
    }

    // Наблюдение с текстовым значением, например текст заметки к визиту
    public ObservationsAssert hasTextValue(String conceptUuid, String expectedText) {
        isNotNull();

        assertThat(actual)
                .as("Наблюдение %s с текстом «%s»", conceptUuid, expectedText)
                .anySatisfy(obs -> {
                    assertThat(obs.getConcept().getUuid()).isEqualTo(conceptUuid);
                    assertThat(obs.getValue()).isEqualTo(expectedText);
                });

        return this;
    }
}
