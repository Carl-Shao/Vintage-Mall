package cn.vintage.payment.service.channel;

import cn.vintage.payment.dao.bo.Channel;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PayAdaptorFactoryTest {

    @Test
    void createPayAdaptorLooksUpBeanByName() {
        var context = mock(ApplicationContext.class);
        var adaptor = mock(PayAdaptor.class);
        var channel = new Channel();
        channel.setBeanName("aliPayChannel");
        when(context.getBean("aliPayChannel")).thenReturn(adaptor);
        var factory = new PayAdaptorFactory(context);

        assertSame(adaptor, factory.createPayAdaptor(channel));
        verify(context).getBean("aliPayChannel");
    }
}
