//School of Informatics Xiamen University, GPL-3.0 license

package cn.vintage.payment.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.PageDto;
import cn.vintage.core.model.dto.StatusDto;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.core.model.ReturnObject;
import cn.vintage.payment.dao.ChannelDao;
import cn.vintage.payment.dao.PayTransDao;
import cn.vintage.payment.dao.RefundTransDao;
import cn.vintage.payment.dao.bo.Channel;
import cn.vintage.payment.dao.bo.PayTrans;
import cn.vintage.payment.dao.bo.RefundTrans;
import cn.vintage.payment.service.channel.PayAdaptor;
import cn.vintage.payment.service.channel.PayAdaptorFactory;
import cn.vintage.payment.service.channel.dto.PostPayTransAdaptorDto;
import cn.vintage.payment.service.dto.FullPayTransDto;
import cn.vintage.payment.service.dto.PayNotifyDto;
import cn.vintage.payment.service.dto.PayTransDto;
import cn.vintage.payment.service.dto.SimpleRefundDto;
import com.github.pagehelper.PageInfo;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static cn.vintage.core.util.Common.clearFields;
import static cn.vintage.core.util.Common.cloneObj;
import static cn.vintage.core.util.Common.createPageObj;

/**
 * 支付服务 (C2C 精简版: 无店铺渠道签约、无分账、无台账; 支付直接关联平台支付渠道)
 */
@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final Logger logger = LoggerFactory.getLogger(PaymentService.class);

    private final ChannelDao channelDao;
    private final PayTransDao payTransDao;
    private final RefundTransDao refundTransDao;
    private final PayAdaptorFactory factory;

    /**
     * 创建一个支付交易
     *
     * @param channelId 支付渠道Id
     * @param amount    支付金额
     * @param user      当前登录用户
     * @return 支付交易对象
     */
    @Transactional
    public PayTransDto createPayment(LocalDateTime timeBegin, LocalDateTime timeExpire, Long channelId, Long amount, UserDto user) throws BusinessException {
        Channel channel = this.channelDao.findById(channelId);
        logger.debug("createPayment: channel = {}", channel);
        if (Channel.INVALID == channel.getStatus()) {
            throw new BusinessException(ReturnNo.PAY_CHANNEL_INVALID, String.format(ReturnNo.PAY_CHANNEL_INVALID.getMessage(), channel.getName()));
        }

        PayTrans newObj = new PayTrans(timeBegin, timeExpire, user.getId(), amount, channel);
        payTransDao.save(newObj, user);
        newObj = payTransDao.findById(newObj.getId());

        PayAdaptor payChannel = this.factory.createPayAdaptor(channel);
        logger.debug("createPayment: payChannel = {}, newObj = {}", payChannel, newObj);

        PostPayTransAdaptorDto adaptorDto = payChannel.createPayment(newObj);

        PayTransDto dto = cloneObj(newObj, PayTransDto.class);
        logger.debug("createPayment: dto = {}", dto);
        return dto;
    }

    /**
     * 查询支付的所有退款单
     */
    @Transactional(readOnly = true)
    public PageDto<SimpleRefundDto> retrieveRefunds(Long id, Integer page, Integer pageSize) {
        PageInfo<RefundTrans> refundList = this.refundTransDao.retrieveByPayTransId(id, page, pageSize);
        return createPageObj(refundList, SimpleRefundDto.class);
    }

    @Transactional(readOnly = true)
    public PageDto<FullPayTransDto> retrievePayments(Long channelId, String transNo, LocalDateTime beginTime, LocalDateTime endTime, Integer page, Integer pageSize) {
        try {
            this.channelDao.findById(channelId);
        } catch (BusinessException e) {
            if (e.getErrno() == ReturnNo.RESOURCE_ID_NOTEXIST) {
                return new PageDto<>(new ArrayList<>(), 0, 0);
            } else {
                throw e;
            }
        }
        PageInfo<PayTrans> payTransPageInfo = this.payTransDao.retrieveByChannelId(channelId, transNo, beginTime, endTime, page, pageSize);
        return createPageObj(payTransPageInfo, FullPayTransDto.class);
    }

    @Transactional
    public ReturnObject updatePaymentByNotify(PayNotifyDto payNotifyDto, UserDto user) {
        // 单品订单统一通过渠道查单核实支付结果。
        if (payNotifyDto.getOutTradeNo() != null && payNotifyDto.getOutTradeNo().startsWith("VM-")) return new ReturnObject(ReturnNo.OK);
        if (PayTrans.NEW.equals(payNotifyDto.getStatus())) {
            return new ReturnObject(ReturnNo.OK);
        }

        PayTrans payTrans = this.payTransDao.findByOutNo(payNotifyDto.getOutTradeNo());

        clearFields(payTrans, "id");
        payTrans.setStatus(payNotifyDto.getStatus());
        payTrans.setAmount(payNotifyDto.getAmount());
        payTrans.setSuccessTime(payNotifyDto.getSuccessTime());

        this.payTransDao.saveById(payTrans, user);

        return new ReturnObject(ReturnNo.OK);
    }

    public ReturnObject retrievePaymentStates() {
        List<StatusDto> statusDtos = PayTrans.STATUSNAMES.keySet().stream().map(key -> new StatusDto(key, PayTrans.STATUSNAMES.get(key))).collect(Collectors.toList());
        return new ReturnObject(statusDtos);
    }

    @Transactional(readOnly = true)
    public FullPayTransDto findPayment(Long id) {
        PayTrans payTrans = this.payTransDao.findById(id);
        return cloneObj(payTrans, FullPayTransDto.class);
    }

    @Transactional
    public void cancelPayment(Long id, UserDto user) {
        PayTrans payTrans = this.payTransDao.findById(id);
        if (!payTrans.allowStatus(PayTrans.CANCEL)) {
            throw new BusinessException(ReturnNo.STATENOTALLOW, String.format(ReturnNo.STATENOTALLOW.getMessage(), "支付交易", id, payTrans.getStatusName()));
        }
        PayAdaptor payAdaptor = this.factory.createPayAdaptor(payTrans.getChannel());
        payAdaptor.cancelOrder(payTrans);
        payTrans.setStatus(PayTrans.CANCEL);
        this.payTransDao.saveById(payTrans, user);
    }
}
