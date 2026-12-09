package base;

import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import common.storage.CreatedPatientStorage;
import common.storage.CreatedUserStorage;

public class BaseTest {
    public SoftAssertions softly;

    @BeforeEach
    public void setupTest() {
        this.softly = new SoftAssertions();
    }

    @AfterEach
    public void afterTest() {
        softly.assertAll();
    }

    // отдельный метод: JUnit выполнит его, даже если assertAll() выше упал
    @AfterEach
    public void cleanUpTestData() {
        // учётные записи удаляются, даже если очистка пациентов упала
        try {
            CreatedPatientStorage.deleteAll();
        } finally {
            CreatedUserStorage.deleteAll();
        }
    }
}
