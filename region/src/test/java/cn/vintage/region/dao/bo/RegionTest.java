package cn.vintage.region.dao.bo;

import cn.vintage.region.dao.RegionDao;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RegionTest {

    private Region region(Byte status) {
        var r = new Region();
        r.setStatus(status);
        return r;
    }

    @Test
    void validAndSuspendedCanTransitionButAbandonedIsTerminal() {
        assertTrue(region(Region.VALID).allowStatus(Region.SUSPENDED));
        assertTrue(region(Region.VALID).allowStatus(Region.ABANDONED));
        assertFalse(region(Region.VALID).allowStatus(Region.VALID));
        assertTrue(region(Region.SUSPENDED).allowStatus(Region.VALID));
        assertTrue(region(Region.SUSPENDED).allowStatus(Region.ABANDONED));
        assertFalse(region(Region.SUSPENDED).allowStatus(Region.SUSPENDED));
        assertFalse(region(Region.ABANDONED).allowStatus(Region.VALID));
        assertFalse(region(Region.ABANDONED).allowStatus(Region.SUSPENDED));
        assertFalse(region(Region.ABANDONED).allowStatus(Region.ABANDONED));
        assertFalse(region(Region.VALID).allowStatus(null));
        assertFalse(new Region().allowStatus(Region.VALID));
    }

    @Test
    void levelOfTopAndMissingParentsIsZeroAndChildIncrements() {
        var top = new Region();
        top.setPid(Region.TOP_ID);
        assertEquals(Byte.valueOf((byte) 0), top.getLevel());

        var missing = new Region();
        missing.setPid(Region.INVALID_ID);
        assertEquals(Byte.valueOf((byte) 0), missing.getLevel());

        var dao = mock(RegionDao.class);
        var parent = new Region();
        parent.setPid(Region.TOP_ID);
        parent.setLevel((byte) 1);
        when(dao.findById(5L)).thenReturn(parent);

        var child = new Region();
        child.setPid(5L);
        child.setRegionDao(dao);
        assertEquals(Byte.valueOf((byte) 2), child.getLevel());
        assertSame(parent, child.getParentRegion());
    }
}
