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
@RequestMapping(produces = "application/json;charset=UTF-8")
public class ProductController {
    private final ProductService products;
    private final FavoriteService favorites;
    private final ReportService reports;

    @Audit
    @PostMapping("/products")
    public ReturnObject publish(@LoginUser UserDto user, @Valid @RequestBody ProductVo vo) {
        return new ReturnObject(ReturnNo.CREATED, products.publish(vo, user));
    }

    @Audit
    @PutMapping("/products/{id}")
    public ReturnObject edit(@LoginUser UserDto user, @PathVariable Long id, @Valid @RequestBody ProductModVo vo) {
        products.edit(id, vo, user);
        return new ReturnObject(ReturnNo.OK);
    }

    @Audit
    @DeleteMapping("/products/{id}")
    public ReturnObject delete(@LoginUser UserDto user, @PathVariable Long id) {
        products.delete(id, user);
        return new ReturnObject(ReturnNo.OK);
    }

    @Audit
    @PutMapping("/products/{id}/onshelf")
    public ReturnObject onshelf(@LoginUser UserDto user, @PathVariable Long id) {
        products.shelf(id, true, user);
        return new ReturnObject(ReturnNo.OK);
    }

    @Audit
    @PutMapping("/products/{id}/offshelf")
    public ReturnObject offshelf(@LoginUser UserDto user, @PathVariable Long id) {
        products.shelf(id, false, user);
        return new ReturnObject(ReturnNo.OK);
    }

    @Audit
    @GetMapping("/users/self/products")
    public ReturnObject mine(@LoginUser UserDto user, @RequestParam(defaultValue = "1") int page,
                             @RequestParam(defaultValue = "10") int pageSize) {
        return new ReturnObject(products.list(user.getId(), null, null, null, null, null, null, "newest", page, pageSize, false));
    }

    @Audit
    @PostMapping("/products/{id}/favorite")
    public ReturnObject favorite(@LoginUser UserDto user, @PathVariable Long id) {
        return new ReturnObject(favorites.add(user, id));
    }

    @Audit
    @DeleteMapping("/products/{id}/favorite")
    public ReturnObject unfavorite(@LoginUser UserDto user, @PathVariable Long id) {
        favorites.remove(user.getId(), id);
        return new ReturnObject(ReturnNo.OK);
    }

    @Audit
    @GetMapping("/users/self/favorites")
    public ReturnObject favorites(@LoginUser UserDto user, @RequestParam(defaultValue = "1") int page,
                             @RequestParam(defaultValue = "10") int pageSize) {
        return new ReturnObject(favorites.list(user.getId(), page, pageSize));
    }

    @Audit
    @GetMapping("/users/self/footprints")
    public ReturnObject footprints(@LoginUser UserDto user, @RequestParam(defaultValue = "1") int page,
                             @RequestParam(defaultValue = "10") int pageSize) {
        return new ReturnObject(favorites.history(user.getId(), page, pageSize));
    }

    @Audit
    @DeleteMapping("/users/self/footprints/{id}")
    public ReturnObject forget(@LoginUser UserDto user, @PathVariable Long id) {
        favorites.forget(user.getId(), id);
        return new ReturnObject(ReturnNo.OK);
    }

    @Audit
    @PostMapping("/products/{id}/reports")
    public ReturnObject report(@LoginUser UserDto user, @PathVariable Long id, @Valid @RequestBody ReportVo vo) {
        return new ReturnObject(ReturnNo.CREATED, reports.submit(id, vo.reason(), user));
    }
}
