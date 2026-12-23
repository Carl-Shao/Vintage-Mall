package cn.vintage.user.dao.bo;

import cn.vintage.user.dao.openfeign.RegionDao;
import cn.vintage.user.dao.openfeign.dto.RegionDto;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AddressCoverageTest {

    @Test
    void regionNameIsResolvedFromRegionServiceWhenMissingOrBlank() {
        var regions = mock(RegionDao.class);
        when(regions.findById(2L)).thenReturn(new RegionDto(2L, "宿舍区", "主校区/宿舍区"));

        var missing = Address.builder().regionId(2L).regionName(null).regions(regions).build();
        assertEquals("主校区/宿舍区", missing.getRegionName());

        var blank = Address.builder().regionId(2L).regionName("   ").regions(regions).build();
        assertEquals("主校区/宿舍区", blank.getRegionName());
        verify(regions, times(2)).findById(2L);
    }

    @Test
    void regionNameSnapshotIsReturnedWithoutRemoteCall() {
        var regions = mock(RegionDao.class);
        var address = Address.builder().regionId(2L).regionName("已有地区").regions(regions).build();

        assertEquals("已有地区", address.getRegionName());
        verifyNoInteractions(regions);
    }
}
