package cn.vintage.alipay.service;

import static cn.vintage.core.util.Common.cloneObj;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import jakarta.annotation.Resource;

import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import cn.vintage.alipay.dao.PaymentDao;
import cn.vintage.alipay.dao.RefundDao;
import cn.vintage.alipay.mapper.AlipayPaymentPoMapper;
import cn.vintage.alipay.mapper.RoyaltyRelationMapper;
import cn.vintage.alipay.mapper.RoyaltySettleMapper;
import cn.vintage.alipay.microservice.PaymentFeightService;
import cn.vintage.alipay.model.bo.NotifyBody;
import cn.vintage.alipay.model.bo.Payment;
import cn.vintage.alipay.model.bo.Refund;
import cn.vintage.alipay.model.po.AlipayPaymentPo;
import cn.vintage.alipay.model.po.AlipayRefundPo;
import cn.vintage.alipay.model.vo.CloseRetVo;
import cn.vintage.alipay.model.vo.CloseVo;
import cn.vintage.alipay.model.vo.DownloadUrlQueryRetVo;
import cn.vintage.alipay.model.vo.PayQueryRetVo;
import cn.vintage.alipay.model.vo.PayQueryVo;
import cn.vintage.alipay.model.vo.PayRetVo;
import cn.vintage.alipay.model.vo.PayVo;
import cn.vintage.alipay.model.vo.RefundQueryRetVo;
import cn.vintage.alipay.model.vo.RefundQueryVo;
import cn.vintage.alipay.model.vo.RefundRetVo;
import cn.vintage.alipay.model.vo.RefundVo;
import cn.vintage.alipay.model.vo.RoyaltyRelationQueryRetVo;
import cn.vintage.alipay.model.vo.RoyaltyRelationRetVo;
import cn.vintage.alipay.model.vo.RoyaltyRelationSettleRetVo;
import cn.vintage.alipay.model.vo.RoyaltyRelationUnBindRetVo;
import cn.vintage.alipay.model.vo.RoyaltyRelationVo;
import cn.vintage.alipay.model.vo.RoyaltySettleQueryDetailRetVo;
import cn.vintage.alipay.model.vo.RoyaltySettleQueryRetVo;
import cn.vintage.alipay.model.vo.RoyaltySettleVo;
import cn.vintage.alipay.util.AlipayReturnNo;
import cn.vintage.alipay.util.GetJsonInstance;

/**
 * @author xucangbai
 * @date 2021/11/20
 */
@Service
public class AlipayService {

	private Logger logger = LoggerFactory.getLogger(AlipayService.class);

	@Resource
	PaymentFeightService paymentFeightService;

	@Value("${oomall.alipay.downloadurl}")
	private String bill_download_url;

	@Autowired
	private PaymentDao paymentDao;

	@Autowired
	private RefundDao refundDao;

	@Autowired
	private RoyaltyRelationMapper relationMapper;

	@Autowired
	private AlipayPaymentPoMapper paymentMapper;

	@Autowired
	private RoyaltySettleMapper settleMapper;

	@Autowired
	private RocketMQTemplate rocketMQTemplate;

	private void paySuccess(Payment payment) {
		payment.setSendPayDate(LocalDateTime.now());
		payment.setTradeStatus(Payment.TradeStatus.TRADE_SUCCESS);
		// 默认插入成功，因为支付宝没有服务器错误的状态码
		paymentDao.insertPayment(payment);
	}

	private void payFailed(Payment payment) {
		payment.setTradeStatus(Payment.TradeStatus.WAIT_BUYER_PAY);
		// 默认插入成功，因为支付宝没有服务器错误的状态码
		paymentDao.insertPayment(payment);
	}

	@Transactional(rollbackFor = Exception.class)
	public PayRetVo pay(String biz_content) {
		PayVo payVo = (PayVo) GetJsonInstance.getInstance(biz_content, PayVo.class);
		Payment payment = cloneObj(payVo, Payment.class);
		Payment existingPayment = paymentDao.selectPaymentByOutTradeNo(payment.getOutTradeNo());
		// 如果此订单号已经存在，不能再下单
		if (existingPayment != null) {
			// 两种错误码
			// 交易已经关闭
			if (existingPayment.getTradeStatus().equals(Payment.TradeStatus.TRADE_CLOSED)) {
				return new PayRetVo(AlipayReturnNo.TRADE_HAS_CLOSE);
			}
			// 确认该笔交易信息是否为当前买家的(是否已经存在该订单号对应的Payment)，如果是则认为交易付款成功，不能再支付
			else if (existingPayment.getTradeStatus().equals(Payment.TradeStatus.TRADE_SUCCESS)
					|| existingPayment.getTradeStatus().equals(Payment.TradeStatus.WAIT_BUYER_PAY)) {
				return new PayRetVo(AlipayReturnNo.TRADE_HAS_SUCCESS);
			}
		}
		Random r = new Random();
		// 生成随机数，4种情况
		Integer integer = r.nextInt(4);
		switch (integer) {
		// 支付成功回调
		case 0:
			// 随机产生支付金额
			payment.setBuyerPayAmount(payment.getOutTradeNo().startsWith("VM-") ? payment.getTotalAmount() : payment.getTotalAmount().subtract(new BigDecimal(r.nextInt(2))));
			paySuccess(payment);
			NotifyBody notifyBody1 = new NotifyBody(LocalDateTime.now(), payment.getOutTradeNo(), "TRADE_SUCCESS",
					null);
			notifyBody1.setBuyer_pay_amount(payment.getBuyerPayAmount());
			notifyBody1.setTotal_amount(payment.getTotalAmount());
			notifyBody1.setGmt_payment(LocalDateTime.now());
			rocketMQTemplate.sendOneWay("alipay-notify-topic", MessageBuilder.withPayload(notifyBody1).build());
			break;
		// 支付成功不回调
		case 1:
			// 随机产生支付金额
			payment.setBuyerPayAmount(payment.getOutTradeNo().startsWith("VM-") ? payment.getTotalAmount() : payment.getTotalAmount().subtract(new BigDecimal(r.nextInt(2))));
			paySuccess(payment);
			break;
		// 支付失败回调
		case 2:
			payFailed(payment);
			NotifyBody notifyBody2 = new NotifyBody(LocalDateTime.now(), payment.getOutTradeNo(), "WAIT_BUYER_PAY",
					null);
//                paymentFeightService.notify(notifyBody2);
			rocketMQTemplate.sendOneWay("alipay-notify-topic", MessageBuilder.withPayload(notifyBody2).build());
			break;
		// 支付失败不回调
		case 3:
			payFailed(payment);
			break;
		default:
			break;
		}
		PayRetVo payRetVo = cloneObj(payment, PayRetVo.class);
		payRetVo.setDefault();
		return payRetVo;
	}

	@Transactional(readOnly = true, rollbackFor = Exception.class)
	public PayQueryRetVo payQuery(String biz_content) {
		PayQueryVo payQueryVo = (PayQueryVo) GetJsonInstance.getInstance(biz_content, PayQueryVo.class);
		Payment payment = paymentDao.selectPaymentByOutTradeNo(payQueryVo.getOutTradeNo());
		// 如果查询的交易号存在
		if (payment != null) {
			PayQueryRetVo payQueryRetVo = cloneObj(payment, PayQueryRetVo.class);
			payQueryRetVo.setTotalAmount(payment.getTotalAmount().longValueExact());
			payQueryRetVo.setTradeStatus(payment.getTradeStatus().getDescription());
			payQueryRetVo.setDefault();
			return payQueryRetVo;
		} else {
			// 该交易不存在
			return new PayQueryRetVo(AlipayReturnNo.TRADE_NOT_EXIST);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public CloseRetVo close(String biz_content) {
		CloseVo closeVo = (CloseVo) GetJsonInstance.getInstance(biz_content, CloseVo.class);
		// 查询此交易号是否可关单
		Payment payment = paymentDao.selectPaymentByOutTradeNo(closeVo.getOutTradeNo());
		if (payment == null) {
			return new CloseRetVo(AlipayReturnNo.TRADE_NOT_EXIST);
		} else {
			if (!payment.getTradeStatus().equals(Payment.TradeStatus.WAIT_BUYER_PAY)) {
				// 非待支付状态下不支持关单
				return new CloseRetVo(AlipayReturnNo.REASON_TRADE_STATUS_INVALID);
			}
			// 状态为待支付,可以关
			else {
				payment.setTradeStatus(Payment.TradeStatus.TRADE_CLOSED);
				// 关单
				paymentDao.updatePayment(payment);

				CloseRetVo closeRetVo = cloneObj(closeVo, CloseRetVo.class);
				closeRetVo.setDefault();
				return closeRetVo;
			}
		}
	}

	private void refundSuccess(Refund refund) {
		refund.setGmtRefundPay(LocalDateTime.now());
		refund.setRefundStatus(Refund.RefundStatus.REFUND_SUCCESS);
		// 默认插入成功，因为支付宝没有服务器错误的状态码
		refundDao.insertRefund(refund);
	}

	private void refundFailed(Refund refund) {
		refund.setGmtRefundPay(null);
		// 默认插入成功，因为支付宝没有服务器错误的状态码
		refundDao.insertRefund(refund);
	}

	@Transactional(rollbackFor = Exception.class)
	public RefundRetVo refund(String biz_content) {
		RefundVo refundVo = (RefundVo) GetJsonInstance.getInstance(biz_content, RefundVo.class);
		Refund refund = cloneObj(refundVo, Refund.class);
		refund.setRefundAmount(BigDecimal.valueOf(refundVo.getRefundAmount()));

		// 此订单号是否存在
		Payment payment = paymentDao.selectPaymentByOutTradeNo(refund.getOutTradeNo());
		if (payment == null) {
			return new RefundRetVo(AlipayReturnNo.TRADE_NOT_EXIST);
		}
		// 设置订单总额
		refund.setTotalAmount(payment.getTotalAmount());

		// 找出此单号对应的所有退款单,计算总额
		BigDecimal totalRefund = new BigDecimal(0);
		List<AlipayRefundPo> alipayRefundPoList = refundDao.selectRefundByOutTradeNo(payment.getOutTradeNo());
		for (AlipayRefundPo alipayRefundPo : alipayRefundPoList) {
			totalRefund = totalRefund.add(alipayRefundPo.getRefundAmount());
		}
		// 加上此次的额度
		totalRefund = totalRefund.add(refund.getRefundAmount());
		// 退款金额超限
		if (totalRefund.compareTo(payment.getBuyerPayAmount()) > 0) {
			return new RefundRetVo(AlipayReturnNo.REFUND_AMT_NOT_EQUAL_TOTAL);
		}
		// 当前交易成功可以退款
		else if (payment.getTradeStatus().equals(Payment.TradeStatus.TRADE_SUCCESS)) {
			Random r = new Random();
			// 生成随机数，2种情况
			Integer integer = r.nextInt(4);
			switch (integer) {
			// 成功不回调
			case 0:
				refundSuccess(refund);
				break;
			// 成功回调
			case 1:
				refundSuccess(refund);
				NotifyBody notifyBody1 = new NotifyBody(LocalDateTime.now(), payment.getOutTradeNo(), "TRADE_SUCCESS",
						refund.getOutRequestNo());
				notifyBody1.setBuyer_pay_amount(payment.getBuyerPayAmount());
				notifyBody1.setTotal_amount(payment.getTotalAmount());
				notifyBody1.setGmt_payment(payment.getSendPayDate());
				notifyBody1.setGmt_refund(LocalDateTime.now());
				notifyBody1.setRefund_fee(totalRefund);
				rocketMQTemplate.sendOneWay("alipay-notify-topic", MessageBuilder.withPayload(notifyBody1).build());
				break;
			// 失败回调
			case 2:
				NotifyBody notifyBody2 = new NotifyBody(LocalDateTime.now(), payment.getOutTradeNo(), "TRADE_SUCCESS",
						refund.getOutRequestNo());
				notifyBody2.setBuyer_pay_amount(payment.getBuyerPayAmount());
				notifyBody2.setTotal_amount(payment.getTotalAmount());
				notifyBody2.setGmt_payment(payment.getSendPayDate());
				refundFailed(refund);
				rocketMQTemplate.sendOneWay("alipay-notify-topic", MessageBuilder.withPayload(notifyBody2).build());
				break;
			// 失败不回调
			case 3:
				refundFailed(refund);
				break;
			default:
				break;
			}
			RefundRetVo refundRetVo = cloneObj(refund, RefundRetVo.class);
			// 设置当前已经退款的总额
			refundRetVo.setRefundFee(totalRefund);
			refundRetVo.setDefault();
			return refundRetVo;
		}
		// 其他交易状态也不能退款
		else {
			return new RefundRetVo(AlipayReturnNo.TRADE_NOT_ALLOW_REFUND);
		}
	}

	@Transactional(readOnly = true, rollbackFor = Exception.class)
	public RefundQueryRetVo refundQuery(String biz_content) {
		RefundQueryVo refundQueryVo = (RefundQueryVo) GetJsonInstance.getInstance(biz_content, RefundQueryVo.class);
		Refund refund = refundDao.selectRefundByOutRequestNo(refundQueryVo.getOutRequestNo());
		// 退款单不存在
		if (refund == null) {
			return new RefundQueryRetVo(AlipayReturnNo.TRADE_NOT_EXIST);
		}

		else {
			RefundQueryRetVo refundQueryRetVo = cloneObj(refund, RefundQueryRetVo.class);
			refundQueryRetVo.setRefundAmount(refund.getRefundAmount().longValueExact());
			refundQueryRetVo.setRefundStatus(refund.getGmtRefundPay() == null ? "REFUND_FAILED" : "REFUND_SUCCESS");
			refundQueryRetVo.setDefault();
			return refundQueryRetVo;
		}
	}

	public DownloadUrlQueryRetVo downloadUrlQuery() {
		DownloadUrlQueryRetVo downloadUrlQueryRetVo = new DownloadUrlQueryRetVo(bill_download_url);
		return downloadUrlQueryRetVo;
	}

	public RoyaltyRelationRetVo royaltyRelationBind(String app_id, String biz_content) {
		JSONObject contentJo = JSONObject.parseObject(biz_content);
		String outRequestNo = contentJo.getString("out_request_no");
		JSONArray array = contentJo.getJSONArray("receiver_list");
		if (array.size() == 0) {
			return new RoyaltyRelationRetVo(AlipayReturnNo.RECEIVER_LIST_EMPTY);
		}
		for (int i = 0; i < array.size(); i++) {
			JSONObject jo = array.getJSONObject(i);
			RoyaltyRelationVo vo = (RoyaltyRelationVo) GetJsonInstance.getInstance(jo.toJSONString(),
					RoyaltyRelationVo.class);
			vo.setOutRequestNo(outRequestNo);
			vo.setAppId(app_id);
			relationMapper.bindRoyaltyRelation(vo);
		}
		return new RoyaltyRelationRetVo();
	}

	public RoyaltyRelationUnBindRetVo royaltyRelationUnBind(String app_id, String biz_content) {
		JSONObject contentJo = JSONObject.parseObject(biz_content);
		String outRequestNo = contentJo.getString("out_request_no");
		JSONArray array = contentJo.getJSONArray("receiver_list");
		if (array.size() == 0) {
			return new RoyaltyRelationUnBindRetVo(AlipayReturnNo.RECEIVER_LIST_EMPTY);
		}
		for (int i = 0; i < array.size(); i++) {
			JSONObject jo = array.getJSONObject(i);
			relationMapper.unbindRoyaltyRelation(app_id, jo.getString("type"), jo.getString("account"));
		}
		return new RoyaltyRelationUnBindRetVo();
	}

	public RoyaltyRelationQueryRetVo royaltyRelationQuery(String app_id, String biz_content) {
		JSONObject contentJo = JSONObject.parseObject(biz_content);
		int pageNum = contentJo.getInteger("page_num");
		int pageSize = contentJo.getInteger("page_size");
		int startnum = (pageNum - 1) * pageSize;
		int count = relationMapper.coutRoyaltyRelation(app_id);
		int allPage = (int) (count % pageSize == 0 ? count / pageSize : count / pageSize + 1);
		List<RoyaltyRelationVo> list = relationMapper.queryRoyaltyRelationQuery(app_id, startnum, pageSize);

		return new RoyaltyRelationQueryRetVo(list, allPage, count, pageNum, pageSize);
	}

	public RoyaltyRelationSettleRetVo settleOrder(String app_id, String biz_content) {
		JSONObject contentJo = JSONObject.parseObject(biz_content);
		String tradeNo = contentJo.getString("trade_no");
		// 查询订单是否存在且交易成功
		AlipayPaymentPo payment = paymentMapper.queryPaymentByTradeNo(tradeNo);
		if (payment == null) {
			return new RoyaltyRelationSettleRetVo(AlipayReturnNo.TRADE_NOT_EXIST);
		}
		// 分账金额是否超过最大可分账金额
		JSONArray array = contentJo.getJSONArray("royalty_parameters");
		BigDecimal amount = new BigDecimal(0);
		for (int i = 0; i < array.size(); i++) {
			amount = amount.add(array.getJSONObject(i).getBigDecimal("amount"));
			// 收入方是否在分账关系内
			String transOut = array.getJSONObject(i).getString("trans_out");
			String transOutType = array.getJSONObject(i).getString("trans_out_type");
			RoyaltyRelationVo rela = relationMapper.existRelation(app_id, transOutType, transOut);
			if (rela == null) {
				return new RoyaltyRelationSettleRetVo(AlipayReturnNo.ROYALTY_RECEIVER_INVALID);
			}
		}
		BigDecimal maxAmount = new BigDecimal(payment.getTotalAmount()).multiply(new BigDecimal(0.3));
		if (amount.compareTo(maxAmount) >= 0) {
			return new RoyaltyRelationSettleRetVo(AlipayReturnNo.ALLOC_AMOUNT_VALIDATE_ERROR);
		}
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		settleMapper.saveSettle(contentJo.getString("out_request_no"), contentJo.getString("trade_no"),
				contentJo.getJSONArray("royalty_parameters").toJSONString(), sdf.format(new Date()));
		return new RoyaltyRelationSettleRetVo(tradeNo, new Date().getTime() + "");
	}

	public RoyaltySettleQueryRetVo querySettle(String biz_content) {
		JSONObject contentJo = JSONObject.parseObject(biz_content);
		String trade_no = contentJo.getString("trade_no");
		String out_request_no = contentJo.getString("out_request_no");
		RoyaltySettleVo vo = settleMapper.querySettle(out_request_no, trade_no);
		if (vo == null) {
			return new RoyaltySettleQueryRetVo(AlipayReturnNo.TRADE_NOT_EXIST);
		}
		List<RoyaltySettleQueryDetailRetVo> royalty_detail_list = new ArrayList<RoyaltySettleQueryDetailRetVo>();
		JSONArray array = (JSONArray) JSONArray.parse(vo.getRoyalty());
		for (int i = 0; i < array.size(); i++) {
			JSONObject jo = array.getJSONObject(i);
			RoyaltySettleQueryDetailRetVo detail = new RoyaltySettleQueryDetailRetVo();
			detail.setOperation_type("transfer");
			detail.setExecute_dt(vo.getCapturetime());
			detail.setTrans_out(jo.getString("tans_out"));
			detail.setTrans_out_type(jo.getString("tans_out_type"));
			detail.setTrans_in(jo.getString("tans_in"));
			detail.setTrans_in_type(jo.getString("tans_in_type"));
			detail.setAmount(jo.getBigDecimal("amount"));
			detail.setState("SUCCESS");
			royalty_detail_list.add(detail);
		}
		return new RoyaltySettleQueryRetVo(out_request_no, vo.getCapturetime(), royalty_detail_list);
	}
}
