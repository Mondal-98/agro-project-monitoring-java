package com.agro.projectmonitoring.service.sms;

import com.agro.projectmonitoring.config.Msg91Properties;
import com.agro.projectmonitoring.exception.SmsDeliveryException;
import com.agro.projectmonitoring.util.MobileNumberUtil;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class Msg91SmsService implements SmsService {

    private final RestClient client;
    private final Msg91Properties properties;

    public Msg91SmsService(@Qualifier("msg91Client") RestClient client,
                           Msg91Properties properties) {
        this.client = client;
        this.properties = properties;
    }

    @Override
    public void sendOtp(String mobileNumber, String otp) {
        if (!StringUtils.hasText(properties.authKey())
                || !StringUtils.hasText(properties.templateId())) {
            throw new SmsDeliveryException("MSG91 configuration is incomplete");
        }
        if (otp == null || !otp.matches("[0-9]{4,9}")) {
            throw new IllegalArgumentException("Invalid OTP format");
        }

        String mobile = "91" + MobileNumberUtil.normalize(mobileNumber);
        try {
            var response = client.post()
                    .uri("/api/v5/otp?template_id={template}&mobile={mobile}&otp={otp}&otp_length={length}",
                            properties.templateId(), mobile, otp, otp.length())
                    .header("authkey", properties.authKey())
                    .retrieve()
                    .toEntity(SendResponse.class);

            if (!response.getStatusCode().is2xxSuccessful()
                    || response.getBody() == null
                    || !"success".equals(response.getBody().type())) {
                throw new SmsDeliveryException("MSG91 did not accept the OTP request");
            }
        } catch (RestClientException | IllegalArgumentException ex) {
            // Provider errors can contain the request URL or sensitive response data.
            throw new SmsDeliveryException("MSG91 request failed");
        }
    }

    private record SendResponse(String type) {}
}
