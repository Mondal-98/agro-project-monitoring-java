package com.agro.projectmonitoring.entity.master;

import com.agro.projectmonitoring.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Locale;
import java.util.UUID;

@Entity
@Table(name = "ordering_authorities")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderingAuthority extends BaseEntity {
    @Column(nullable = false, length = 20)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "created_by", nullable = false, updatable = false, length = 36)
    private UUID createdBy;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "updated_by", nullable = false, length = 36)
    private UUID updatedBy;

    public OrderingAuthority(String code, String name, String description, UUID actor) {
        createdBy = actor;
        update(code, name, description, actor);
    }

    public void update(String code, String name, String description, UUID actor) {
        this.code = code.strip().toUpperCase(Locale.ROOT);
        this.name = name.strip();
        this.description = description == null ? null : description.strip();
        updatedBy = actor;
    }

    public void changeStatus(boolean active, UUID actor) {
        this.active = active;
        updatedBy = actor;
    }
}
