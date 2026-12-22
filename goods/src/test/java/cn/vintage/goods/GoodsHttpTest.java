package cn.vintage.goods;

import cn.vintage.core.aop.*;
import cn.vintage.core.util.JwtHelper;
import cn.vintage.goods.controller.*;
import cn.vintage.goods.service.*;
import org.junit.jupiter.api.*;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GoodsHttpTest {
    private final ProductService products = mock(ProductService.class);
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

    @BeforeEach void setup() {
        var categories = mock(CategoryService.class);
        var reports = mock(ReportService.class);
        mvc = MockMvcBuilders.standaloneSetup(proxy(new AdminGoodsController(categories, products, reports)),
                proxy(new ProductController(products, mock(FavoriteService.class), reports)),
                proxy(new UnAuthorizedController(categories, products, jwt)))
                .setControllerAdvice(new ControllerExceptionHandler()).build();
    }

    @Test void adminAuthorizationUsesTheLevelFromTheToken() throws Exception {
        mvc.perform(put("/admin/products/2/ban")).andExpect(status().isUnauthorized());
        mvc.perform(put("/admin/products/2/ban").header("authorization", jwt.createToken(7L, "seller", 0, 60)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(products);
        mvc.perform(put("/admin/products/2/ban").header("authorization", jwt.createToken(1L, "admin", 1, 60)))
                .andExpect(status().isOk());
        verify(products).ban(eq(2L), argThat(u -> u.getId() == 1 && u.getUserLevel() == 1));
    }

    @Test void anonymousAndLoggedInViewsHaveDifferentFootprintIdentities() throws Exception {
        mvc.perform(get("/products/2")).andExpect(status().isOk());
        mvc.perform(get("/products/2").header("authorization", jwt.createToken(7L, "buyer", 0, 60)))
                .andExpect(status().isOk());
        verify(products).detail(2L, null);
        verify(products).detail(2L, 7L);
    }

    @Test void incompleteListingIsRejectedBeforePersistence() throws Exception {
        mvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON).content("{}")
                .header("authorization", jwt.createToken(7L, "seller", 0, 60))).andExpect(status().isBadRequest());
        verifyNoInteractions(products);
    }
}
