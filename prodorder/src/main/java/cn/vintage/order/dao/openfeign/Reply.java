package cn.vintage.order.dao.openfeign;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.*;

public final class Reply {
    private Reply() {}
    public static <T> T check(InternalReturnObject<T> reply) {
        if (reply == null || reply.getErrno() == null) throw new BusinessException(ReturnNo.INTERNAL_SERVER_ERR);
        if (reply.getErrno() != 0 && reply.getErrno() != ReturnNo.CREATED.getErrNo()) {
            var code = ReturnNo.getByCode(reply.getErrno());
            throw new BusinessException(code == null ? ReturnNo.INTERNAL_SERVER_ERR : code, reply.getErrmsg());
        }
        return reply.getData();
    }
}
