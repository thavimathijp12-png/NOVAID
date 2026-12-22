package com.novaid.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.novaid.entity.ItemCategory;
import com.novaid.entity.ItemStatus;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class DtoValidationNormalizationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void registerRequestNormalizesContactFieldsPreservesPasswordAndValidatesPhone() {
        RegisterRequest req = new RegisterRequest(
                "  Alex Mercer  ",
                "  Alex.Mercer@NovAid.IO ",
                " User@1234 ",
                "  +1 (415) 555-0194 ",
                "   ");

        assertThat(req.fullName()).isEqualTo("Alex Mercer");
        assertThat(req.email()).isEqualTo("alex.mercer@novaid.io");
        assertThat(req.password()).isEqualTo(" User@1234 ");
        assertThat(req.phone()).isEqualTo("+1 (415) 555-0194");
        assertThat(req.city()).isNull();
        assertThat(validator.validate(req)).isEmpty();

        RegisterRequest whitespaceNameAndBadPhone = new RegisterRequest(
                " A ",
                "alex@novaid.io",
                "User@1234",
                "not-a-phone!!",
                null);
        Set<ConstraintViolation<RegisterRequest>> violations = validator.validate(whitespaceNameAndBadPhone);
        assertThat(violations).extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder("fullName", "phone");
    }

    @Test
    void loginAndUpdateProfilePreservePasswordAndRejectInvalidOptionalPhone() {
        LoginRequest login = new LoginRequest("  ADMIN@NovAid.IO ", "  Pass@1234  ");
        assertThat(login.email()).isEqualTo("admin@novaid.io");
        assertThat(login.password()).isEqualTo("  Pass@1234  ");
        assertThat(validator.validate(login)).isEmpty();

        UpdateProfileRequest validBlankPhone = new UpdateProfileRequest("  Jane Doe ", "   ", " Austin ");
        assertThat(validBlankPhone.fullName()).isEqualTo("Jane Doe");
        assertThat(validBlankPhone.phone()).isNull();
        assertThat(validBlankPhone.city()).isEqualTo("Austin");
        assertThat(validator.validate(validBlankPhone)).isEmpty();

        UpdateProfileRequest badPhone = new UpdateProfileRequest("Jane Doe", "abc", "Austin");
        assertThat(validator.validate(badPhone)).extracting(v -> v.getPropertyPath().toString())
                .containsExactly("phone");
    }

    @Test
    void itemDtosRejectWhitespacePaddedShortValuesAndPreserveUpdateImageClearContract() {
        CreateItemRequest padded = new CreateItemRequest(
                " X ",
                ItemCategory.LAPTOPS,
                " Apple ",
                " M3 ",
                "   too short   ",
                "   ",
                true,
                "   ");
        assertThat(padded.imageUrl()).isNull();
        assertThat(padded.lostMessage()).isNull();
        assertThat(validator.validate(padded)).extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder("name", "description");

        UpdateItemRequest clearImage = new UpdateItemRequest(
                "  MacBook Pro ",
                ItemCategory.LAPTOPS,
                " Apple ",
                " M3 Pro ",
                " Space black workstation with sleeve. ",
                "   ",
                ItemStatus.ACTIVE,
                true,
                null);
        assertThat(clearImage.imageUrl()).isEmpty();
        assertThat(validator.validate(clearImage)).isEmpty();
    }

    @Test
    void submitRecoveryRequestNormalizesFieldsValidatesTokenAndKeepsOptionalDeskNote() {
        SubmitRecoveryRequest validWithDeskNote = new SubmitRecoveryRequest(
                "  nvq_8f4a9c2e71b04d3a92e1  ",
                "  Jordan R. ",
                " Finder@Example.COM ",
                " Concierge Desk B ",
                "   Terminal 2  ",
                " Found near gate B14 and left with desk staff. ");
        assertThat(validWithDeskNote.publicToken()).isEqualTo("nvq_8f4a9c2e71b04d3a92e1");
        assertThat(validWithDeskNote.finderEmail()).isEqualTo("finder@example.com");
        assertThat(validWithDeskNote.finderPhone()).isEqualTo("Concierge Desk B");
        assertThat(validator.validate(validWithDeskNote)).isEmpty();

        SubmitRecoveryRequest badToken = new SubmitRecoveryRequest(
                "bad!token",
                " J ",
                "finder@example.com",
                null,
                null,
                "   short   ");
        assertThat(validator.validate(badToken)).extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder("publicToken", "finderName", "message");
    }
}
