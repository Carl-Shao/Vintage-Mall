package cn.vintage.goods.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.dao.bo.Report;
import cn.vintage.goods.mapper.jpa.ReportPoMapper;
import cn.vintage.goods.mapper.po.ReportPo;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportDaoCoverageTest {

    @Test
    void reportResolveAllowsPendingAndRejectsAlreadyHandled() {
        var pending = new Report(1L, 9L, 7L, "reason", 0);
        assertEquals(1, pending.resolve(true).status());
        assertEquals(2, pending.resolve(false).status());
        assertEquals(9L, pending.resolve(true).productId());

        var handled = new Report(1L, 9L, 7L, "reason", 1);
        assertEquals(ReturnNo.STATENOTALLOW,
                assertThrows(BusinessException.class, () -> handled.resolve(true)).getErrno());
    }

    @Test
    void resolveMissingReportThrowsNotExist() {
        var mapper = mock(ReportPoMapper.class);
        when(mapper.lock(99L)).thenReturn(Optional.empty());
        var dao = new ReportDao(mapper);

        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class,
                        () -> dao.resolve(99L, true, new UserDto(1L, "admin", 1))).getErrno());
    }

    @Test
    void resolveUpdatesReportRowForUpheldAndRejected() {
        var mapper = mock(ReportPoMapper.class);
        var po = new ReportPo();
        po.setId(1L);
        po.setProductId(9L);
        po.setReporterId(7L);
        po.setReason("虚假描述");
        po.setStatus(0);
        when(mapper.lock(1L)).thenReturn(Optional.of(po));
        var dao = new ReportDao(mapper);
        var admin = new UserDto(1L, "admin", 1);

        var upheld = dao.resolve(1L, true, admin);
        assertEquals(1, upheld.status());
        assertEquals(1, po.getStatus());
        assertEquals(admin.getId(), po.getModifierId());
        assertEquals(admin.getName(), po.getModifierName());

        po.setStatus(0);
        var rejected = dao.resolve(1L, false, admin);
        assertEquals(2, rejected.status());
        assertEquals(2, po.getStatus());
    }

    @Test
    void listMapsAllRows() {
        var mapper = mock(ReportPoMapper.class);
        var po = new ReportPo();
        po.setId(1L);
        po.setProductId(9L);
        po.setReporterId(7L);
        po.setReason("reason");
        po.setStatus(0);
        when(mapper.findByDeletedFalseOrderByIdDesc(any())).thenReturn(List.of(po));
        var dao = new ReportDao(mapper);

        var reports = dao.list(org.springframework.data.domain.PageRequest.of(0, 10));
        assertEquals(1, reports.size());
        assertEquals(1L, reports.get(0).id());
    }
}
