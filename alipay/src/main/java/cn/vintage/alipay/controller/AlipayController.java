package cn.vintage.alipay.controller;

import cn.vintage.core.model.InternalReturnObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import cn.vintage.alipay.service.AlipayService;

/**
 * @author xucangbai
 * @date 2021/11/20
 */
@RestController
@RefreshScope
@RequestMapping(value = "/", produces = "application/json;charset=UTF-8")
public class AlipayController {

	@Autowired
	private AlipayService alipayService;
	@PostMapping("internal/alipay/gateway.do")
	public Object gatewayDo(@RequestParam(required = false) String app_id, @RequestParam(required = true) String method,
			@RequestParam(required = false) String format, @RequestParam(required = false) String charset,
			@RequestParam(required = false) String sign_type, @RequestParam(required = false) String sign,
			@RequestParam(required = false) String timestamp, @RequestParam(required = false) String notify_url,
			@RequestParam(required = true) String biz_content) {
		// payment 的 AliPayService 按 InternalReturnObject.data 反序列化，
		// 此前返回 WarpRetObject（alipay_trade_*_response 键）时 data 恒为 null
		Object data;
		switch (method) {
		case "alipay.trade.wap.pay":
		case "alipay.trade.app.pay": // payment 的 AliPayAdaptor 实际调用 app.pay，两者共用模拟下单逻辑
			data = alipayService.pay(biz_content);
			break;
		case "alipay.trade.query":
			data = alipayService.payQuery(biz_content);
			break;
		case "alipay.trade.close":
			data = alipayService.close(biz_content);
			break;
		case "alipay.trade.refund":
			data = alipayService.refund(biz_content);
			break;
		case "alipay.trade.fastpay.refund.query": // 统一收单交易退款查询
			data = alipayService.refundQuery(biz_content);
			break;
		case "alipay.trade.refund.query":
			data = alipayService.refundQuery(biz_content);
			break;
		case "alipay.data.dataservice.bill.downloadurl.query":
			data = alipayService.downloadUrlQuery();
			break;
		case "alipay.trade.royalty.relation.bind": // 分账关系绑定
			data = alipayService.royaltyRelationBind(app_id, biz_content);
			break;
		case "alipay.trade.royalty.relation.unbind": // 分账关系解除
			data = alipayService.royaltyRelationUnBind(app_id, biz_content);
			break;
		case "alipay.trade.royalty.relation.batchquery": // 分账关系查询
			data = alipayService.royaltyRelationQuery(app_id, biz_content);
			break;
		case "alipay.trade.order.settle": // 分账统一收单交易结算接口
			data = alipayService.settleOrder(app_id, biz_content);
			break;
		case "alipay.trade.order.settle.query": // 交易分账查询接口
			data = alipayService.querySettle(biz_content);
			break;
		default:
			data = null;
		}
		return new InternalReturnObject<>(data);
	}
}
