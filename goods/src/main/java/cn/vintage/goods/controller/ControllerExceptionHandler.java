package cn.vintage.goods.controller;

import cn.vintage.core.aop.ControllerAspect;
import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.ReturnObject;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.util.stream.Collectors;

@RestControllerAdvice(basePackages = "cn.vintage.goods.controller")
public class ControllerExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ReturnObject> businessException(BusinessException e) {
        return ResponseEntity.status(ControllerAspect.httpStatus(e.getErrno()))
                .body(new ReturnObject(e.getErrno(), e.getMessage()));
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ReturnObject> invalidFields(BindException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .collect(Collectors.joining("；"));
        return ResponseEntity.badRequest().body(new ReturnObject(ReturnNo.FIELD_NOTVALID, message));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ReturnObject> invalidRequest() {
        return ResponseEntity.badRequest().body(new ReturnObject(ReturnNo.FIELD_NOTVALID, "请求参数格式错误"));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ReturnObject> uploadTooLarge() {
        return ResponseEntity.badRequest().body(new ReturnObject(ReturnNo.IMG_SIZE_EXCEED, "单张图片不能超过 10MB"));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ReturnObject> missingUploadFile() {
        return ResponseEntity.badRequest().body(new ReturnObject(ReturnNo.PARAMETER_MISSED, "缺少必要参数：file"));
    }
}
