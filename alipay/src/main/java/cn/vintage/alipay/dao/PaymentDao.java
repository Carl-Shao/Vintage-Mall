package cn.vintage.alipay.dao;

import cn.vintage.alipay.mapper.AlipayPaymentPoMapper;
import cn.vintage.alipay.model.bo.Payment;
import cn.vintage.alipay.model.po.AlipayPaymentPo;
import cn.vintage.alipay.model.po.AlipayPaymentPoExample;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;

import static cn.vintage.core.util.Common.cloneObj;

@Repository
public class PaymentDao {
    @Autowired
    private AlipayPaymentPoMapper alipayPaymentPoMapper;

    private Logger logger = LoggerFactory.getLogger(PaymentDao.class);

    public boolean insertPayment(Payment payment)
    {
        try
        {
            AlipayPaymentPo alipayPaymentPo= cloneObj(payment,AlipayPaymentPo.class);
            // 金额在 BO 中是 BigDecimal、PO 中是 Long，cloneObj 会静默丢弃，必须显式转换
            alipayPaymentPo.setTotalAmount(payment.getTotalAmount() == null ? null : payment.getTotalAmount().longValue());
            alipayPaymentPo.setBuyerPayAmount(payment.getBuyerPayAmount() == null ? null : payment.getBuyerPayAmount().longValue());
            alipayPaymentPo.setTradeStatus(payment.getTradeStatus().getCode().byteValue());
            alipayPaymentPoMapper.insertSelective(alipayPaymentPo);
            return true;
        }
        catch (Exception e)
        {
            logger.error(e.getMessage());
            return false;
        }
    }

    public Payment selectPaymentByOutTradeNo(String outTradeNo)
    {
        try
        {
            AlipayPaymentPoExample alipayPaymentPoExample = new AlipayPaymentPoExample();
            AlipayPaymentPoExample.Criteria criteria = alipayPaymentPoExample.createCriteria();
            criteria.andOutTradeNoEqualTo(outTradeNo);

            List<AlipayPaymentPo> alipayPaymentPoList= alipayPaymentPoMapper.selectByExample(alipayPaymentPoExample);
            //一个outTradeNo只可能对应一个AlipayPaymentPo
            if(alipayPaymentPoList.size()!=0)
            {
                var po = alipayPaymentPoList.get(0);
                Payment payment = cloneObj(po, Payment.class);
                payment.setTotalAmount(po.getTotalAmount() == null ? null : java.math.BigDecimal.valueOf(po.getTotalAmount()));
                payment.setBuyerPayAmount(po.getBuyerPayAmount() == null ? null : java.math.BigDecimal.valueOf(po.getBuyerPayAmount()));
                var status = po.getTradeStatus() == null
                        ? (po.getSendPayDate() == null ? Payment.TradeStatus.WAIT_BUYER_PAY : Payment.TradeStatus.TRADE_SUCCESS)
                        : Payment.TradeStatus.getStatusByCode(po.getTradeStatus().intValue());
                payment.setTradeStatus(status);
                return payment;
            }
            else{
                //找不到
                return null;
            }
        }
        catch (Exception e)
        {
            logger.error(e.getMessage());
            return null;
        }
    }

    public void updatePayment(Payment payment)
    {
        try{
            AlipayPaymentPo alipayPaymentPo= cloneObj(payment,AlipayPaymentPo.class);
            alipayPaymentPo.setTotalAmount(payment.getTotalAmount() == null ? null : payment.getTotalAmount().longValue());
            alipayPaymentPo.setBuyerPayAmount(payment.getBuyerPayAmount() == null ? null : payment.getBuyerPayAmount().longValue());
            alipayPaymentPo.setTradeStatus(payment.getTradeStatus().getCode().byteValue());
            alipayPaymentPoMapper.updateByPrimaryKeySelective(alipayPaymentPo);
        }
        catch (Exception e)
        {
            logger.error(e.getMessage());
        }
    }
}
