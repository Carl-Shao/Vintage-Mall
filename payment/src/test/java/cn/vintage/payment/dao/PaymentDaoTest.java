package cn.vintage.payment.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.util.RedisUtil;
import cn.vintage.payment.mapper.generator.ChannelPoMapper;
import cn.vintage.payment.mapper.generator.PayTransPoMapper;
import cn.vintage.payment.mapper.generator.RefundTransPoMapper;
import cn.vintage.payment.mapper.generator.po.ChannelPo;
import cn.vintage.payment.mapper.generator.po.PayTransPo;
import cn.vintage.payment.mapper.generator.po.RefundTransPo;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentDaoTest {

    @Test
    void channelCacheHitSkipsDatabase() {
        var redis = mock(RedisUtil.class);
        var mapper = mock(ChannelPoMapper.class);
        var cached = new cn.vintage.payment.dao.bo.Channel();
        cached.setId(1L);
        when(redis.hasKey("C1")).thenReturn(true);
        when(redis.get("C1")).thenReturn(cached);
        var dao = new ChannelDao(redis, mapper);

        assertSame(cached, dao.findById(1L));
        verifyNoInteractions(mapper);
    }

    @Test
    void channelMissLoadsFromDatabaseIncludingNotifyUrl() {
        var redis = mock(RedisUtil.class);
        var mapper = mock(ChannelPoMapper.class);
        var po = new ChannelPo();
        po.setId(1L);
        po.setName("模拟支付宝");
        po.setNotifyUrl("https://example.test/notify");
        when(redis.hasKey("C1")).thenReturn(false);
        when(mapper.selectByPrimaryKey(1L)).thenReturn(po);
        var dao = new ChannelDao(redis, mapper);

        var channel = dao.findById(1L);
        assertEquals("https://example.test/notify", channel.getNotifyUrl());
        verify(redis).set(eq("C1"), any(), eq(-1L));
    }

    @Test
    void missingChannelThrowsNotExist() {
        var redis = mock(RedisUtil.class);
        var mapper = mock(ChannelPoMapper.class);
        when(redis.hasKey(anyString())).thenReturn(false);
        when(mapper.selectByPrimaryKey(99L)).thenReturn(null);
        var dao = new ChannelDao(redis, mapper);
        var ex = assertThrows(BusinessException.class, () -> dao.findById(99L));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST, ex.getErrno());
    }

    @Test
    void payTransFindByOutNoAndMissAndNull() {
        var mapper = mock(PayTransPoMapper.class);
        var dao = new PayTransDao(mock(ChannelDao.class), mock(RefundTransDao.class), mapper);
        var po = new PayTransPo();
        po.setId(42L);
        po.setOutNo("OT42");
        po.setAmount(100L);
        when(mapper.selectByExample(any())).thenReturn(List.of(po), List.of());

        assertEquals(Long.valueOf(42L), dao.findByOutNo("OT42").getId());
        var ex = assertThrows(BusinessException.class, () -> dao.findByOutNo("OT-missing"));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST, ex.getErrno());
        assertTrue(ex.getMessage().contains("OT-missing"), ex.getMessage());
        assertEquals(ReturnNo.PARAMETER_MISSED,
                assertThrows(BusinessException.class, () -> dao.findByOutNo(null)).getErrno());
    }

    @Test
    void refundTransFindByOutNoAndMissAndNull() {
        var mapper = mock(RefundTransPoMapper.class);
        var dao = new RefundTransDao(mock(PayTransDao.class), mapper, mock(ChannelDao.class));
        var po = new RefundTransPo();
        po.setId(7L);
        po.setOutNo("RF7");
        when(mapper.selectByExample(any())).thenReturn(List.of(po), List.of());

        assertEquals(Long.valueOf(7L), dao.findByOutNo("RF7").getId());
        var ex = assertThrows(BusinessException.class, () -> dao.findByOutNo("RF-missing"));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST, ex.getErrno());
        assertEquals(ReturnNo.PARAMETER_MISSED,
                assertThrows(BusinessException.class, () -> dao.findByOutNo(null)).getErrno());
    }
}
