package com.agro.projectmonitoring.service;

public interface OtpHashService {

    String hash(
            String mobileNumber,
            String otp
    );

    boolean matches(
            String mobileNumber,
            String rawOtp,
            String storedHash
    );
}