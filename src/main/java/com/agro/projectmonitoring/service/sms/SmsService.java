package com.agro.projectmonitoring.service.sms;
public interface SmsService {

    void sendOtp(
            String mobileNumber,
            String otp
    );
}