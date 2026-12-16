package api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

// Персональные данные пациента в запросе
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PersonRequest extends BaseModel {
    private List<PersonNameRequest> names;
    private String gender;      // значение из Gender
    private String birthdate;   // 1990-05-10
    // true — дата рождения рассчитана по примерному возрасту, а не известна точно
    private Boolean birthdateEstimated;
    private List<PersonAddress> addresses;
    private List<PersonAttributeRequest> attributes;
}
