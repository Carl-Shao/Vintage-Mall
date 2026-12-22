//School of Informatics Xiamen University, GPL-3.0 license

package cn.vintage.payment.dao.bo;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.bo.OOMallObject;
import cn.vintage.payment.dao.ChannelDao;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 交易
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public class Transaction extends OOMallObject{

    /**
     * 内部交易号
     */
    @Setter
    @Getter
    protected String outNo;

    /**
     * 生成内部交易号。out_no 在库中为 NOT NULL UNIQUE，
     * Common.genSeqNum 只有秒级时间戳+2 位随机字符，突发量下会碰撞，故用 UUID。
     */
    protected static String genOutNo() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 渠道交易号
     */
    @Setter
    @Getter
    protected String transNo;

    /**
     * 金额
     */
    @Setter
    @Getter
    protected Long amount;

    /**
     * 交易时间
     */
    @Setter
    @Getter
    protected LocalDateTime successTime;

    /**
     * 状态
     */
    @Setter
    @Getter
    protected Byte status;

    @Setter
    @Getter
    protected Long channelId;

    /**
     * 交易所属的支付渠道
     */
    protected Channel channel;

    @Setter
    protected ChannelDao channelDao;


    public Channel getChannel() throws BusinessException {
        if (null == this.channel && null != this.channelDao) {
            this.channel = this.channelDao.findById(this.channelId);
        }
        return this.channel;
    }
}
