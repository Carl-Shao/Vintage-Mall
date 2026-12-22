//School of Informatics Xiamen University, GPL-3.0 license

package cn.vintage.payment.dao.bo;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.payment.dao.ChannelDao;
import cn.vintage.payment.dao.RefundTransDao;
import lombok.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.*;

import static cn.vintage.core.model.Constants.MAX_RETURN;

/**
 * 支付交易
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public class PayTrans extends Transaction{

    private static final Logger logger = LoggerFactory.getLogger(PayTrans.class);
    /**
     * 未支付
     */
    public static final Byte NEW = 0;
    /**
     * 已支付
     */
    public static final Byte SUCCESS = 1;
    /**
     * 已对账
     */
    public static final Byte CHECKED = 2;
    /**
     * 错账
     */
    public static final Byte WRONG = 3;
    /**
     * 支付失败
     */
    public static final Byte FAIL = 4;
    /**
     * 取消
     */
    public static final Byte CANCEL = 5;
    /**
     * 状态和名称的对应
     */
    public static final Map<Byte, String> STATUSNAMES = new HashMap(){
        {
            put(NEW, "待支付");
            put(SUCCESS, "已支付");
            put(CHECKED, "已对账");
            put(WRONG, "错账");
            put(FAIL, "支付失败");
            put(CANCEL, "取消");
        }
    };

    /**
     * 允许的状态迁移
     */
    private static final Map<Byte, Set<Byte>> toStatus = new HashMap<>(){
        {
            put(NEW, new HashSet<>(){
                {
                    add(FAIL);
                    add(CANCEL);
                    add(SUCCESS);
                }
            });
            put(SUCCESS, new HashSet<>(){
                {
                    add(CHECKED);
                    add(WRONG);
                }
            });
            put(CHECKED, new HashSet<>());
            put(WRONG, new HashSet<>(){
                {
                    add(CHECKED);
                }
            });
        }
    };

    /**
     * 是否允许状态迁移
     * @author Ming Qiu
     * <p>
     * date: 2022-11-13 0:25
     * @param status
     * @return
     */
    public boolean allowStatus(Byte status){
        boolean ret = false;

        if (null != status && null != this.status){
            Set<Byte> allowStatusSet = toStatus.get(this.status);
            if (null != allowStatusSet) {
                ret = allowStatusSet.contains(status);
            }
        }
        return ret;
    }

    /**
     * 获得当前状态名称
     * @author Ming Qiu
     * <p>
     * date: 2022-11-13 0:43
     * @return
     */
    public String getStatusName(){
        return STATUSNAMES.get(this.status);
    }

    /**
     * 付款用户id
     */
    @Setter
    @Getter
    private Long buyerId;

    /**
     * 交易结束时间
     */
    @Setter
    @Getter
    private LocalDateTime timeExpire;

    /**
     * 交易开始时间
     */
    @Setter
    @Getter
    private LocalDateTime timeBegin;

    @Setter
    private RefundTransDao refundTransDao;
    /**
     * 关联的退款交易
     */
    @ToString.Exclude
    @Setter
    private List<RefundTrans> refundTransList;

    public List<RefundTrans> getRefundTransList() throws BusinessException {
        if (null == this.refundTransList && null != this.refundTransDao){
            this.refundTransList = this.refundTransDao.retrieveByPayTransId(this.id, 1, MAX_RETURN).getList();
        }
        return this.refundTransList;
    }

    /**
     * 已经退回和正在处理中的退款总额
     * @author Ming Qiu
     * <p>
     * date: 2022-11-15 15:25
     * @return
     */
    public Long getRefundAmount(){
        return this.getRefundTransList().stream()
            .filter(trans -> RefundTrans.CANCEL != trans.getStatus() || RefundTrans.FAIL == trans.getStatus())
            .map(RefundTrans::getAmount)
            .reduce((x,y)->x + y).orElse(0L);
    }
    /**
     * 创建支付交易
     * @author Ming Qiu
     * <p>
     * date: 2022-11-14 6:43
     * @param channel 支付渠道
     * @param buyerId 付款用户id
     * @param timeExpire 过期时间，单位秒
     * @param amount
     */
    public PayTrans(LocalDateTime timeBegin, LocalDateTime timeExpire,  Long buyerId,  Long amount, Channel channel) {
        // 内部交易号必须在插入前生成（payment_pay_trans.out_no 为 NOT NULL UNIQUE），
        // 支付宝下单的 out_trade_no 与回调的 findByOutNo 都依赖该值
        this.outNo = genOutNo();
        this.buyerId = buyerId;
        this.timeExpire = timeExpire;
        this.channelId = channel.getId();
        this.channel = channel;
        this.amount = amount;
        this.timeBegin = timeBegin;
    }
}
