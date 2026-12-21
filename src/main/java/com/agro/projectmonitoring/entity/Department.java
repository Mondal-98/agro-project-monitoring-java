package com.agro.projectmonitoring.entity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(
        name = "departments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_departments_code",
                        columnNames = "code"
                )
        }
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Department extends BaseEntity {

    @Column(
            name = "code",
            nullable = false,
            length = 20
    )
    private String code;

    @Column(
            name = "name",
            nullable = false,
            length = 150
    )
    private String name;

    @Column(
            name = "description",
            length = 500
    )
    private String description;

    @Column(
            name = "is_active",
            nullable = false
    )
    private boolean active = true;

    public Department(
            String code,
            String name,
            String description
    ) {
        this.code = normalizeCode(code);
        this.name = normalizeRequiredText(name);
        this.description = normalizeOptionalText(description);
        this.active = true;
    }

    public void update(
            String name,
            String description
    ) {
        this.name = normalizeRequiredText(name);
        this.description = normalizeOptionalText(description);
    }

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }

    private String normalizeCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException(
                    "Department code is required"
            );
        }

        String normalizedCode = code.trim().toUpperCase();

        if (normalizedCode.length() > 20) {
            throw new IllegalArgumentException(
                    "Department code cannot exceed 20 characters"
            );
        }

        if (!normalizedCode.matches("^[A-Z0-9_-]+$")) {
            throw new IllegalArgumentException(
                    "Department code can contain only letters, numbers, underscore and hyphen"
            );
        }

        return normalizedCode;
    }

    private String normalizeRequiredText(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Department name is required"
            );
        }

        String normalizedValue = value.trim();

        if (normalizedValue.length() > 150) {
            throw new IllegalArgumentException(
                    "Department name cannot exceed 150 characters"
            );
        }

        return normalizedValue;
    }

    private String normalizeOptionalText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String normalizedValue = value.trim();

        if (normalizedValue.length() > 500) {
            throw new IllegalArgumentException(
                    "Department description cannot exceed 500 characters"
            );
        }

        return normalizedValue;
    }
}
