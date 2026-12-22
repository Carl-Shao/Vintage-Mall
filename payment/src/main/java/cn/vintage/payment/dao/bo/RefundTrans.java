//School of Informatics Xiamen University, GPL-3.0 license
package cn.vintage.payment.dao.bo;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.payment.dao.PayTransDao;
import lombok.*;

import java.util.*;

/**
 * 退款交易
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public class RefundTrans extends Transaction{

    /**
     * 待退款
     */
    public static final Byte NEW = 0;
    /**
     * 已退款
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
     * 退款失败
     */
    public static final Byte FAIL = 4;
    /**
     * 退款取消
     */
    public static final Byte CANCEL = 5;

    public static final Map<Byte, String> STATUSNAMES = new HashMap(){
        {
            put(NEW, "待退款");
            put(SUCCESS, "已退款");
            put(CHECKED, "已对账");
            put(WRONG, "错账");
            put(FAIL, "退款失败");
            put(CANCEL, "退款取消");
        }
    };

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
     * 关联的支付交易
     */
    @ToString.Exclude
    private PayTrans payTrans;

    @Getter
    @Setter
    private Long payTransId;

    @Setter
    private PayTransDao payTransDao;


    public PayTrans getPayTrans(){
        if (null == this.payTrans && null != this.payTransDao){
            this.payTrans = this.payTransDao.findById(this.payTransId);
        }
        return this.payTrans;
    }

    public RefundTrans(PayTrans payTrans, Long amount) throws BusinessException{
        super();
        Set<Byte> admitStatue = new HashSet<>(){
            {
                add(PayTrans.SUCCESS);
                add(PayTrans.CHECKED);
            }
        };
        if (!admitStatue.contains(payTrans.getStatus())){
            throw new BusinessException(ReturnNo.STATENOTALLOW, String.format(ReturnNo.STATENOTALLOW.getMessage(),"支付对象", payTrans.getId(), payTrans.getStatusName()));
        }

        // 判断退款金额总和小于支付金额
        if (amount + payTrans.getRefundAmount() > payTrans.getAmount()){
            throw new BusinessException(ReturnNo.PAY_REFUND_MORE, String.format(ReturnNo.PAY_REFUND_MORE.getMessage(), payTrans.getId()));
        }


        // 退款单号必须在插入前生成（payment_refund_trans.out_no 为 NOT NULL UNIQUE），
        // 也是发给支付宝的 out_request_no，退款回调按此号定位退款流水
        this.outNo = genOutNo();
        this.amount = amount;
        this.channel = payTrans.getChannel();
        this.payTransId = payTrans.getId();
        this.status = RefundTrans.NEW;

        payTrans.setRefundTransList(null);
    }
}
