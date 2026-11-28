package ar.edu.unsam.ddso.tp.model;

import ar.edu.unsam.ddso.tp.model.exceptions.DomainException;
import ar.edu.unsam.ddso.tp.model.exceptions.DuplicateDigitizationUrlException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "pieces")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Piece extends AuditableEntity {

    private static final int MAX_NAME_LENGTH = 200;
    private static final int MAX_DESCRIPTION_LENGTH = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private @Nullable Long id;

    @Column(nullable = false, length = MAX_NAME_LENGTH)
    private String name = "";

    @Column(length = MAX_DESCRIPTION_LENGTH)
    private @Nullable String description;

    @Column(name = "piece_date", nullable = false)
    private LocalDate pieceDate = LocalDate.EPOCH;

    @OneToMany(
            mappedBy = "piece",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<Digitization> digitizations = new ArrayList<>();

    private Piece(
            String validatedName, @Nullable String normalizedDescription, LocalDate pieceDate) {
        this.name = validatedName;
        this.description = normalizedDescription;
        this.pieceDate = pieceDate;
    }

    public static Piece create(String name, @Nullable String description, LocalDate pieceDate) {
        return new Piece(validateName(name), normalizeDescription(description), pieceDate);
    }

    private static String validateName(String rawName) {
        String trimmed = rawName.trim();
        if (trimmed.isEmpty()) {
            throw new DomainException("Piece name must not be blank");
        }
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new DomainException(
                    "Piece name must not exceed " + MAX_NAME_LENGTH + " characters");
        }
        return trimmed;
    }

    private static @Nullable String normalizeDescription(@Nullable String rawDescription) {
        if (rawDescription == null) {
            return null;
        }
        String trimmed = rawDescription.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > MAX_DESCRIPTION_LENGTH) {
            throw new DomainException(
                    "Piece description must not exceed "
                            + MAX_DESCRIPTION_LENGTH
                            + " characters");
        }
        return trimmed;
    }

    public Digitization addDigitization(String url, String digitizationDescription) {
        String validatedUrl = Digitization.validateUrl(url);
        boolean duplicate =
                this.digitizations.stream().anyMatch(d -> d.getUrl().equals(validatedUrl));
        if (duplicate) {
            throw new DuplicateDigitizationUrlException(validatedUrl);
        }
        Digitization digitization =
                Digitization.create(this, validatedUrl, digitizationDescription);
        this.digitizations.add(digitization);
        return digitization;
    }

    public boolean removeDigitization(Long digitizationId) {
        return this.digitizations.removeIf(d -> digitizationId.equals(d.getId()));
    }
}
