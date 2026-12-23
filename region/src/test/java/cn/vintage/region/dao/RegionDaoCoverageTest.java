package cn.vintage.region.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.core.util.RedisUtil;
import cn.vintage.region.dao.bo.Region;
import cn.vintage.region.mapper.RegionPoMapper;
import cn.vintage.region.mapper.po.RegionPo;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegionDaoCoverageTest {
    private final RegionPoMapper mapper = mock(RegionPoMapper.class);
    private final RedisUtil redis = mock(RedisUtil.class);
    private final RegionDao dao = new RegionDao(mapper, redis);

    private RegionPo po(long id, long pid) {
        var po = new RegionPo();
        po.setId(id);
        po.setPid(pid);
        po.setName("r" + id);
        po.setStatus(Region.VALID);
        return po;
    }

    @Test
    void nullIdsReturnNullWithoutTouchingMapperOrRedis() {
        assertNull(dao.retrieveParentsRegionsById(null));
        assertNull(dao.retrieveSubRegionsById(null, 1, 10));
        verifyNoInteractions(mapper, redis);
    }

    @Test
    @SuppressWarnings("unchecked")
    void parentsCacheHitResolvesStoredIdsAndSkipsMissingOnes() {
        when(redis.hasKey("RP30")).thenReturn(true);
        when(redis.get("RP30")).thenReturn(new ArrayList<>(List.of(10L, 30L)));
        when(mapper.findById(10L)).thenReturn(Optional.of(po(10L, 0L)));
        when(mapper.findById(30L)).thenReturn(Optional.of(po(30L, 10L)));

        var parents = dao.retrieveParentsRegionsById(30L);

        assertNotNull(parents);
        assertEquals(2, parents.size());
        assertEquals(10L, parents.get(0).getId());
        assertEquals(30L, parents.get(1).getId());
        verify(mapper, never()).findByPid(anyLong(), any());
    }

    @Test
    void parentsMissingRegionIsSwallowedAndReturnsNull() {
        when(redis.hasKey("RP999")).thenReturn(false);
        when(mapper.findById(999L)).thenReturn(Optional.empty());

        assertNull(dao.retrieveParentsRegionsById(999L));
    }

    @Test
    void saveByIdThrowsWhenMapperSignalsFailedId() {
        var bo = new Region();
        bo.setId(5L);
        when(mapper.save(any(RegionPo.class))).thenAnswer(inv -> {
            RegionPo saved = inv.getArgument(0);
            saved.setId(-1L);
            return saved;
        });

        var ex = assertThrows(BusinessException.class,
                () -> dao.saveById(bo, new UserDto(1L, "admin", 1)));

        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST, ex.getErrno());
    }
}
