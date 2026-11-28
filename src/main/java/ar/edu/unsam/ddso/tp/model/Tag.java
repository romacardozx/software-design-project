package ar.edu.unsam.ddso.tp.model;

import ar.edu.unsam.ddso.tp.model.exceptions.DomainException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

@Entity
@Table(name = "tags")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Tag extends AuditableEntity {

    private static final int MAX_NAME_LENGTH = 50;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private @Nullable Long id;

    @Column(nullable = false, unique = true, length = MAX_NAME_LENGTH)
    private String name = "";

    @Column(name = "deleted_at")
    private @Nullable Instant deletedAt;

    private Tag(String normalizedName) {
        this.name = normalizedName;
    }

    public static Tag create(String rawName) {
        return new Tag(normalizeName(rawName));
    }

    public static String normalizeName(String rawName) {
        String normalized = rawName.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            throw new DomainException("Tag name must not be blank");
        }
        if (normalized.length() > MAX_NAME_LENGTH) {
            throw new DomainException(
                    "Tag name must not exceed " + MAX_NAME_LENGTH + " characters");
        }
        return normalized;
    }

    public boolean isActive() {
        return deletedAt == null;
    }

    public void rename(String newName) {
        this.name = normalizeName(newName);
    }

    public void deactivate() {
        if (this.deletedAt == null) {
            this.deletedAt = Instant.now();
        }
    }

    public void activate() {
        this.deletedAt = null;
    }

    @Override
    public boolean equals(@Nullable Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Tag that)) {
            return false;
        }
        if (this.id != null && that.id != null) {
            return Objects.equals(this.id, that.id);
        }
        return Objects.equals(this.name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(this.name);
    }
}
