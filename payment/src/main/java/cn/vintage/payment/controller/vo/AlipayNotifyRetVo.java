package cn.vintage.payment.controller.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 与 alipay 模块的 NotifyReturnObject 对应的回调应答（code/message） */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AlipayNotifyRetVo {
    private String code;
    private String message;
}
