package com.agro.projectmonitoring.entity;

import com.agro.projectmonitoring.enums.OtpPurpose;
import com.agro.projectmonitoring.enums.OtpStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Entity
@Table(name = "otp_verifications")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OtpVerification extends BaseEntity {

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "user_id",
            nullable = false
    )
    private User user;

    /*
     * এখানে original OTP রাখা হবে না।
     * HMAC-SHA256 hash রাখা হবে।
     */
    @Column(
            name = "otp_hash",
            nullable = false,
            length = 64
    )
    private String otpHash;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "purpose",
            nullable = false,
            length = 30
    )
    private OtpPurpose purpose;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 20
    )
    private OtpStatus status;

    @Column(
            name = "attempt_count",
            nullable = false
    )
    private int attemptCount;

    @Column(
            name = "max_attempts",
            nullable = false
    )
    private int maxAttempts;

    @Column(
            name = "expires_at",
            nullable = false
    )
    private Instant expiresAt;

    @Column(
            name = "resend_available_at",
            nullable = false
    )
    private Instant resendAvailableAt;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(
            name = "requested_ip",
            length = 45
    )
    private String requestedIp;

    @Column(
            name = "user_agent",
            length = 500
    )
    private String userAgent;

    public OtpVerification(
            User user,
            String otpHash,
            OtpPurpose purpose,
            int maxAttempts,
            Instant expiresAt,
            Instant resendAvailableAt,
            String requestedIp,
            String userAgent
    ) {
        if (user == null) {
            throw new IllegalArgumentException(
                    "User is required"
            );
        }

        if (otpHash == null || otpHash.isBlank()) {
            throw new IllegalArgumentException(
                    "OTP hash is required"
            );
        }

        if (purpose == null) {
            throw new IllegalArgumentException(
                    "OTP purpose is required"
            );
        }

        if (maxAttempts <= 0) {
            throw new IllegalArgumentException(
                    "OTP maximum attempts must be greater than zero"
            );
        }

        if (expiresAt == null) {
            throw new IllegalArgumentException(
                    "OTP expiry time is required"
            );
        }

        if (resendAvailableAt == null) {
            throw new IllegalArgumentException(
                    "OTP resend time is required"
            );
        }

        this.user = user;
        this.otpHash = otpHash;
        this.purpose = purpose;
        this.status = OtpStatus.ACTIVE;
        this.attemptCount = 0;
        this.maxAttempts = maxAttempts;
        this.expiresAt = expiresAt;
        this.resendAvailableAt = resendAvailableAt;
        this.requestedIp = normalize(requestedIp, 45);
        this.userAgent = normalize(userAgent, 500);
    }

    public boolean isExpired() {
        return !Instant.now().isBefore(expiresAt);
    }

    public boolean isActive() {
        return status == OtpStatus.ACTIVE;
    }

    public boolean isVerified() {
        return status == OtpStatus.VERIFIED;
    }

    public boolean hasAttemptsRemaining() {
        return attemptCount < maxAttempts;
    }

    public boolean canResend() {
        return !Instant.now().isBefore(
                resendAvailableAt
        );
    }

    public void registerFailedAttempt() {
        if (status != OtpStatus.ACTIVE) {
            throw new IllegalStateException(
                    "OTP is not active"
            );
        }

        this.attemptCount++;

        if (attemptCount >= maxAttempts) {
            this.status = OtpStatus.BLOCKED;
        }
    }

    public void markVerified() {
        if (status != OtpStatus.ACTIVE) {
            throw new IllegalStateException(
                    "OTP is not active"
            );
        }

        if (isExpired()) {
            this.status = OtpStatus.EXPIRED;

            throw new IllegalStateException(
                    "OTP has expired"
            );
        }

        this.status = OtpStatus.VERIFIED;
        this.verifiedAt = Instant.now();
    }

    public void markExpired() {
        if (status == OtpStatus.ACTIVE) {
            this.status = OtpStatus.EXPIRED;
        }
    }

    public void block() {
        if (status == OtpStatus.ACTIVE) {
            this.status = OtpStatus.BLOCKED;
        }
    }

    private String normalize(
            String value,
            int maxLength
    ) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String normalized = value.trim();

        if (normalized.length() > maxLength) {
            return normalized.substring(
                    0,
                    maxLength
            );
        }

        return normalized;
    }
}