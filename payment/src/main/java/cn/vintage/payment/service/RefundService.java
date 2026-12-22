package cn.vintage.payment.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.payment.dao.PayTransDao;
import cn.vintage.payment.dao.RefundTransDao;
import cn.vintage.payment.dao.bo.Channel;
import cn.vintage.payment.dao.bo.PayTrans;
import cn.vintage.payment.dao.bo.RefundTrans;
import cn.vintage.payment.service.channel.PayAdaptor;
import cn.vintage.payment.service.channel.PayAdaptorFactory;
import cn.vintage.payment.service.channel.dto.PostRefundAdaptorDto;
import cn.vintage.payment.service.dto.RefundTransDto;
import cn.vintage.payment.service.dto.SimpleChannelDto;
import cn.vintage.payment.service.dto.SimpleUserDto;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static cn.vintage.core.util.Common.clearFields;
import static cn.vintage.core.util.Common.cloneObj;

/**
 * 退款服务 (C2C 精简版: 无分账退回)
 */
@Service
@RequiredArgsConstructor
public class RefundService {

    private static final Logger logger = LoggerFactory.getLogger(RefundService.class);

    private final PayTransDao payTransDao;
    private final RefundTransDao refundTransDao;
    private final PayAdaptorFactory factory;

    private RefundTransDto getDto(RefundTrans refund) {
        RefundTransDto dto = cloneObj(refund, RefundTransDto.class);
        Channel channel = refund.getPayTrans() == null ? null : refund.getPayTrans().getChannel();
        if (null != channel) {
            dto.setChannel(cloneObj(channel, SimpleChannelDto.class));
        }
        dto.setCreator(new SimpleUserDto(refund.getCreatorId(), refund.getCreatorName()));
        dto.setModifier(new SimpleUserDto(refund.getModifierId(), refund.getModifierName()));
        return dto;
    }

    /**
     * 退款
     * @param paymentId 原支付交易id
     * @param amount    退款金额
     * @param user      当前登录用户
     * @return 退款交易
     */
    @Transactional
    public RefundTransDto createRefund(Long paymentId, Long amount, UserDto user) {
        PayTrans payTrans = this.payTransDao.findById(paymentId);
        logger.debug("createRefund: payTrans = {}", payTrans);
        Channel channel = payTrans.getChannel();
        RefundTrans newTrans = new RefundTrans(payTrans, amount);
        this.refundTransDao.save(newTrans, user);

        RefundTrans refundTrans;
        try {
            refundTrans = this.refundTransDao.findById(newTrans.getId());
        } catch (BusinessException e) {
            if (ReturnNo.RESOURCE_ID_NOTEXIST == e.getErrno()) {
                logger.error("createRefund: 回写退款对象失败。");
                throw new BusinessException(ReturnNo.INTERNAL_SERVER_ERR);
            } else {
                throw e;
            }
        }

        PayAdaptor payAdaptor = this.factory.createPayAdaptor(channel);

        // 内部交易号已在 RefundTrans 构造器中生成并落库（含 out_request_no 使用），不再回写为 id
        PostRefundAdaptorDto dto = payAdaptor.createRefund(newTrans);

        refundTrans.setTransNo(dto.getTransNo());
        refundTrans.setAmount(dto.getAmount());
        refundTrans.setSuccessTime(dto.getSuccessTime());
        refundTrans.setStatus(dto.getStatus());

        try {
            this.refundTransDao.saveById(refundTrans, null);
        } catch (BusinessException e) {
            if (ReturnNo.RESOURCE_ID_NOTEXIST == e.getErrno()) {
                logger.error("createRefund: 回写退款对象失败。");
                throw new BusinessException(ReturnNo.INTERNAL_SERVER_ERR);
            } else {
                throw e;
            }
        }
        return getDto(refundTrans);
    }

    /**
     * 根据id返回退款对象
     */
    @Transactional(readOnly = true)
    public RefundTransDto findRefundById(Long id) {
        RefundTrans refund = this.refundTransDao.findById(id);
        return getDto(refund);
    }

    /**
     * 支付宝退款异步通知：按退款单号（out_biz_no）定位退款流水并回写状态。
     * 无登录用户，修改人字段不更新。
     */
    public void updateRefundByNotify(String outNo, Byte status, String transNo, Long amount, java.time.LocalDateTime successTime) {
        if (outNo != null && outNo.startsWith("R-VM-")) return;
        RefundTrans refundTrans = this.refundTransDao.findByOutNo(outNo);

        clearFields(refundTrans, "id");
        refundTrans.setStatus(status);
        if (transNo != null) {
            refundTrans.setTransNo(transNo);
        }
        if (amount != null) {
            refundTrans.setAmount(amount);
        }
        if (successTime != null) {
            refundTrans.setSuccessTime(successTime);
        }

        this.refundTransDao.saveById(refundTrans, null);
    }

    /**
     * 取消退款
     */
    @Transactional
    public void cancelRefundById(Long id, UserDto user) {
        RefundTrans refund = this.refundTransDao.findById(id);
        if (!refund.allowStatus(RefundTrans.CANCEL)) {
            throw new BusinessException(ReturnNo.STATENOTALLOW, String.format(ReturnNo.STATENOTALLOW.getMessage(), refund.getStatusName()));
        }

        RefundTrans updateObj = new RefundTrans();
        updateObj.setId(id);
        updateObj.setStatus(RefundTrans.CANCEL);
        this.refundTransDao.saveById(updateObj, user);
    }
}
