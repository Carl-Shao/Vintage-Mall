package cn.vintage.goods.dao.openfeign;

import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.goods.dao.openfeign.dto.SimpleUserDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient("user-service")
public interface UserDao {
    @GetMapping("/internal/users/{id}")
    InternalReturnObject<SimpleUserDto> findById(@PathVariable("id") Long id);
}
