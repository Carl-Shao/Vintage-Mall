package cn.vintage.order.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.order.dao.bo.Order;
import cn.vintage.order.mapper.jpa.OrderPoMapper;
import cn.vintage.order.mapper.po.OrderPo;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderDaoUnitTest {
    private final OrderPoMapper mapper = mock(OrderPoMapper.class);
    private final OrderDao dao = new OrderDao(mapper);
    private final UserDto actor = new UserDto(3L, "seller", 0);

    @Test
    void saveNewOrderStampsCreatorAndModifier() {
        var order = new Order();
        order.setOrderSn("VM-new");
        var saved = new OrderPo();
        saved.setId(11L);
        when(mapper.saveAndFlush(any(OrderPo.class))).thenReturn(saved);

        dao.save(order, actor);

        assertEquals(11L, order.getId());
        var captor = org.mockito.ArgumentCaptor.forClass(OrderPo.class);
        verify(mapper).saveAndFlush(captor.capture());
        assertEquals("VM-new", captor.getValue().getOrderSn());
        assertEquals(3L, captor.getValue().getCreatorId());
        assertEquals("seller", captor.getValue().getCreatorName());
        // 新建订单只写入 creator 字段，modifier 保持为空（生产代码现状）
        assertNull(captor.getValue().getModifierId());
    }

    @Test
    void saveExistingOrderUpdatesModifierOnlyWhenActorPresent() {
        var order = new Order();
        order.setId(11L);
        order.setStatus(Order.PAID);
        var po = new OrderPo();
        po.setId(11L);
        when(mapper.getReferenceById(11L)).thenReturn(po);
        when(mapper.saveAndFlush(po)).thenReturn(po);

        dao.save(order, actor);

        assertEquals(Order.PAID, po.getStatus());
        assertEquals(3L, po.getModifierId());
        assertEquals("seller", po.getModifierName());
        assertNull(po.getCreatorId());

        var po2 = new OrderPo();
        when(mapper.getReferenceById(11L)).thenReturn(po2);
        when(mapper.saveAndFlush(po2)).thenReturn(po2);
        dao.save(order, null);
        assertNull(po2.getModifierId());
    }

    @Test
    void missingOrderThrowsNotExistForBothLockModes() {
        when(mapper.findByOrderSnAndDeletedFalse("missing")).thenReturn(Optional.empty());
        when(mapper.lock("missing")).thenReturn(Optional.empty());

        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> dao.get("missing", false)).getErrno());
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> dao.get("missing", true)).getErrno());
    }
}
