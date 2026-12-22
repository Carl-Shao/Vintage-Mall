package cn.vintage.goods.dao.openfeign;

import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.goods.dao.openfeign.dto.RegionDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient("region-service")
public interface RegionDao {
    @GetMapping("/regions/{id}")
    InternalReturnObject<RegionDto> findById(@PathVariable("id") Long id);
}
