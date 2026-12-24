package cn.vintage.goods.controller;

import cn.vintage.core.aop.Audit;
import cn.vintage.core.aop.LoginUser;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.ReturnObject;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.service.ImageStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping(produces = "application/json;charset=UTF-8")
public class UploadController {

    private final ImageStorageService images;

    @Audit
    @PostMapping(value = "/uploads", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ReturnObject upload(@LoginUser UserDto user, @RequestParam("file") MultipartFile file) {
        return new ReturnObject(ReturnNo.CREATED, Map.of("url", images.store(file, user.getId())));
    }
}
