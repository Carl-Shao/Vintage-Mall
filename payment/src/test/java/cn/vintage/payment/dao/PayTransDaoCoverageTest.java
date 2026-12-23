package cn.vintage.payment.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.payment.dao.bo.PayTrans;
import cn.vintage.payment.mapper.generator.PayTransPoMapper;
import cn.vintage.payment.mapper.generator.po.PayTransPo;
import com.github.pagehelper.PageInfo;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PayTransDaoCoverageTest {
    private final ChannelDao channelDao = mock(ChannelDao.class);
    private final RefundTransDao refundTransDao = mock(RefundTransDao.class);
    private final PayTransPoMapper mapper = mock(PayTransPoMapper.class);
    private final PayTransDao dao = new PayTransDao(channelDao, refundTransDao, mapper);
    private final UserDto actor = new UserDto(7L, "buyer", 0);

    private PayTransPo po(long id) {
        var po = new PayTransPo();
        po.setId(id);
        po.setOutNo("OT" + id);
        po.setTransNo("ALI" + id);
        po.setChannelId(1L);
        po.setAmount(100L);
        po.setStatus(PayTrans.SUCCESS);
        return po;
    }

    @Test
    void findByIdHandlesNullMissingAndExisting() {
        assertNull(dao.findById(null));
        when(mapper.selectByPrimaryKey(99L)).thenReturn(null);
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> dao.findById(99L)).getErrno());

        when(mapper.selectByPrimaryKey(5L)).thenReturn(po(5L));
        var loaded = dao.findById(5L);
        assertEquals(5L, loaded.getId());
        assertEquals("OT5", loaded.getOutNo());
        assertEquals("ALI5", loaded.getTransNo());
    }

    @Test
    void retrieveByChannelIdAppliesAllFiltersAndMapsRows() {
        when(mapper.selectByExample(any())).thenReturn(List.of(po(5L)));
        var begin = LocalDateTime.of(2026, 1, 1, 0, 0);
        var end = LocalDateTime.of(2026, 2, 1, 0, 0);

        PageInfo<PayTrans> page = dao.retrieveByChannelId(1L, "ALI5", begin, end, 1, 10);

        assertEquals(1, page.getList().size());
        assertEquals(5L, page.getList().get(0).getId());
        verify(mapper).selectByExample(any());
    }

    @Test
    void retrieveByChannelIdEmptyResultThrowsNotExist() {
        when(mapper.selectByExample(any())).thenReturn(List.of());
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class,
                        () -> dao.retrieveByChannelId(1L, "none", null, null, 1, 10)).getErrno());
    }

    @Test
    void saveByIdUpdatesWithAndWithoutActorAndRejectsMissingRow() {
        var trans = new PayTrans();
        trans.setId(5L);
        trans.setStatus(PayTrans.SUCCESS);
        when(mapper.updateByPrimaryKeySelective(any())).thenReturn(1);

        dao.saveById(trans, actor);
        var captor = ArgumentCaptor.forClass(PayTransPo.class);
        verify(mapper).updateByPrimaryKeySelective(captor.capture());
        assertEquals(actor.getId(), captor.getValue().getModifierId());
        assertEquals(actor.getName(), captor.getValue().getModifierName());

        dao.saveById(trans, null);
        verify(mapper, times(2)).updateByPrimaryKeySelective(captor.capture());
        assertNull(captor.getValue().getModifierId());

        when(mapper.updateByPrimaryKeySelective(any())).thenReturn(0);
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> dao.saveById(trans, actor)).getErrno());
    }
}
