//School of Informatics Xiamen University, GPL-3.0 license

package cn.vintage.payment.controller;

import cn.vintage.core.aop.Audit;
import cn.vintage.core.aop.LoginUser;
import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.ReturnObject;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.payment.controller.vo.OrderPayVo;
import cn.vintage.payment.controller.vo.RefundVo;
import cn.vintage.payment.service.PaymentService;
import cn.vintage.payment.service.RefundService;
import cn.vintage.payment.service.dto.FullPayTransDto;
import cn.vintage.payment.service.dto.PayTransDto;
import cn.vintage.payment.service.dto.RefundTransDto;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 内部的接口 (供 prodorder 等服务 Feign 调用; C2C 精简版无分账与对账台账)
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/internal", produces = "application/json;charset=UTF-8")
public class InternalPaymentController {

    private static final Logger logger = LoggerFactory.getLogger(InternalPaymentController.class);

    private final PaymentService paymentService;
    private final RefundService refundService;

    @PostMapping("/payments")
    @Audit(departName = "users")
    public ReturnObject createPayment(@Validated @RequestBody OrderPayVo orderPayVo, @LoginUser UserDto user) {
        logger.debug("createPayment: orderPayVo = {}", orderPayVo);
        if (orderPayVo.getTimeEnd().isBefore(orderPayVo.getTimeBegin())) {
            throw new BusinessException(ReturnNo.FIELD_NOTVALID, "结束时间不能早于开始时间");
        }

        PayTransDto payTransDto = paymentService.createPayment(orderPayVo.getTimeBegin(),
                orderPayVo.getTimeEnd(),
                orderPayVo.getChannelId(), orderPayVo.getAmount(), user);
        return new ReturnObject(ReturnNo.CREATED, payTransDto);
    }

    @PostMapping("/payments/{id}/refunds")
    @Audit(departName = "users")
    public ReturnObject createRefund(@PathVariable Long id, @Validated @RequestBody(required = true) RefundVo vo, @LoginUser UserDto user) {
        logger.debug("createRefund: id = {}, vo = {}", id, vo);
        RefundTransDto refundTransDto = refundService.createRefund(id, vo.getAmount(), user);
        return new ReturnObject(ReturnNo.CREATED, refundTransDto);
    }

    @GetMapping("/refunds/{id}")
    @Audit(departName = "users")
    public ReturnObject findRefundById(@PathVariable Long id) {
        RefundTransDto refundDto = refundService.findRefundById(id);
        return new ReturnObject(refundDto);
    }

    @DeleteMapping("/refunds/{id}")
    @Audit(departName = "users")
    public ReturnObject cancelRefundById(@PathVariable Long id, @LoginUser UserDto user) {
        refundService.cancelRefundById(id, user);
        return new ReturnObject(ReturnNo.OK);
    }

    @GetMapping("/payments/{id}")
    @Audit(departName = "users")
    public ReturnObject getPayment(@PathVariable Long id) {
        FullPayTransDto fullPaymentDto = paymentService.findPayment(id);
        return new ReturnObject(ReturnNo.OK, fullPaymentDto);
    }

    @DeleteMapping("/payments/{id}")
    @Audit(departName = "users")
    public ReturnObject cancelPayment(@PathVariable Long id, @LoginUser UserDto user) {
        paymentService.cancelPayment(id, user);
        return new ReturnObject(ReturnNo.OK);
    }
}
