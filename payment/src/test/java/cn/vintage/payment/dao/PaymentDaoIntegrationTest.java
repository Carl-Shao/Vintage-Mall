package cn.vintage.payment.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.core.util.RedisUtil;
import cn.vintage.payment.PaymentTestApplication;
import cn.vintage.payment.dao.bo.Channel;
import cn.vintage.payment.dao.bo.PayTrans;
import cn.vintage.payment.dao.bo.RefundTrans;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(classes = PaymentTestApplication.class)
@ActiveProfiles("test")
@Transactional
class PaymentDaoIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ChannelDao channels;

    @Autowired
    private PayTransDao payTransDao;

    @Autowired
    private RefundTransDao refundTransDao;

    @MockBean
    private RedisUtil redis;

    private final UserDto buyer = new UserDto(7L, "buyer", 0);

    @BeforeEach
    void seed() {
        jdbc.update("delete from payment_refund_trans");
        jdbc.update("delete from payment_pay_trans");
        jdbc.update("delete from payment_channel");
        jdbc.update("insert into payment_channel(id,appid,name,sp_mchid,status,bean_name,notify_url) " +
                "values(1,'app-1','模拟支付宝','mch-1',0,'aliPayChannel','https://example.test/notify')");
        jdbc.update("insert into payment_pay_trans(id,out_no,amount,buyer_id,channel_id,status) " +
                "values(42,'OT42',10000,7,1,1)");
        jdbc.update("insert into payment_refund_trans(id,pay_trans_id,out_no,amount,status) " +
                "values(7,42,'RF7',5000,1)");
    }

    @Test
    void channelLoadsNotifyUrlFromDatabaseOnCacheMiss() {
        when(redis.hasKey("C1")).thenReturn(false);
        var channel = channels.findById(1L);
        assertEquals("https://example.test/notify", channel.getNotifyUrl());
        assertEquals("模拟支付宝", channel.getName());
    }

    @Test
    void payTransSaveFindByIdAndFindByOutNo() {
        var channel = channels.findById(1L);
        var trans = new PayTrans(LocalDateTime.now(), LocalDateTime.now().plusMinutes(30), 7L, 2500L, channel);
        payTransDao.save(trans, buyer);
        assertNotNull(trans.getId());
        assertNotNull(trans.getOutNo());

        var loaded = payTransDao.findById(trans.getId());
        assertEquals(trans.getOutNo(), loaded.getOutNo());
        assertEquals(Long.valueOf(2500L), loaded.getAmount());
        assertEquals(buyer.getId(), loaded.getCreatorId());

        assertEquals(trans.getId(), payTransDao.findByOutNo(trans.getOutNo()).getId());
        var ex = assertThrows(BusinessException.class, () -> payTransDao.findByOutNo("missing"));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST, ex.getErrno());
    }

    @Test
    void seededPayTransRefundAmountAggregates() {
        var trans = payTransDao.findById(42L);
        assertEquals(Long.valueOf(5000L), trans.getRefundAmount());
        assertEquals(1, trans.getRefundTransList().size());
    }

    @Test
    void refundTransSaveAndFindByOutNo() {
        var paid = payTransDao.findById(42L);
        var refund = new RefundTrans(paid, 1000L);
        refundTransDao.save(refund, buyer);
        assertNotNull(refund.getId());
        assertNotNull(refund.getOutNo());

        var loaded = refundTransDao.findByOutNo("RF7");
        assertEquals(Long.valueOf(7L), loaded.getId());
        assertEquals(Long.valueOf(5000L), loaded.getAmount());
        assertEquals(loaded.getId(), refundTransDao.findById(loaded.getId()).getId());
    }

    @Test
    void saveByIdUpdatesStatusAndMissingIdThrows() {
        var trans = payTransDao.findById(42L);
        trans.setStatus(PayTrans.SUCCESS);
        trans.setTransNo("ALI-42");
        payTransDao.saveById(trans, buyer);
        assertEquals("ALI-42", jdbc.queryForObject(
                "select trans_no from payment_pay_trans where id=42", String.class));

        var ghost = new PayTrans();
        ghost.setId(999L);
        ghost.setStatus(PayTrans.SUCCESS);
        var ex = assertThrows(BusinessException.class, () -> payTransDao.saveById(ghost, buyer));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST, ex.getErrno());
    }
}
