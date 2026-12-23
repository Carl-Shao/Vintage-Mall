package cn.vintage.goods;

import cn.vintage.core.model.dto.PageDto;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.dao.FavoriteDao;
import cn.vintage.goods.dao.FootprintDao;
import cn.vintage.goods.dao.ProductDao;
import cn.vintage.goods.dao.ReportDao;
import cn.vintage.goods.dao.bo.Favorite;
import cn.vintage.goods.dao.bo.Footprint;
import cn.vintage.goods.dao.bo.Product;
import cn.vintage.goods.dao.bo.Report;
import cn.vintage.goods.service.FavoriteService;
import cn.vintage.goods.service.ReportService;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GoodsFavoriteReportServiceTest {

    @Test
    void favoriteAddLocksProductAndReturnsRow() {
        var favorites = mock(FavoriteDao.class);
        var products = mock(ProductDao.class);
        var service = new FavoriteService(favorites, products, mock(FootprintDao.class));
        var user = new UserDto(7L, "buyer", 0);
        when(favorites.add(user, 9L)).thenReturn(new Favorite(3L, 7L, 9L));

        var dto = service.add(user, 9L);

        verify(products).lock(9L);
        assertEquals(Long.valueOf(3L), dto.id());
        assertEquals(Long.valueOf(9L), dto.productId());
    }

    @Test
    void footprintHistoryMapsViewedAt() {
        var footprints = mock(FootprintDao.class);
        var service = new FavoriteService(mock(FavoriteDao.class), mock(ProductDao.class), footprints);
        var viewedAt = Instant.parse("2026-12-22T10:00:00Z");
        when(footprints.list(eq(7L), any(Pageable.class)))
                .thenReturn(List.of(new Footprint("7_9", 7L, 9L, viewedAt)));

        PageDto<?> page = service.history(7L, 1, 10);
        assertEquals(1, page.getList().size());
        verify(footprints).list(eq(7L), any(Pageable.class));
    }

    @Test
    void listMapsReportRows() {
        var reports = mock(ReportDao.class);
        var service = new ReportService(reports, mock(ProductDao.class));
        when(reports.list(any(Pageable.class))).thenReturn(List.of(new Report(1L, 9L, 7L, "虚假描述", 0)));

        var page = service.list(1, 10);

        assertEquals(1, page.getList().size());
        assertEquals(1L, page.getList().get(0).id());
        assertEquals(9L, page.getList().get(0).productId());
        assertEquals(0, page.getList().get(0).status());
    }

    @Test
    void upheldReportBansProductAndRejectedReportDoesNot() {
        var reports = mock(ReportDao.class);
        var products = mock(ProductDao.class);
        var service = new ReportService(reports, products);
        var admin = new UserDto(1L, "admin", 1);

        when(reports.submit(any(), eq(9L), eq("虚假描述"))).thenReturn(new Report(1L, 9L, 7L, "虚假描述", 0));
        var submitted = service.submit(9L, "虚假描述", new UserDto(7L, "buyer", 0));
        verify(products).lock(9L);
        assertEquals(0, submitted.status());

        var product = new Product();
        product.setId(9L);
        product.setSellerId(2L);
        when(reports.resolve(1L, true, admin)).thenReturn(new Report(1L, 9L, 7L, "虚假描述", 1));
        when(products.lockIncludingDeleted(9L)).thenReturn(product);
        var handled = service.handle(1L, true, admin);
        assertEquals(1, handled.status());
        assertEquals(Product.BANNED, product.getStatus());
        verify(products).save(product, admin);

        when(reports.resolve(2L, false, admin)).thenReturn(new Report(2L, 9L, 7L, "虚假描述", 2));
        var rejected = service.handle(2L, false, admin);
        assertEquals(2, rejected.status());
        verify(products, times(1)).lockIncludingDeleted(anyLong());
    }
}
