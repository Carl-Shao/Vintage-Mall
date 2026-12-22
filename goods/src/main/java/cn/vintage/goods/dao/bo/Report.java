package cn.vintage.goods.dao.bo;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;

public record Report(Long id, Long productId, Long reporterId, String reason, int status) {
    public Report resolve(boolean upheld) {
        if (status != 0) throw new BusinessException(ReturnNo.STATENOTALLOW, "举报已处理");
        return new Report(id, productId, reporterId, reason, upheld ? 1 : 2);
    }
}
