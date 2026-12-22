package cn.vintage.alipay.dao;

import cn.vintage.alipay.mapper.AlipayRefundPoMapper;
import cn.vintage.alipay.model.bo.Refund;
import cn.vintage.alipay.model.po.AlipayRefundPo;
import cn.vintage.alipay.model.po.AlipayRefundPoExample;
import static cn.vintage.core.util.Common.cloneObj;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class RefundDao {
    @Autowired
    private AlipayRefundPoMapper alipayRefundPoMapper;

    private Logger logger = LoggerFactory.getLogger(RefundDao.class);

    public List<AlipayRefundPo> selectRefundByOutTradeNo(String outTradeNo)
    {
        try{
            AlipayRefundPoExample alipayRefundPoExample = new AlipayRefundPoExample();
            AlipayRefundPoExample.Criteria criteria = alipayRefundPoExample.createCriteria();
            criteria.andOutTradeNoEqualTo(outTradeNo);
            return alipayRefundPoMapper.selectByExample(alipayRefundPoExample);
        }
        catch (Exception e)
        {
            logger.error(e.getMessage());
            return null;
        }
    }

    public Refund selectRefundByOutRequestNo(String outRequestNo)
    {
        try{
            AlipayRefundPoExample alipayRefundPoExample = new AlipayRefundPoExample();
            AlipayRefundPoExample.Criteria criteria = alipayRefundPoExample.createCriteria();
            criteria.andOutRequestNoEqualTo(outRequestNo);
            List<AlipayRefundPo> alipayRefundPoList= alipayRefundPoMapper.selectByExample(alipayRefundPoExample);
            if(alipayRefundPoList.size()==0)
            {
                return null;
            }
            return cloneObj(alipayRefundPoList.get(0),Refund.class);
        }
        catch (Exception e)
        {
            logger.error(e.getMessage());
            return null;
        }
    }


    public void insertRefund(Refund refund)
    {
        try{
            AlipayRefundPo alipayRefundPo= cloneObj(refund,AlipayRefundPo.class);
            alipayRefundPoMapper.insertSelective(alipayRefundPo);
        }
        catch (Exception e)
        {
            logger.error(e.getMessage());
        }
    }
}
