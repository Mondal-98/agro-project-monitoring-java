package com.agro.projectmonitoring.entity;
import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.enums.UserStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Getter
@Entity
@Table(
        name = "users",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_users_mobile_number",
                        columnNames = "mobile_number"
                ),
                @UniqueConstraint(
                        name = "uk_users_employee_code",
                        columnNames = "employee_code"
                )
        }
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseEntity {

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(
            name = "mobile_number",
            nullable = false,
            length = 10
    )
    private String mobileNumber;

    @Column(
            name = "employee_code",
            nullable = false,
            length = 50
    )
    private String employeeCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private UserStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "department_id",
            referencedColumnName = "id"
    )
    private Department department;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "created_by_user_id", length = 36)
    private UUID createdByUserId;
    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "mobile_verified", nullable = false)
    private boolean mobileVerified;

    public User(
            String fullName,
            String mobileNumber,
            String employeeCode,
            Role role,
            Department department,
            UUID createdByUserId
    ) {
        this.fullName = fullName;
        this.mobileNumber = mobileNumber;
        this.employeeCode = employeeCode;
        this.role = role;
        this.department = department;
        this.createdByUserId = createdByUserId;

        this.status = UserStatus.ACTIVE;
        this.failedLoginAttempts = 0;
        this.mobileVerified = false;
    }

    /*
     * Initial CMD and  Developer Admin making  factory method.
     */
    public static User createBootstrapUser(
            String fullName,
            String mobileNumber,
            String employeeCode,
            Role role
    ) {
        if (role != Role.CMD && role != Role.DEVELOPER_ADMIN) {
            throw new IllegalArgumentException(
                    "Bootstrap user must be CMD or DEVELOPER_ADMIN"
            );
        }

        return new User(
                fullName,
                mobileNumber,
                employeeCode,
                role,
                null,
                null
        );
    }

    public void updateProfile(
            String fullName,
            String employeeCode,
            Department department
    ) {
        this.fullName = fullName;
        this.employeeCode = employeeCode;
        this.department = department;
    }

    public void activate() {
        this.status = UserStatus.ACTIVE;
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
    }

    public void deactivate() {
        this.status = UserStatus.INACTIVE;
    }

    public void lock(Instant lockedUntil) {
        this.status = UserStatus.LOCKED;
        this.lockedUntil = lockedUntil;
    }

    public void unlock() {
        this.status = UserStatus.ACTIVE;
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
    }

    public void increaseFailedLoginAttempt() {
        this.failedLoginAttempts++;
    }

    public void resetFailedLoginAttempts() {
        this.failedLoginAttempts = 0;
    }

    public void markMobileVerified() {
        this.mobileVerified = true;
    }

    public void updateLastLogin() {
        this.lastLoginAt = Instant.now();
    }

    public boolean isActive() {
        return this.status == UserStatus.ACTIVE;
    }

    public boolean isLocked() {
        if (this.status != UserStatus.LOCKED) {
            return false;
        }

        if (this.lockedUntil == null) {
            return true;
        }

        return this.lockedUntil.isAfter(Instant.now());
    }
}