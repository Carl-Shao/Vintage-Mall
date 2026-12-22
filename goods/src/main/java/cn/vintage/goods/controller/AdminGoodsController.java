package cn.vintage.goods.controller;

import cn.vintage.core.aop.*;
import cn.vintage.core.model.*;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.controller.vo.*;
import cn.vintage.goods.service.*;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/admin", produces = "application/json;charset=UTF-8")
public class AdminGoodsController {
    private final CategoryService categories;
    private final ProductService products;
    private final ReportService reports;

    @Audit
    @RequireAdmin
    @PostMapping("/categories")
    public ReturnObject addCategory(@LoginUser UserDto user, @Valid @RequestBody CategoryVo vo) {
        return new ReturnObject(ReturnNo.CREATED, categories.save(null, vo, user));
    }

    @Audit
    @RequireAdmin
    @PutMapping("/categories/{id}")
    public ReturnObject editCategory(@LoginUser UserDto user, @PathVariable Long id, @Valid @RequestBody CategoryVo vo) {
        return new ReturnObject(categories.save(id, vo, user));
    }

    @Audit
    @RequireAdmin
    @DeleteMapping("/categories/{id}")
    public ReturnObject deleteCategory(@LoginUser UserDto user, @PathVariable Long id) {
        categories.delete(id, user);
        return new ReturnObject(ReturnNo.OK);
    }

    @Audit
    @RequireAdmin
    @PutMapping("/products/{id}/ban")
    public ReturnObject ban(@LoginUser UserDto user, @PathVariable Long id) {
        products.ban(id, user);
        return new ReturnObject(ReturnNo.OK);
    }

    @Audit
    @RequireAdmin
    @GetMapping("/reports")
    public ReturnObject reports(@LoginUser UserDto user, @RequestParam(defaultValue = "1") int page,
                             @RequestParam(defaultValue = "10") int pageSize) {
        return new ReturnObject(reports.list(page, pageSize));
    }

    @Audit
    @RequireAdmin
    @PutMapping("/reports/{id}")
    public ReturnObject handle(@LoginUser UserDto user, @PathVariable Long id, @RequestParam boolean upheld) {
        return new ReturnObject(reports.handle(id, upheld, user));
    }
}
