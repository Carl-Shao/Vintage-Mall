package cn.vintage.user.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.user.dao.openfeign.RegionDao;
import cn.vintage.user.dao.openfeign.dto.RegionDto;
import cn.vintage.user.mapper.mongo.MessagePoMapper;
import cn.vintage.user.mapper.po.MessagePo;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MessageAndRegionDaoTest {

    @Test
    void messageDaoMapsMongoPo() {
        var mapper = mock(MessagePoMapper.class);
        var dao = new MessageDao(mapper);
        var now = Instant.parse("2026-12-22T10:00:00Z");
        when(mapper.findBySenderIdOrReceiverIdOrderByGmtCreateDescIdDesc(7L, 7L))
                .thenReturn(List.of(new MessagePo("m1", 7L, 8L, 9L, "7_8_9", "hi", now)));
        when(mapper.insert(any(MessagePo.class))).thenAnswer(inv -> {
            MessagePo po = inv.getArgument(0);
            po.setId("new");
            return po;
        });

        var list = dao.retrieveByUserId(7L);
        assertEquals(1, list.size());
        assertEquals("m1", list.get(0).id());
        assertEquals("hi", list.get(0).content());
        assertEquals(now, list.get(0).gmtCreate());

        var saved = dao.insert(new cn.vintage.user.dao.bo.Message(null, 7L, 8L, 9L, "7_8_9", "hi", now));
        assertEquals("new", saved.id());
    }

    @Test
    void regionDaoMapsFeignResponses() {
        var region = new RegionDto(3L, "校区", "主校区/校区");
        var feign = mock(RegionDao.class, org.mockito.Mockito.CALLS_REAL_METHODS);
        when(feign.getRegion(3L)).thenReturn(new InternalReturnObject<>(region));
        assertEquals("主校区/校区", feign.findById(3L).fullName());

        when(feign.getRegion(4L)).thenReturn(null);
        var ex = assertThrows(BusinessException.class, () -> feign.findById(4L));
        assertEquals(ReturnNo.INTERNAL_SERVER_ERR, ex.getErrno());

        when(feign.getRegion(5L)).thenReturn(new InternalReturnObject<>(ReturnNo.RESOURCE_ID_NOTEXIST.getErrNo(), "地区不存在"));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> feign.findById(5L)).getErrno());

        when(feign.getRegion(6L)).thenThrow(new BusinessException(ReturnNo.FIELD_NOTVALID, "x"));
        assertEquals(ReturnNo.FIELD_NOTVALID,
                assertThrows(BusinessException.class, () -> feign.findById(6L)).getErrno());
        verify(feign).getRegion(3L);
    }

    @Test
    void regionDaoRejectsMismatchedOrBlankRegion() {
        var feign = mock(RegionDao.class, org.mockito.Mockito.CALLS_REAL_METHODS);
        when(feign.getRegion(3L)).thenReturn(new InternalReturnObject<>(ReturnNo.OK.getErrNo(), "成功",
                new RegionDto(4L, "x", "y")));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> feign.findById(3L)).getErrno());

        when(feign.getRegion(3L)).thenReturn(new InternalReturnObject<>(ReturnNo.OK.getErrNo(), "成功",
                new RegionDto(3L, " ", " ")));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> feign.findById(3L)).getErrno());

        when(feign.getRegion(7L)).thenReturn(new InternalReturnObject<>(ReturnNo.OK.getErrNo(), "成功", null));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> feign.findById(7L)).getErrno());

        when(feign.getRegion(8L)).thenReturn(new InternalReturnObject<>(ReturnNo.OK.getErrNo(), "成功",
                new RegionDto(8L, null, null)));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> feign.findById(8L)).getErrno());

        when(feign.getRegion(9L)).thenReturn(new InternalReturnObject<>(888888, "未知错误", null));
        assertEquals(ReturnNo.INTERNAL_SERVER_ERR,
                assertThrows(BusinessException.class, () -> feign.findById(9L)).getErrno());
    }
}
