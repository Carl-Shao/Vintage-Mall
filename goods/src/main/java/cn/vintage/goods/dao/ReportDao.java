package cn.vintage.goods.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.dao.bo.Report;
import cn.vintage.goods.mapper.jpa.ReportPoMapper;
import cn.vintage.goods.mapper.po.ReportPo;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class ReportDao {
    private final ReportPoMapper mapper;

    private Report domain(ReportPo po) {
        return new Report(po.getId(), po.getProductId(), po.getReporterId(), po.getReason(), po.getStatus());
    }

    public Report submit(UserDto actor, Long product, String reason) {
        var po = new ReportPo();
        po.setProductId(product);
        po.setReporterId(actor.getId());
        po.setCreatorId(actor.getId());
        po.setCreatorName(actor.getName());
        po.setReason(reason);
        po.setStatus(0);
        return domain(mapper.save(po));
    }

    public Report resolve(Long id, boolean upheld, UserDto actor) {
        var po = mapper.lock(id).orElseThrow(() -> new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "举报不存在"));
        var report = domain(po).resolve(upheld);
        po.setStatus(report.status());
        po.setModifierId(actor.getId());
        po.setModifierName(actor.getName());
        return report;
    }

    public List<Report> list(Pageable page) { return mapper.findByDeletedFalseOrderByIdDesc(page).stream().map(this::domain).toList(); }
}
