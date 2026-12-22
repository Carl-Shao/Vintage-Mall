//School of Informatics Xiamen University, GPL-3.0 license

package cn.vintage.payment.service.channel;

import cn.vintage.payment.dao.bo.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

@Service
public class PayAdaptorFactory {

    private static final Logger logger = LoggerFactory.getLogger(PayAdaptorFactory.class);

    private ApplicationContext context;

    @Autowired
    public PayAdaptorFactory(ApplicationContext context) {
        this.context = context;
    }

    /**
     * 返回用户的支付渠道服务
     * 简单工厂模式
     *
     * @param channel 支付渠道
     * @return
     * @author Ming Qiu
     * <p>
     * date: 2022-11-06 18:05
     */
    public PayAdaptor createPayAdaptor(Channel channel) {
        logger.debug("createPayAdaptor: channel = {}",channel);
        return (PayAdaptor) context.getBean(channel.getBeanName());
    }

}
