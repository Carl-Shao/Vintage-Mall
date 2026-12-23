package cn.vintage.region.controller;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.region.controller.vo.RegionVo;
import cn.vintage.region.service.RegionService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminRegionControllerCoverageTest {
    private final RegionService regions = mock(RegionService.class);
    private final AdminRegionController controller = new AdminRegionController(regions);
    private final UserDto admin = new UserDto(1L, "admin", 1);

    private RegionVo vo(String lng, String lat) {
        return new RegionVo("主校区", "主", "厦门大学/主校区", "ZhuXiaoQu",
                lng, lat, "350000", "361000", "0592");
    }

    @Test
    void updateParsesLngAndLatWhenProvided() {
        controller.updateRegionById(5L, admin, vo("118.1", "24.4"));

        verify(regions).updateRegionById(5L, "主校区", "主", "厦门大学/主校区", "ZhuXiaoQu",
                118.1, 24.4, "350000", "361000", "0592", admin);
    }

    @Test
    void updateKeepsCoordinatesNullWhenAbsent() {
        controller.updateRegionById(5L, admin, vo(null, null));

        verify(regions).updateRegionById(5L, "主校区", "主", "厦门大学/主校区", "ZhuXiaoQu",
                null, null, "350000", "361000", "0592", admin);
    }

    @Test
    void updateWrapsGetterInvocationFailureAsInternalError() {
        RegionVo failing = new RegionVo() {
            @Override
            public String getName() {
                throw new IllegalStateException("boom");
            }
        };

        var ex = assertThrows(BusinessException.class,
                () -> controller.updateRegionById(5L, admin, failing));

        assertEquals(ReturnNo.INTERNAL_SERVER_ERR, ex.getErrno());
        verifyNoInteractions(regions);
    }
}
