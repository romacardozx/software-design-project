package ar.edu.unsam.ddso.tp.model;

import ar.edu.unsam.ddso.tp.model.exceptions.DomainException;
import ar.edu.unsam.ddso.tp.model.exceptions.InactiveTagException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.jspecify.annotations.Nullable;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "digitizations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Digitization extends AuditableEntity {

    private static final int MAX_URL_LENGTH = 2048;
    private static final int MAX_DESCRIPTION_LENGTH = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private @Nullable Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "piece_id", nullable = false)
    private @Nullable Piece piece;

    @Column(nullable = false, length = MAX_URL_LENGTH)
    private String url = "";

    @Column(nullable = false, length = MAX_DESCRIPTION_LENGTH)
    private String description = "";

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "digitization_tags",
            joinColumns = @JoinColumn(name = "digitization_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private Set<Tag> tags = new LinkedHashSet<>();

    private Digitization(Piece piece, String validatedUrl, String validatedDescription) {
        this.piece = piece;
        this.url = validatedUrl;
        this.description = validatedDescription;
    }

    public static Digitization create(Piece piece, String url, String description) {
        return new Digitization(piece, validateUrl(url), validateDescription(description));
    }

    public static String validateUrl(String rawUrl) {
        String trimmed = rawUrl.trim();
        if (trimmed.isEmpty()) {
            throw new DomainException("Digitization URL must not be blank");
        }
        if (trimmed.length() > MAX_URL_LENGTH) {
            throw new DomainException(
                    "Digitization URL must not exceed " + MAX_URL_LENGTH + " characters");
        }
        try {
            URI uri = new URI(trimmed);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || host == null) {
                throw new DomainException("Digitization URL must be a valid http or https URL");
            }
            String lowerScheme = scheme.toLowerCase(Locale.ROOT);
            if (!"http".equals(lowerScheme) && !"https".equals(lowerScheme)) {
                throw new DomainException("Digitization URL must use http or https scheme");
            }
        } catch (URISyntaxException ex) {
            throw new DomainException("Digitization URL is malformed: " + trimmed);
        }
        return trimmed;
    }

    private static String validateDescription(String rawDescription) {
        String trimmed = rawDescription.trim();
        if (trimmed.isEmpty()) {
            throw new DomainException("Digitization description must not be blank");
        }
        if (trimmed.length() > MAX_DESCRIPTION_LENGTH) {
            throw new DomainException(
                    "Digitization description must not exceed "
                            + MAX_DESCRIPTION_LENGTH
                            + " characters");
        }
        return trimmed;
    }

    public void addTag(Tag tag) {
        if (!tag.isActive()) {
            throw new InactiveTagException(tag.getName());
        }
        this.tags.add(tag);
    }

    public void removeTag(Tag tag) {
        this.tags.remove(tag);
    }

    @Override
    public boolean equals(@Nullable Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Digitization that)) {
            return false;
        }
        if (this.id != null && that.id != null) {
            return Objects.equals(this.id, that.id);
        }
        return Objects.equals(this.url, that.url);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(this.url);
    }
}
