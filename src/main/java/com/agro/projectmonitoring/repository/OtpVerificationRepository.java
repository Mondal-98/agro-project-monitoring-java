package com.agro.projectmonitoring.repository;

import com.agro.projectmonitoring.entity.OtpVerification;
import com.agro.projectmonitoring.enums.OtpPurpose;
import com.agro.projectmonitoring.enums.OtpStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface OtpVerificationRepository
        extends JpaRepository<OtpVerification, UUID> {

    Optional<OtpVerification>
    findTopByUser_IdAndPurposeOrderByCreatedAtDesc(
            UUID userId,
            OtpPurpose purpose
    );

//    Optional<OtpVerification>
//    findTopByUser_IdAndPurposeAndStatusOrderByCreatedAtDesc(
//            UUID userId,
//            OtpPurpose purpose,
//            OtpStatus status
//    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT otp
            FROM OtpVerification otp
            WHERE otp.id = :otpId
            """)
    Optional<OtpVerification> findByIdForUpdate(
            @Param("otpId") UUID otpId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<OtpVerification>
    findTopByUser_IdAndPurposeAndStatusOrderByCreatedAtDesc(
            UUID userId,
            OtpPurpose purpose,
            OtpStatus status
    );
}