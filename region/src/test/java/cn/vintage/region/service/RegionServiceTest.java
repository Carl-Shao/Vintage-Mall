package cn.vintage.region.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.core.util.RedisUtil;
import cn.vintage.region.dao.RegionDao;
import cn.vintage.region.dao.bo.Region;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegionServiceTest {
    private final RegionDao dao = mock(RegionDao.class);
    private final RedisUtil redis = mock(RedisUtil.class);
    private final RegionService service = new RegionService(dao, redis);
    private final UserDto admin = new UserDto(1L, "admin", 1);

    private Region region(long id, Byte status) {
        var r = new Region();
        r.setId(id);
        r.setStatus(status);
        return r;
    }

    @Test
    void nonAdminSubRegionsExcludeSuspendedAndAbandoned() {
        when(dao.findById(0L)).thenReturn(region(0L, Region.VALID));
        when(dao.retrieveSubRegionsById(0L, 1, 10)).thenReturn(List.of(
                region(1L, Region.VALID), region(2L, Region.SUSPENDED), region(3L, Region.ABANDONED)));

        var guest = service.retrieveSubRegionsById(0L, 1, 10, false);
        assertEquals(1, guest.getList().size());
        assertEquals(Long.valueOf(1L), guest.getList().get(0).getId());

        var forAdmin = service.retrieveSubRegionsById(0L, 1, 10, true);
        assertEquals(3, forAdmin.getList().size());
    }

    @Test
    void abandonedRegionCannotBeUpdated() {
        when(dao.findById(4L)).thenReturn(region(4L, Region.ABANDONED));
        var ex = assertThrows(BusinessException.class, () -> service.updateRegionById(
                4L, "n", "s", "m", "p", 1.0, 2.0, "a", "z", "c", admin));
        assertEquals(ReturnNo.REGION_ABANDONE, ex.getErrno());
        verify(dao, never()).saveById(any(), any());
    }

    @Test
    void terminalParentStatusChangeThrowsButChildIsSkipped() {
        var abandoned = region(4L, Region.ABANDONED);
        when(dao.findById(4L)).thenReturn(abandoned);
        var ex = assertThrows(BusinessException.class, () -> service.updateRegionStatusById(4L, Region.VALID, null, admin));
        assertEquals(ReturnNo.STATENOTALLOW, ex.getErrno());

        var parent = region(1L, Region.VALID);
        var child = region(2L, Region.ABANDONED);
        when(dao.findById(1L)).thenReturn(parent);
        when(dao.saveById(any(), any())).thenReturn("k");
        when(dao.retrieveSubRegionsById(1L, 1, cn.vintage.core.model.Constants.MAX_RETURN)).thenReturn(List.of(child));
        service.updateRegionStatusById(1L, Region.SUSPENDED, null, admin);
        assertEquals(Region.SUSPENDED, parent.getStatus());
        assertEquals(Region.ABANDONED, child.getStatus());
        verify(dao, times(1)).saveById(any(), any());
    }
}
