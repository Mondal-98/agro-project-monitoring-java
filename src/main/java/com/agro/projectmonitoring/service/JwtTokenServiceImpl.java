package com.agro.projectmonitoring.service;
import com.agro.projectmonitoring.config.JwtProperties;
import com.agro.projectmonitoring.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class JwtTokenServiceImpl
        implements JwtTokenService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;

    @Override
    public String generateAccessToken(User user) {
        Instant issuedAt = Instant.now();

        Instant expiresAt =
                issuedAt.plus(
                        jwtProperties.accessTokenMinutes(),
                        ChronoUnit.MINUTES
                );

        JwtClaimsSet.Builder claimsBuilder =
                JwtClaimsSet.builder()
                        .issuer(jwtProperties.issuer())
                        .issuedAt(issuedAt)
                        .expiresAt(expiresAt)

                        /*
                         * authentication.getName()
                         * পরে mobile number return করবে।
                         */
                        .subject(user.getMobileNumber())

                        .claim(
                                "userId",
                                user.getId().toString()
                        )

                        .claim(
                                "employeeCode",
                                user.getEmployeeCode()
                        )

                        /*
                         * Security role converter এই claim পড়বে।
                         */
                        .claim(
                                "roles",
                                List.of(
                                        user.getRole().name()
                                )
                        );

        if (user.getDepartment() != null) {
            claimsBuilder.claim(
                    "departmentId",
                    user.getDepartment()
                            .getId()
                            .toString()
            );

            claimsBuilder.claim(
                    "departmentCode",
                    user.getDepartment().getCode()
            );
        }

        JwtClaimsSet claims =
                claimsBuilder.build();

        JwsHeader header =
                JwsHeader
                        .with(MacAlgorithm.HS256)
                        .build();

        return jwtEncoder
                .encode(
                        JwtEncoderParameters.from(
                                header,
                                claims
                        )
                )
                .getTokenValue();
    }

    @Override
    public long getAccessTokenExpiresInSeconds() {
        return jwtProperties.accessTokenMinutes() * 60;
    }
}