package cn.vintage.order.dao.openfeign;

import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.order.dao.openfeign.dto.ProductDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient("goods-service")
public interface GoodsDao {
    @GetMapping("/internal/products/{id}")
    InternalReturnObject<ProductDto> find(@PathVariable("id") Long id);
    @PostMapping("/internal/products/{id}/lock")
    InternalReturnObject<ProductDto> lock(@PathVariable("id") Long id, @RequestParam("orderSn") String sn);
    @PostMapping("/internal/products/{id}/sold")
    InternalReturnObject<Void> sold(@PathVariable("id") Long id, @RequestParam("orderSn") String sn);
}
