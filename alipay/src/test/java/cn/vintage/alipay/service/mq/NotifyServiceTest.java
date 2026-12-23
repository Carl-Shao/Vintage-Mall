package cn.vintage.alipay.service.mq;

import cn.vintage.alipay.microservice.PaymentFeightService;
import cn.vintage.alipay.model.bo.NotifyBody;
import cn.vintage.alipay.util.NotifyReturnObject;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.mockito.Mockito.*;

class NotifyServiceTest {

    @Test
    void mqMessageIsForwardedToPaymentService() {
        var feign = mock(PaymentFeightService.class);
        when(feign.notify(any())).thenReturn(new NotifyReturnObject("success", "成功"));
        var service = new NotifyService();
        ReflectionTestUtils.setField(service, "paymentFeightService", feign);

        var body = new NotifyBody(LocalDateTime.now(), "OT1", "TRADE_SUCCESS", null);
        service.onMessage(body);

        verify(feign).notify(body);
    }
}
