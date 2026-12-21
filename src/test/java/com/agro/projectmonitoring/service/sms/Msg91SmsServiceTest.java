package com.agro.projectmonitoring.service.sms;

import com.agro.projectmonitoring.config.Msg91Properties;
import com.agro.projectmonitoring.exception.SmsDeliveryException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class Msg91SmsServiceTest {

    private final RestClient.Builder builder = RestClient.builder()
            .baseUrl("https://control.msg91.com");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final Msg91SmsService service = new Msg91SmsService(builder.build(),
            new Msg91Properties("test-only", "template"));

    @Test
    void sendsApplicationCodeWithSingleCountryPrefix() {
        server.expect(method(HttpMethod.POST))
                .andExpect(requestTo("https://control.msg91.com/api/v5/otp"
                        + "?template_id=template&mobile=919000000000&otp=012345&otp_length=6"))
                .andExpect(header("authkey", "test-only"))
                .andRespond(withSuccess("""
                        {"type":"success","request_id":"sample"}
                        """, MediaType.APPLICATION_JSON));
        service.sendOtp("+91 9000000000", "012345");
        server.verify();
    }

    @Test
    void missingConfigurationFailsOnlyOnSend() {
        var unconfigured = new Msg91SmsService(builder.build(), new Msg91Properties("", ""));
        assertThrows(SmsDeliveryException.class,
                () -> unconfigured.sendOtp("9000000000", "012345"));
        server.verify();
    }

    @Test
    void rejectsProviderErrorEvenWithHttpSuccess() {
        server.expect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"type\":\"error\"}", MediaType.APPLICATION_JSON));
        assertThrows(SmsDeliveryException.class, () -> service.sendOtp("9000000000", "012345"));
        server.verify();
    }

    @Test
    void hidesHttpFailureDetails() {
        server.expect(method(HttpMethod.POST)).andRespond(withServerError().body("private data"));
        assertSanitizedFailure();
    }

    @Test
    void hidesTimeoutDetails() {
        server.expect(method(HttpMethod.POST)).andRespond(withException(new SocketTimeoutException()));
        assertSanitizedFailure();
    }

    private void assertSanitizedFailure() {
        var error = assertThrows(SmsDeliveryException.class,
                () -> service.sendOtp("9000000000", "012345"));
        assertEquals("MSG91 request failed", error.getMessage());
        assertNull(error.getCause());
        server.verify();
    }
}
