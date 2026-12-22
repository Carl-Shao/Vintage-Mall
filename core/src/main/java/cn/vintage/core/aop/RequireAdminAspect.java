package cn.vintage.core.aop;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * @author Qi Shao
 * @date 2026/12/22
 *
 */
@Aspect
@Component
@Order(21)
public class RequireAdminAspect {
    @Around("cn.vintage.core.aop.CommonPointCuts.requireAdminAnnotation()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        for (Object arg : joinPoint.getArgs()) {
            if (arg instanceof UserDto user) {
                if (user.getUserLevel() == null || user.getUserLevel() != 1) {
                    throw new BusinessException(ReturnNo.AUTH_NO_RIGHT);
                }
                return joinPoint.proceed();
            }
        }
        throw new BusinessException(ReturnNo.AUTH_NO_RIGHT);
    }
}
