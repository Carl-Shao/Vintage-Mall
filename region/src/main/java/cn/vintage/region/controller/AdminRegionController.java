package cn.vintage.region.controller;

import cn.vintage.core.aop.Audit;
import cn.vintage.core.aop.LoginUser;
import cn.vintage.core.aop.RequireAdmin;
import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.ReturnObject;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.region.controller.vo.RegionVo;
import cn.vintage.region.dao.bo.Region;
import cn.vintage.region.service.RegionService;
import cn.vintage.region.service.dto.IdNameDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * 地区管理员控制器
 */
@RestController /*Restful的Controller对象*/
@RequestMapping(value = "/admin", produces = "application/json;charset=UTF-8")
public class AdminRegionController {
    private final Logger logger = LoggerFactory.getLogger(AdminRegionController.class);
    private final RegionService regionService;

    @Autowired
    public AdminRegionController(RegionService regionService) {
        this.regionService = regionService;
    }

    @GetMapping("/regions/{id}/subregions")
    @Audit
    @RequireAdmin
    public ReturnObject getSubRegionsById(@PathVariable Long id, @LoginUser UserDto user,
                                          @RequestParam(required = false, defaultValue = "1") Integer page,
                                          @RequestParam(required = false, defaultValue = "10") Integer pageSize) {
        return new ReturnObject(this.regionService.retrieveSubRegionsById(id, page, pageSize, true));
    }

    @PostMapping("/regions/{id}/subregions")
    @Audit
    @RequireAdmin
    public ReturnObject createSubRegions(@PathVariable Long id, @LoginUser UserDto user,
                                         @Validated @RequestBody RegionVo vo) {
        IdNameDto dto = this.regionService.createSubRegions(id, vo.getName(), vo.getShortName(), vo.getMergerName(),
                vo.getPinyin(), Double.parseDouble(vo.getLng()), Double.parseDouble(vo.getLat()),
                vo.getAreaCode(), vo.getZipCode(), vo.getCityCode(), user);
        return new ReturnObject(ReturnNo.CREATED, dto);
    }

    @PutMapping("/regions/{id}")
    @Audit
    @RequireAdmin
    public ReturnObject updateRegionById(@PathVariable Long id, @LoginUser UserDto user,
                                         @RequestBody RegionVo vo) {
        //手动进行参数检查，保证参数不能为空但是可以为null
        Arrays.stream(RegionVo.class.getMethods())
                .filter(method -> Pattern.compile("get[A-Z][a-z][a-zA-Z0-9]*").matcher(method.getName()).matches()
                        && !method.getDeclaringClass().equals(Object.class)
                        && 0 == method.getParameterCount())
                .forEach(method -> {
                    String param = null;
                    try {
                        param = (String) method.invoke(vo);
                    } catch (Exception e) {
                        throw new BusinessException(ReturnNo.INTERNAL_SERVER_ERR, e.getMessage());
                    }
                    if(param != null && param.isBlank()) {
                        throw new BusinessException(ReturnNo.FIELD_NOTVALID, method.getName().substring(3));
                    }
                });
        Double lng = vo.getLng() == null ? null : Double.parseDouble(vo.getLng());
        Double lat = vo.getLat() == null ? null : Double.parseDouble(vo.getLat());
        this.regionService.updateRegionById(id, vo.getName(), vo.getShortName(), vo.getMergerName(),
                vo.getPinyin(), lng, lat, vo.getAreaCode(), vo.getZipCode(), vo.getCityCode(), user);
        return new ReturnObject(ReturnNo.OK);
    }

    @DeleteMapping("/regions/{id}")
    @Audit
    @RequireAdmin
    public ReturnObject deleteRegionById(@PathVariable Long id, @LoginUser UserDto user) {
        this.regionService.updateRegionStatusById(id, Region.ABANDONED, null, user);
        return new ReturnObject(ReturnNo.OK);
    }

    @PutMapping("/regions/{id}/suspend")
    @Audit
    @RequireAdmin
    public ReturnObject suspendRegionById(@PathVariable Long id, @LoginUser UserDto user) {
        this.regionService.updateRegionStatusById(id, Region.SUSPENDED, null, user);
        return new ReturnObject(ReturnNo.OK);
    }

    @PutMapping("/regions/{id}/resume")
    @Audit
    @RequireAdmin
    public ReturnObject resumeRegionById(@PathVariable Long id, @LoginUser UserDto user) {
        this.regionService.updateRegionStatusById(id, Region.VALID, null, user);
        return new ReturnObject(ReturnNo.OK);
    }
}
