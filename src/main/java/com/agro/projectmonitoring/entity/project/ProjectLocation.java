package com.agro.projectmonitoring.entity.project;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

@Embeddable
public record ProjectLocation(
        @Size(max = 100) @Column(length = 100) String state,
        @Size(max = 100) @Column(length = 100) String district,
        @Size(max = 150) @Column(length = 150) String block,
        @Size(max = 150) @Column(length = 150) String municipality,
        @Size(max = 150) @Column(name = "panchayat_samity", length = 150) String panchayatSamity,
        @Size(max = 150) @Column(name = "gram_panchayat", length = 150) String gramPanchayat,
        @Size(max = 150) @Column(length = 150) String village,
        @Size(max = 255) @Column(name = "site_name") String siteName,
        @Pattern(regexp = "[0-9]{6}", message = "PIN code must contain six digits")
        @Column(name = "pin_code", length = 6) String pinCode,
        @DecimalMin("-90") @DecimalMax("90") @Digits(integer = 3, fraction = 7)
        @Column(precision = 10, scale = 7) BigDecimal latitude,
        @DecimalMin("-180") @DecimalMax("180") @Digits(integer = 3, fraction = 7)
        @Column(precision = 10, scale = 7) BigDecimal longitude,
        @Column(name = "is_primary", nullable = false) Boolean primary
) {
    public ProjectLocation {
        primary = Boolean.TRUE.equals(primary);
        state = clean(state);
        district = clean(district);
        block = clean(block);
        municipality = clean(municipality);
        panchayatSamity = clean(panchayatSamity);
        gramPanchayat = clean(gramPanchayat);
        village = clean(village);
        siteName = clean(siteName);
        pinCode = clean(pinCode);
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
