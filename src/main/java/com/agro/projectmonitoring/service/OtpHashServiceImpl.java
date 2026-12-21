package com.agro.projectmonitoring.service;
import com.agro.projectmonitoring.config.OtpProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class OtpHashServiceImpl
        implements OtpHashService {

    private static final String HMAC_ALGORITHM =
            "HmacSHA256";

    private final OtpProperties otpProperties;

    @Override
    public String hash(
            String mobileNumber,
            String otp
    ) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);

            SecretKeySpec secretKey =
                    new SecretKeySpec(
                            otpProperties.hashSecret()
                                    .getBytes(
                                            StandardCharsets.UTF_8
                                    ),
                            HMAC_ALGORITHM
                    );

            mac.init(secretKey);

            String valueToHash =
                    mobileNumber + ":" + otp;

            byte[] hashBytes =
                    mac.doFinal(
                            valueToHash.getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );

            return HexFormat.of().formatHex(hashBytes);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to securely hash OTP",
                    exception
            );
        }
    }

    @Override
    public boolean matches(
            String mobileNumber,
            String rawOtp,
            String storedHash
    ) {
        if (
                rawOtp == null
                        || storedHash == null
        ) {
            return false;
        }

        String calculatedHash =
                hash(mobileNumber, rawOtp);

        return MessageDigest.isEqual(
                calculatedHash.getBytes(
                        StandardCharsets.UTF_8
                ),
                storedHash.getBytes(
                        StandardCharsets.UTF_8
                )
        );
    }
}