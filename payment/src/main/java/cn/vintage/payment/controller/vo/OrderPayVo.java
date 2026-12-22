//School of Informatics Xiamen University, GPL-3.0 license

package cn.vintage.payment.controller.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

import static cn.vintage.core.model.Constants.*;

/**
 * 支付的vo
 */
@Data
@NoArgsConstructor
public class OrderPayVo {

    @NotNull(message="开始时间不能为空")
    private LocalDateTime timeBegin = BEGIN_TIME;

    @NotNull(message="结束时间不能为空")
    private LocalDateTime timeEnd = END_TIME;

    @NotNull(message="支付渠道必填")
    private Long channelId;

    @Min(value = 0, message="付款金额需大于等于0")
    private Long amount;



}
