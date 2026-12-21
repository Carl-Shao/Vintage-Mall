package cn.vintage.user.dao.openfeign;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.user.dao.openfeign.dto.RegionDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "region-service")
public interface RegionDao {
    @GetMapping("/regions/{id}")
    InternalReturnObject<RegionDto> getRegion(@PathVariable("id") Long id);

    default RegionDto findById(Long id) {
        var result = getRegion(id);
        if (result == null || result.getErrno() == null) {
            throw new BusinessException(ReturnNo.INTERNAL_SERVER_ERR, "地区服务响应为空");
        }
        if (result.getErrno() != ReturnNo.OK.getErrNo()) {
            ReturnNo error = ReturnNo.getByCode(result.getErrno());
            throw new BusinessException(error == null ? ReturnNo.INTERNAL_SERVER_ERR : error, result.getErrmsg());
        }
        RegionDto region = result.getData();
        if (region == null || !id.equals(region.id()) || region.fullName() == null || region.fullName().isBlank()) {
            throw new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "地区不存在");
        }
        return region;
    }
}
