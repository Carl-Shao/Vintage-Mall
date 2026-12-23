package cn.vintage.payment.service;

import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.ReturnObject;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.payment.dao.ChannelDao;
import cn.vintage.payment.dao.bo.Channel;
import com.github.pagehelper.PageInfo;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChannelServiceTest {

    @Test
    void updateChannelStatusChangesAndSaves() {
        var dao = mock(ChannelDao.class);
        var service = new ChannelService(dao);
        var channel = new Channel();
        channel.setId(1L);
        channel.setStatus(Channel.VALID);
        when(dao.findById(1L)).thenReturn(channel);
        when(dao.saveById(any(Channel.class), any())).thenReturn(new ReturnObject(ReturnNo.OK));

        var user = new UserDto(1L, "admin", 1);
        var ret = service.updateChannelStatus(1L, Channel.INVALID, user);

        assertEquals(ReturnNo.OK, ret.getCode());
        assertEquals(Channel.INVALID, channel.getStatus());
        verify(dao).saveById(same(channel), same(user));
    }

    @Test
    void retrieveValidChannelMapsPage() {
        var dao = mock(ChannelDao.class);
        var service = new ChannelService(dao);
        var channel = new Channel();
        channel.setId(3L);
        channel.setName("模拟支付宝");
        channel.setAppid("app");
        channel.setSpMchid("mch");
        channel.setStatus(Channel.VALID);
        var page = new PageInfo<>(List.of(channel));
        page.setPageNum(1);
        page.setPageSize(10);
        when(dao.retrieveValid(1, 10)).thenReturn(page);

        var dto = service.retrieveValidChannel(1, 10);

        assertEquals(1, dto.getList().size());
        assertEquals("模拟支付宝", dto.getList().get(0).getName());
        assertEquals(1, dto.getPage());
        assertEquals(10, dto.getPageSize());
    }
}
