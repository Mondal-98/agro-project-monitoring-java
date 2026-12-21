package com.agro.projectmonitoring.service;
import com.agro.projectmonitoring.config.OtpProperties;
import com.agro.projectmonitoring.dto.request.OtpRequest;
import com.agro.projectmonitoring.dto.request.OtpVerifyRequest;
import com.agro.projectmonitoring.dto.response.LoginResponse;
import com.agro.projectmonitoring.dto.response.LoginUserResponse;
import com.agro.projectmonitoring.dto.response.OtpRequestResponse;

import com.agro.projectmonitoring.entity.OtpVerification;
import com.agro.projectmonitoring.entity.User;

import com.agro.projectmonitoring.enums.OtpPurpose;
import com.agro.projectmonitoring.enums.OtpStatus;
import com.agro.projectmonitoring.enums.UserStatus;
import com.agro.projectmonitoring.exception.OtpAuthenticationException;
import com.agro.projectmonitoring.exception.ResendCooldownException;
import com.agro.projectmonitoring.repository.OtpVerificationRepository;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.service.sms.SmsService;
import com.agro.projectmonitoring.util.MobileNumberUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OtpServiceImpl implements OtpService {

    private final UserRepository userRepository;

    private final OtpVerificationRepository
            otpVerificationRepository;

    private final OtpHashService otpHashService;

    private final OtpProperties otpProperties;

    private final JwtTokenService jwtTokenService;

    private final SmsService smsService;

    @Override
    @Transactional
    public OtpRequestResponse requestLoginOtp(
            OtpRequest request,
            String ipAddress,
            String userAgent
    ) {
        String mobileNumber =
                MobileNumberUtil.normalize(
                        request.mobileNumber()
                );

        Optional<User> optionalUser =
                userRepository.findByMobileNumberAndStatus(
                        mobileNumber,
                        UserStatus.ACTIVE
                );

        /*
         * Mobile registered না হলেও generic response।
         * এতে registered mobile enumeration কমবে।
         */
        if (optionalUser.isEmpty()) {
            return createGenericResponse();
        }

        User user = optionalUser.get();

        checkResendCooldown(user);

        expirePreviousActiveOtp(user);

        String staticOtp =
                otpProperties.staticValue();

        String otpHash =
                otpHashService.hash(
                        mobileNumber,
                        staticOtp
                );

        Instant now = Instant.now();

        Instant expiresAt =
                now.plus(
                        Duration.ofMinutes(
                                otpProperties.expiryMinutes()
                        )
                );

        Instant resendAvailableAt =
                now.plus(
                        Duration.ofSeconds(
                                otpProperties.resendSeconds()
                        )
                );

        OtpVerification otpVerification =
                new OtpVerification(
                        user,
                        otpHash,
                        OtpPurpose.LOGIN,
                        otpProperties.maxAttempts(),
                        expiresAt,
                        resendAvailableAt,
                        ipAddress,
                        userAgent
                );

        otpVerificationRepository.save(
                otpVerification
        );

        // Enable only after configuring MSG91 and replacing the static OTP.
        // smsService.sendOtp(mobileNumber, staticOtp);

        return createGenericResponse();
    }

    private void checkResendCooldown(User user) {
        Optional<OtpVerification> latestOtp =
                otpVerificationRepository
                        .findTopByUser_IdAndPurposeOrderByCreatedAtDesc(
                                user.getId(),
                                OtpPurpose.LOGIN
                        );

        if (latestOtp.isEmpty()) {
            return;
        }

        OtpVerification otp =
                latestOtp.get();

        Instant now = Instant.now();

        if (
                otp.getStatus() == OtpStatus.ACTIVE
                        && now.isBefore(
                        otp.getResendAvailableAt()
                )
        ) {
            long remainingSeconds =
                    Duration.between(
                            now,
                            otp.getResendAvailableAt()
                    ).toSeconds();

            throw new ResendCooldownException(
                    "Please wait "
                            + Math.max(remainingSeconds, 1)
                            + " seconds before requesting another OTP"
            );
        }
    }

    private void expirePreviousActiveOtp(User user) {
        otpVerificationRepository
                .findTopByUser_IdAndPurposeAndStatusOrderByCreatedAtDesc(
                        user.getId(),
                        OtpPurpose.LOGIN,
                        OtpStatus.ACTIVE
                )
                .ifPresent(otp -> {
                    otp.markExpired();

                    otpVerificationRepository.save(otp);
                });
    }

    private OtpRequestResponse createGenericResponse() {
        return new OtpRequestResponse(
                "If the mobile number is eligible, OTP has been generated",
                otpProperties.expiryMinutes() * 60,
                otpProperties.resendSeconds()
        );
    }

    @Override
    @Transactional(
            noRollbackFor = OtpAuthenticationException.class
    )
    public LoginResponse verifyLoginOtp(
            OtpVerifyRequest request
    ) {
        String mobileNumber =
                MobileNumberUtil.normalize(
                        request.mobileNumber()
                );

        User user = userRepository
                .findByMobileNumberAndStatus(
                        mobileNumber,
                        UserStatus.ACTIVE
                )
                .orElseThrow(
                        () -> new OtpAuthenticationException(
                                "Invalid mobile number or OTP"
                        )
                );

        OtpVerification otpVerification =
                otpVerificationRepository
                        .findTopByUser_IdAndPurposeAndStatusOrderByCreatedAtDesc(
                                user.getId(),
                                OtpPurpose.LOGIN,
                                OtpStatus.ACTIVE
                        )
                        .orElseThrow(
                                () -> new OtpAuthenticationException(
                                        "No active OTP was found"
                                )
                        );

        if (otpVerification.isExpired()) {
                otpVerification.markExpired();

                otpVerificationRepository.save(
                        otpVerification
                );

            throw new OtpAuthenticationException(
                    "OTP has expired. Please request a new OTP"
            );
        }

        if (!otpVerification.hasAttemptsRemaining()) {
            otpVerification.block();

            otpVerificationRepository.save(
                    otpVerification
            );

            throw new OtpAuthenticationException(
                    "OTP has been blocked"
            );
        }

        boolean otpMatches =
                otpHashService.matches(
                        mobileNumber,
                        request.otp(),
                        otpVerification.getOtpHash()
                );

        if (!otpMatches) {
            otpVerification.registerFailedAttempt();

            otpVerificationRepository.save(
                    otpVerification
            );

            if (!otpVerification.hasAttemptsRemaining()) {
                throw new OtpAuthenticationException(
                        "Maximum OTP attempts exceeded"
                );
            }

            int attemptsRemaining =
                    otpVerification.getMaxAttempts()
                            - otpVerification.getAttemptCount();

            throw new OtpAuthenticationException(
                    "Invalid OTP. "
                            + attemptsRemaining
                            + " attempts remaining"
            );
        }

        otpVerification.markVerified();

        user.markMobileVerified();
        user.updateLastLogin();

        otpVerificationRepository.save(
                otpVerification
        );

        userRepository.save(user);

        String accessToken =
                jwtTokenService.generateAccessToken(user);

        LoginUserResponse loginUser =
                new LoginUserResponse(
                        user.getId(),
                        user.getFullName(),
                        user.getMobileNumber(),
                        user.getEmployeeCode(),
                        user.getRole(),
                        user.getStatus(),

                        user.getDepartment() != null
                                ? user.getDepartment().getId()
                                : null,

                        user.getDepartment() != null
                                ? user.getDepartment().getCode()
                                : null,

                        user.getDepartment() != null
                                ? user.getDepartment().getName()
                                : null
                );

        return new LoginResponse(
                accessToken,
                "Bearer",
                jwtTokenService
                        .getAccessTokenExpiresInSeconds(),
                loginUser
        );
    }
}