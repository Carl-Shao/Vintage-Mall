package cn.vintage.region.service;

import cn.vintage.core.model.dto.UserDto;
import cn.vintage.core.util.RedisUtil;
import cn.vintage.region.dao.RegionDao;
import cn.vintage.region.dao.bo.Region;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegionServiceFullTest {
    private final RegionDao dao = mock(RegionDao.class);
    private final RedisUtil redis = mock(RedisUtil.class);
    private final RegionService service = new RegionService(dao, redis);
    private final UserDto admin = new UserDto(1L, "admin", 1);

    private Region region(long id, Byte status) {
        var r = new Region();
        r.setId(id);
        r.setStatus(status);
        r.setLat(1.0);
        r.setLng(2.0);
        return r;
    }

    @Test
    void createSubRegionsBuildsValidRegionAndInserts() {
        var dto = service.createSubRegions(5L, "新区", "区", "全称", "py",
                1.0, 2.0, "350000", "361000", "0592", admin);
        assertEquals("新区", dto.getName());
        verify(dao).insert(argThat(bo -> bo.getPid() == 5L && Region.VALID == bo.getStatus()
                && "350000".equals(bo.getAreaCode()) && "0592".equals(bo.getCityCode())), eq(admin));
    }

    @Test
    void updateRegionByIdSavesAndEvictsCache() {
        var existing = region(4L, Region.VALID);
        when(dao.findById(4L)).thenReturn(existing);
        when(dao.saveById(any(), eq(admin))).thenReturn("R4");

        service.updateRegionById(4L, "n", "s", "m", "p", 3.0, 4.0, "a", "z", "c", admin);

        verify(dao).saveById(argThat(bo -> bo.getId() == 4L && "n".equals(bo.getName())
                && "m".equals(bo.getMergerName()) && bo.getLat() == 4.0 && bo.getStatus() == null), eq(admin));
        verify(redis).del("R4");
    }

    @Test
    void statusUpdateRecursesIntoChildrenAndAwaitsRedisDelete() {
        var parent = region(1L, Region.VALID);
        var child = region(2L, Region.VALID);
        when(dao.findById(1L)).thenReturn(parent);
        when(dao.saveById(any(), eq(admin))).thenReturn("R1", "R2");
        // child VALID -> SUSPENDED 允许；父与子都保存
        when(dao.retrieveSubRegionsById(1L, 1, cn.vintage.core.model.Constants.MAX_RETURN)).thenReturn(List.of(child));
        when(dao.retrieveSubRegionsById(2L, 1, cn.vintage.core.model.Constants.MAX_RETURN)).thenReturn(List.of());

        service.updateRegionStatusById(1L, Region.SUSPENDED, null, admin);

        assertEquals(Region.SUSPENDED, parent.getStatus());
        assertEquals(Region.SUSPENDED, child.getStatus());
        verify(dao, times(2)).saveById(any(), eq(admin));
        verify(redis, times(2)).del(anyString());
    }

    @Test
    void statesAndFindByIdAndParents() {
        assertEquals(3, service.retrieveRegionsStates().size());
        assertEquals("有效", service.retrieveRegionsStates().stream()
                .filter(s -> s.getCode().equals(Region.VALID)).findFirst().orElseThrow().getName());

        var bo = region(3L, Region.VALID);
        bo.setName("校区");
        bo.setMergerName("主校区/校区");
        bo.setCreatorId(1L);
        bo.setCreatorName("admin");
        bo.setModifierId(2L);
        bo.setModifierName("mod");
        when(dao.findById(3L)).thenReturn(bo);

        var dto = service.findRegionById(3L);
        assertEquals("校区", dto.getName());
        assertEquals("1.0", dto.getLat());
        assertEquals("2.0", dto.getLng());
        assertEquals("admin", dto.getCreator().getName());
        assertEquals("mod", dto.getModifier().getName());

        when(dao.retrieveParentsRegionsById(3L)).thenReturn(List.of(region(0L, Region.VALID)));
        var parents = service.retrieveParentsRegionsById(3L);
        assertEquals(1, parents.size());
        assertEquals(Long.valueOf(0L), parents.get(0).getId());
    }
}
