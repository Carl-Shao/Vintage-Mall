//School of Informatics Xiamen University, GPL-3.0 license
package cn.vintage.core.aop;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;

@Aspect
public class CommonPointCuts {

    @Pointcut("execution(public cn.vintage.core.model.ReturnObject cn.vintage..controller..*.*(..))")
    public void controllers() {
    }

    @Pointcut("execution(public * cn.vintage..dao..*.*(..))")
    public void daos(){

    }

    @Pointcut("@annotation(cn.vintage.core.aop.Audit)")
    public void auditAnnotation() {
    }

    @Pointcut("@annotation(cn.vintage.core.aop.RequireAdmin)")
    public void requireAdminAnnotation() {
    }
}
