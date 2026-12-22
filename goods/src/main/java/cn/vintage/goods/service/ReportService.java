package cn.vintage.goods.service;

import cn.vintage.core.model.dto.*;
import cn.vintage.goods.dao.*;
import cn.vintage.goods.dao.bo.Report;
import cn.vintage.goods.service.dto.ReportDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportService {
    private final ReportDao reports;
    private final ProductDao products;

    private ReportDto dto(Report r) { return new ReportDto(r.id(), r.productId(), r.reporterId(), r.reason(), r.status()); }

    @Transactional
    public ReportDto submit(Long id, String reason, UserDto actor) {
        products.lock(id);
        return dto(reports.submit(actor, id, reason));
    }

    @Transactional
    public ReportDto handle(Long id, boolean upheld, UserDto admin) {
        var report = reports.resolve(id, upheld, admin);
        if (upheld) {
            var p = products.lockIncludingDeleted(report.productId());
            if (!p.isDeleted()) {
                p.ban();
                products.save(p, admin);
            }
        }
        return dto(report);
    }

    public PageDto<ReportDto> list(int page, int size) {
        return new PageDto<>(reports.list(PageRequest.of(page - 1, size)).stream().map(this::dto).toList(), page, size);
    }
}
