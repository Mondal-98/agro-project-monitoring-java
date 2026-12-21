package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.OtpRequest;
import com.agro.projectmonitoring.dto.request.OtpVerifyRequest;
import com.agro.projectmonitoring.dto.response.LoginResponse;
import com.agro.projectmonitoring.dto.response.OtpRequestResponse;

public interface OtpService {

    OtpRequestResponse requestLoginOtp(
            OtpRequest request,
            String ipAddress,
            String userAgent
    );

    LoginResponse verifyLoginOtp(
            OtpVerifyRequest request
    );
}