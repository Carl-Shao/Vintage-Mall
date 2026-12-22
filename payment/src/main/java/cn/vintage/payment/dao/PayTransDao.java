//School of Informatics Xiamen University, GPL-3.0 license

package cn.vintage.payment.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.ReturnObject;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.payment.dao.bo.PayTrans;
import cn.vintage.payment.mapper.generator.PayTransPoMapper;
import cn.vintage.payment.mapper.generator.po.PayTransPo;
import cn.vintage.payment.mapper.generator.po.PayTransPoExample;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static cn.vintage.core.util.Common.*;

@Repository
public class PayTransDao {

    private static final Logger logger = LoggerFactory.getLogger(PayTransDao.class);

    private ChannelDao channelDao;

    private RefundTransDao refundTransDao;

    private PayTransPoMapper payTransPoMapper;

    @Autowired
    @Lazy
    public PayTransDao(ChannelDao channelDao, RefundTransDao refundTransDao, PayTransPoMapper payTransPoMapper) {
        this.channelDao = channelDao;
        this.refundTransDao = refundTransDao;
        this.payTransPoMapper = payTransPoMapper;
    }

    private PayTrans getBo(PayTransPo po) {
        PayTrans ret;
        ret = cloneObj(po, PayTrans.class);
        ret.setRefundTransDao(this.refundTransDao);
        ret.setChannelDao(this.channelDao);
        return ret;
    }

    public void save(PayTrans obj, UserDto user) throws RuntimeException{
        logger.debug("insertObj: obj = {}", obj);
        PayTransPo po = cloneObj(obj, PayTransPo.class);
        putUserFields(po, "creator", user);
        putGmtFields(po, "create");
        logger.debug("insertObj: po = {}", po);
        payTransPoMapper.insertSelective(po);
        obj.setId(po.getId());
        obj.setChannelDao(this.channelDao);
    }

    public void saveById(PayTrans obj, UserDto user) throws RuntimeException{
        PayTransPo po = cloneObj(obj, PayTransPo.class);
        if (null != user) {
            putUserFields(po, "modifier", user);
            putGmtFields(po, "Modified");
        }
        logger.debug("saveById: po = {}", po);
        int ret = payTransPoMapper.updateByPrimaryKeySelective(po);
        if (0 == ret){
            throw new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, String.format(ReturnNo.RESOURCE_ID_NOTEXIST.getMessage(), "支付交易",po.getId()));
        }
    }

    /**
     * 由id返回支付交易对象
     * @author Ming Qiu
     * <p>
     * date: 2022-11-06 23:31
     * @param id
     * @return
     * @throws RuntimeException
     * @throws BusinessException 无此对象
     */
    public PayTrans findById(Long id) throws RuntimeException{
        PayTrans ret = null;
        if (null != id) {
            PayTransPo po = payTransPoMapper.selectByPrimaryKey(id);
            if (null == po) {
                throw new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, String.format(ReturnNo.RESOURCE_ID_NOTEXIST.getMessage(), "支付交易", id));
            }
            ret = getBo(po);
        }
        return ret;
    }




    public PageInfo<PayTrans> retrieveByChannelId(Long channelId, String transNo, LocalDateTime beginTime, LocalDateTime endTime, Integer page, Integer pageSize) throws RuntimeException{
        List<PayTrans> ret = null;

        PayTransPoExample example = new PayTransPoExample();
        PayTransPoExample.Criteria criteria = example.createCriteria();
        criteria.andChannelIdEqualTo(channelId);
        if (null != transNo) {
            criteria.andTransNoEqualTo(transNo);
        }
        if (null != beginTime) {
            criteria.andTimeBeginGreaterThan(beginTime);
        }
        if (null != endTime) {
            criteria.andTimeExpireLessThan(endTime);
        }

        PageHelper.startPage(page, pageSize, false);
        List<PayTransPo> poList = payTransPoMapper.selectByExample(example);
        if (poList.size() > 0) {
            ret = poList.stream().map(po -> this.getBo(po)).collect(Collectors.toList());
        }else {
            throw new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, String.format(ReturnNo.RESOURCE_ID_NOTEXIST.getMessage(), "支付渠道" , channelId));
        }
        return new PageInfo<>(ret);
    }

    public PayTrans findByOutNo(String outNo){
        if (null != outNo) {
            PayTrans ret = null;
            PayTransPoExample example = new PayTransPoExample();
            PayTransPoExample.Criteria criteria = example.createCriteria();
            criteria.andOutNoEqualTo(outNo);
            List<PayTransPo> poList = this.payTransPoMapper.selectByExample(example);

            if(poList.isEmpty()) {
                throw new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, String.format(ReturnNo.RESOURCE_ID_NOTEXIST.getMessage(), "支付交易", Integer.parseInt((outNo))));
            }

            return getBo(poList.get(0));
        }
        else{
            throw new BusinessException(ReturnNo.PARAMETER_MISSED);
        }
    }

}
