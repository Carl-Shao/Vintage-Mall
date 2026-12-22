package cn.vintage.order.dao.openfeign;

import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.order.dao.openfeign.dto.AddressDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient("user-service")
public interface UserDao {
    @GetMapping("/internal/users/{id}/addresses/{addressId}")
    InternalReturnObject<AddressDto> address(@PathVariable("id") Long id, @PathVariable("addressId") Long addressId);
}
