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
                return cloneObj(alipayPaymentPoList.get(0),Payment.class);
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
            alipayPaymentPoMapper.updateByPrimaryKeySelective(alipayPaymentPo);
        }
        catch (Exception e)
        {
            logger.error(e.getMessage());
        }
    }
}
