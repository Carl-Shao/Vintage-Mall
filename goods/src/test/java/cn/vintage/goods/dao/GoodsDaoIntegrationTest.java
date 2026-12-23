package cn.vintage.goods.dao;

import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.GoodsTestApplication;
import cn.vintage.goods.dao.bo.Product;
import cn.vintage.goods.dao.bo.ProductDetail;
import cn.vintage.goods.mapper.jpa.CategoryPoMapper;
import cn.vintage.goods.mapper.mongo.ProductDetailPoMapper;
import cn.vintage.goods.mapper.po.CategoryPo;
import cn.vintage.goods.mapper.po.ProductDetailPo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(classes = GoodsTestApplication.class)
@ActiveProfiles("test")
@Transactional
class GoodsDaoIntegrationTest {

    @Autowired
    private ProductDao products;

    @Autowired
    private CategoryDao categories;

    @Autowired
    private FavoriteDao favorites;

    @Autowired
    private ReportDao reports;

    @Autowired
    private JdbcTemplate jdbc;

    @MockBean
    private StringRedisTemplate redis;

    @MockBean
    private ProductDetailPoMapper documents;

    @MockBean
    private cn.vintage.goods.mapper.mongo.FootprintPoMapper footprintDocuments;

    @MockBean
    private MongoTemplate mongo;

    private final UserDto seller = new UserDto(9L, "seller", 0);

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setup() {
        jdbc.update("delete from goods_report");
        jdbc.update("delete from goods_favorite");
        jdbc.update("delete from goods_product");
        jdbc.update("delete from goods_category");
        jdbc.update("insert into goods_category(id,name,pid,sort_order,deleted) values(0,'公共父类',-1,0,0)");
        jdbc.update("insert into goods_category(id,name,pid,sort_order,deleted) values(1,'教科书',0,1,0)");
        jdbc.update("insert into goods_category(id,name,pid,sort_order,deleted) values(101,'经济学教材',1,1,0)");

        var ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        when(ops.getBit(anyString(), anyLong())).thenReturn(false);
        when(ops.setBit(anyString(), anyLong(), anyBoolean())).thenReturn(false);
        when(documents.insert(any(ProductDetailPo.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Product onshelf(long id, long sellerId, long categoryId, String title, long price) {
        var p = new Product();
        p.setId(id);
        p.setSellerId(sellerId);
        p.setCategoryId(categoryId);
        p.setTitle(title);
        p.setPrice(price);
        p.setStatus(Product.ONSHELF);
        p.setConditionLevel(2);
        p.setDeliveryType(3);
        p.setFreightFee(0L);
        p.setViews(0);
        return p;
    }

    @Test
    void productSaveSearchAndDetailRoundTrip() {
        var product = onshelf(0L, 9L, 101L, "经济学教材 九成新", 500L);
        product.setId(null);
        products.replaceDetail(product, new ProductDetail(null, List.of("img1"), "描述", Map.of("k", "v")));
        products.save(product, seller);
        assertNotNull(product.getId());
        assertNotNull(product.getObjectId());

        var loaded = products.current(product.getId());
        assertEquals("经济学教材 九成新", loaded.getTitle());
        assertEquals(PageRequest.of(0, 10), PageRequest.of(0, 10));

        when(documents.findById(product.getObjectId()))
                .thenReturn(Optional.of(new ProductDetailPo(product.getObjectId(), List.of("img1"), "描述", Map.of("k", "v"))));
        var detail = products.detail(loaded);
        assertTrue(detail.isPresent());
        assertEquals("描述", detail.get().description());

        var byKeyword = products.search(null, null, "经济学", null, null, null, null, true, PageRequest.of(0, 10));
        assertEquals(1, byKeyword.size());
        var byParentCategory = products.search(null, 1L, null, null, null, null, null, true, PageRequest.of(0, 10));
        assertEquals(1, byParentCategory.size());
        assertTrue(products.search(999L, null, null, null, null, null, null, true, PageRequest.of(0, 10)).isEmpty());
        assertTrue(products.search(null, null, "不存在的词", null, null, null, null, true, PageRequest.of(0, 10)).isEmpty());
    }

    @Test
    void categoryTreeAndLeafCheckAgainstDatabase() {
        var tree = categories.tree();
        assertEquals(1, tree.size());
        assertEquals(1, tree.get(0).children().size());
        assertEquals(Long.valueOf(101L), tree.get(0).children().get(0).id());

        assertDoesNotThrow(() -> categories.requireLeaf(101L));
        assertThrows(cn.vintage.core.exception.BusinessException.class, () -> categories.requireLeaf(1L));
    }

    @Test
    void favoriteAddIsIdempotentAndReportLifecyclePersists() {
        var product = onshelf(0L, 9L, 101L, "教材", 500L);
        product.setId(null);
        products.save(product, seller);

        var first = favorites.add(seller, product.getId());
        var second = favorites.add(seller, product.getId());
        assertEquals(first.id(), second.id());
        assertEquals(1, favorites.list(9L, PageRequest.of(0, 10)).size());
        favorites.remove(9L, product.getId());
        assertTrue(favorites.list(9L, PageRequest.of(0, 10)).isEmpty());

        var report = reports.submit(seller, product.getId(), "虚假描述");
        assertEquals(0, report.status());
        var resolved = reports.resolve(report.id(), true, seller);
        assertEquals(1, resolved.status());
        assertEquals(1, reports.list(PageRequest.of(0, 10)).size());
    }
}
