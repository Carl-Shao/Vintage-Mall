package cn.vintage.goods;

import cn.vintage.core.aop.*;
import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.util.JwtHelper;
import cn.vintage.goods.controller.*;
import cn.vintage.goods.service.*;
import cn.vintage.goods.service.dto.SimpleProductDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GoodsControllerHttpFullTest {
    private final ProductService products = mock(ProductService.class);
    private final CategoryService categories = mock(CategoryService.class);
    private final FavoriteService favorites = mock(FavoriteService.class);
    private final ReportService reports = mock(ReportService.class);
    private final OrderStockService stock = mock(OrderStockService.class);
    private final JwtHelper jwt = new JwtHelper();
    private MockMvc mvc;

    private Object proxy(Object controller) {
        var aop = new AspectJProxyFactory(controller);
        var response = new ControllerAspect();
        ReflectionTestUtils.setField(response, "default_page_size", 10);
        ReflectionTestUtils.setField(response, "max_page_size", 100);
        aop.addAspect(new AuditAspect());
        aop.addAspect(new RequireAdminAspect());
        aop.addAspect(response);
        return aop.getProxy();
    }

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(
                        proxy(new AdminGoodsController(categories, products, reports)),
                        proxy(new ProductController(products, favorites, reports)),
                        proxy(new UnAuthorizedController(categories, products, jwt)),
                        new InternalGoodsController(products, stock))
                .setControllerAdvice(new ControllerExceptionHandler()).build();
    }

    private String user() { return jwt.createToken(7L, "seller", 0, 60); }
    private String admin() { return jwt.createToken(1L, "admin", 1, 60); }

    @Test
    void adminCategoryEndpointsDelegate() throws Exception {
        mvc.perform(post("/admin/categories").header("authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"教材\",\"pid\":0,\"sortOrder\":1}"))
                .andExpect(status().isCreated());
        mvc.perform(put("/admin/categories/5").header("authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"教材2\",\"pid\":1,\"sortOrder\":2}"))
                .andExpect(status().isOk());
        mvc.perform(delete("/admin/categories/5").header("authorization", admin()))
                .andExpect(status().isOk());
        mvc.perform(get("/admin/reports").header("authorization", admin())).andExpect(status().isOk());
        mvc.perform(put("/admin/reports/3").header("authorization", admin()).param("upheld", "true"))
                .andExpect(status().isOk());

        verify(categories).save(isNull(), any(), any());
        verify(categories).save(eq(5L), any(), any());
        verify(categories).delete(eq(5L), any());
        verify(reports).list(1, 10);
        verify(reports).handle(eq(3L), eq(true), any());
    }

    @Test
    void adminCategoryValidationRejectsBlankName() throws Exception {
        mvc.perform(post("/admin/categories").header("authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \",\"pid\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errno").value(3));
        verifyNoInteractions(categories);
    }

    @Test
    void productOwnerEndpointsDelegate() throws Exception {
        mvc.perform(post("/products").header("authorization", user())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"categoryId":101,"title":"教材","price":500,"conditionLevel":2,
                                 "deliveryType":1,"freightFee":0,"images":["i"],"description":"d"}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(put("/products/8").header("authorization", user())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"新标题\"}"))
                .andExpect(status().isOk());
        mvc.perform(delete("/products/8").header("authorization", user())).andExpect(status().isOk());
        mvc.perform(put("/products/8/onshelf").header("authorization", user())).andExpect(status().isOk());
        mvc.perform(put("/products/8/offshelf").header("authorization", user())).andExpect(status().isOk());
        mvc.perform(get("/users/self/products").header("authorization", user())).andExpect(status().isOk());
        mvc.perform(post("/products/8/favorite").header("authorization", user())).andExpect(status().isOk());
        mvc.perform(delete("/products/8/favorite").header("authorization", user())).andExpect(status().isOk());
        mvc.perform(get("/users/self/favorites").header("authorization", user())).andExpect(status().isOk());
        mvc.perform(get("/users/self/footprints").header("authorization", user())).andExpect(status().isOk());
        mvc.perform(delete("/users/self/footprints/8").header("authorization", user())).andExpect(status().isOk());
        mvc.perform(post("/products/8/reports").header("authorization", user())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"虚假\"}"))
                .andExpect(status().isCreated());

        verify(products).publish(any(), any());
        verify(products).shelf(eq(8L), eq(true), any());
        verify(products).shelf(eq(8L), eq(false), any());
        verify(products).list(eq(7L), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), eq("newest"), eq(1), eq(10), eq(false));
        verify(favorites).add(any(), eq(8L));
        verify(favorites).remove(7L, 8L);
        verify(favorites).list(7L, 1, 10);
        verify(favorites).history(7L, 1, 10);
        verify(favorites).forget(7L, 8L);
        verify(reports).submit(eq(8L), eq("虚假"), any());
    }

    @Test
    void publicEndpointsAndBadToken() throws Exception {
        mvc.perform(get("/categories")).andExpect(status().isOk());
        mvc.perform(get("/products").param("keyword", "教材").param("sort", "priceAsc"))
                .andExpect(status().isOk());
        mvc.perform(get("/products/8")).andExpect(status().isOk());
        mvc.perform(get("/products/8").header("authorization", "garbage"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errno").value(ReturnNo.AUTH_INVALID_JWT.getErrNo()));

        verify(products).detail(8L, null);
        verify(categories).getTree();
    }

    @Test
    void internalGoodsEndpointsDelegate() throws Exception {
        when(stock.reserve(any())).thenReturn(new SimpleProductDto(8L, 9L, 101L, "教材", 500L, "i", 4, 2, 1, 0L));
        mvc.perform(post("/internal/products/8/lock").param("orderSn", "VM-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(8));
        mvc.perform(post("/internal/products/8/sold").param("orderSn", "VM-1"))
                .andExpect(status().isOk());
        mvc.perform(get("/internal/products/8")).andExpect(status().isOk());

        verify(stock).complete(any());
        verify(products).internal(8L);
    }

    @Test
    void controllerAdviceMapsMalformedJsonAndTypeMismatchToFieldInvalid() throws Exception {
        mvc.perform(post("/products").header("authorization", user())
                        .contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errno").value(ReturnNo.FIELD_NOTVALID.getErrNo()));
        mvc.perform(get("/products").param("minPrice", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errno").value(ReturnNo.FIELD_NOTVALID.getErrNo()));
    }

    @Test
    void controllerAdviceMapsBusinessExceptionStatus() throws Exception {
        when(products.internal(9L)).thenThrow(new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "商品不存在"));
        mvc.perform(get("/internal/products/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errmsg").value("商品不存在"));
    }
}
