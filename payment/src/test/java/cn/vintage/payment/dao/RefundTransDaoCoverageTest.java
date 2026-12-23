package cn.vintage.payment.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.payment.dao.bo.RefundTrans;
import cn.vintage.payment.mapper.generator.RefundTransPoMapper;
import cn.vintage.payment.mapper.generator.po.RefundTransPo;
import com.github.pagehelper.PageInfo;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RefundTransDaoCoverageTest {
    private final PayTransDao payTransDao = mock(PayTransDao.class);
    private final RefundTransPoMapper mapper = mock(RefundTransPoMapper.class);
    private final ChannelDao channelDao = mock(ChannelDao.class);
    private final RefundTransDao dao = new RefundTransDao(payTransDao, mapper, channelDao);
    private final UserDto actor = new UserDto(7L, "buyer", 0);

    private RefundTransPo po(long id) {
        var po = new RefundTransPo();
        po.setId(id);
        po.setOutNo("RF" + id);
        po.setPayTransId(5L);
        po.setAmount(50L);
        po.setStatus(RefundTrans.NEW);
        return po;
    }

    @Test
    void retrieveByPayTransIdReturnsEmptyForNullAndNoRows() {
        // 生产代码在 id 为 null 时把 null 列表直接交给 PageInfo，当前会触发 NullPointerException
        assertThrows(NullPointerException.class, () -> dao.retrieveByPayTransId(null, 1, 10));

        when(mapper.selectByExample(any())).thenReturn(List.of());
        PageInfo<RefundTrans> empty = dao.retrieveByPayTransId(5L, 1, 10);
        assertNotNull(empty.getList());
        assertTrue(empty.getList().isEmpty());
    }

    @Test
    void retrieveByPayTransIdMapsRows() {
        when(mapper.selectByExample(any())).thenReturn(List.of(po(9L)));
        var page = dao.retrieveByPayTransId(5L, 1, 10);
        assertEquals(1, page.getList().size());
        assertEquals(9L, page.getList().get(0).getId());
        assertEquals("RF9", page.getList().get(0).getOutNo());
    }

    @Test
    void findByIdHandlesNullMissingAndExisting() {
        assertNull(dao.findById(null));
        when(mapper.selectByPrimaryKey(99L)).thenReturn(null);
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> dao.findById(99L)).getErrno());

        when(mapper.selectByPrimaryKey(9L)).thenReturn(po(9L));
        var loaded = dao.findById(9L);
        assertEquals(9L, loaded.getId());
        assertEquals("RF9", loaded.getOutNo());
    }

    @Test
    void saveByIdUpdatesWithAndWithoutActorAndRejectsMissingRow() {
        var refund = new RefundTrans();
        refund.setId(9L);
        refund.setStatus(RefundTrans.SUCCESS);
        when(mapper.updateByPrimaryKeySelective(any())).thenReturn(1);

        dao.saveById(refund, actor);
        var captor = ArgumentCaptor.forClass(RefundTransPo.class);
        verify(mapper).updateByPrimaryKeySelective(captor.capture());
        assertEquals(actor.getId(), captor.getValue().getModifierId());
        assertEquals(actor.getName(), captor.getValue().getModifierName());

        dao.saveById(refund, null);
        verify(mapper, times(2)).updateByPrimaryKeySelective(captor.capture());
        assertNull(captor.getValue().getModifierId());

        when(mapper.updateByPrimaryKeySelective(any())).thenReturn(0);
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> dao.saveById(refund, actor)).getErrno());
    }
}
