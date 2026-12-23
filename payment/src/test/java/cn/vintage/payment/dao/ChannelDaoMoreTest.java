package cn.vintage.payment.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.core.util.RedisUtil;
import cn.vintage.payment.mapper.generator.ChannelPoMapper;
import cn.vintage.payment.mapper.generator.po.ChannelPo;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChannelDaoMoreTest {

    private ChannelPo po(long id, byte status) {
        var po = new ChannelPo();
        po.setId(id);
        po.setName("ch" + id);
        po.setStatus(status);
        po.setBeanName("aliPayChannel");
        return po;
    }

    @Test
    void findByIdWithNullReturnsNullWithoutTouchingRedis() {
        var redis = mock(RedisUtil.class);
        var mapper = mock(ChannelPoMapper.class);
        assertNull(new ChannelDao(redis, mapper).findById(null));
        verifyNoInteractions(redis, mapper);
    }

    @Test
    void retrieveValidMapsRowsAndHandlesEmpty() {
        var redis = mock(RedisUtil.class);
        var mapper = mock(ChannelPoMapper.class);
        var dao = new ChannelDao(redis, mapper);
        when(mapper.selectByExample(any())).thenReturn(List.of(po(1L, (byte) 0)), List.of());
        var page = dao.retrieveValid(1, 10);
        assertEquals(1, page.getList().size());
        assertEquals("ch1", page.getList().get(0).getName());
        assertTrue(dao.retrieveValid(2, 10).getList().isEmpty());
    }

    @Test
    void saveByIdUpdatesAndEvictsCacheOrThrowsWhenMissing() {
        var redis = mock(RedisUtil.class);
        var mapper = mock(ChannelPoMapper.class);
        var dao = new ChannelDao(redis, mapper);
        var channel = new cn.vintage.payment.dao.bo.Channel();
        channel.setId(1L);
        channel.setStatus((byte) 1);
        var user = new UserDto(1L, "admin", 1);
        when(mapper.updateByPrimaryKeySelective(any())).thenReturn(1, 0);

        var ret = dao.saveById(channel, user);
        assertEquals(ReturnNo.OK, ret.getCode());
        verify(redis).del("C1");

        var ex = assertThrows(BusinessException.class, () -> dao.saveById(channel, user));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST, ex.getErrno());
    }
}
