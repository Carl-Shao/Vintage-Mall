package cn.vintage.order.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.util.JwtHelper;
import cn.vintage.order.OrderTestApplication;
import cn.vintage.order.dao.bo.Order;
import cn.vintage.order.mapper.jpa.OrderPoMapper;
import cn.vintage.order.mapper.po.OrderPo;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = OrderTestApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReviewIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired OrderPoMapper orders;
    @Autowired JdbcTemplate jdbc;
    @MockBean RocketMQTemplate mq;
    private OrderPo order;
    private final String buyer = token(11L);
    private final String seller = token(22L);

    private String token(long userId) {
        return new JwtHelper().createToken(userId, "user" + userId, 0, 60);
    }

    @BeforeEach
    void setup() {
        order = new OrderPo();
        order.setOrderSn("VM-REVIEW");
        order.setBuyerId(11L);
        order.setSellerId(22L);
        order.setProductId(42L);
        order.setProductName("教材");
        order.setConditionLevel(2);
        order.setDeliveryType(1);
        order.setGoodsPrice(500L);
        order.setExpressFee(0L);
        order.setTotalPrice(500L);
        order.setGmtCreate(Instant.now());
        order.setStatus(Order.COMPLETE);
        orders.saveAndFlush(order);
    }

    @AfterEach
    void cleanup() {
        jdbc.update("delete from review where order_id = ?", order.getId());
        orders.deleteById(order.getId());
    }

    private ResultActions submit(String token, String json) throws Exception {
        return mvc.perform(post("/orders/{id}/review", order.getId()).header("authorization", token)
                .contentType("application/json").content(json));
    }

    @Test
    void bothMayReviewAndEachReceivesOnlyTheOtherReview() throws Exception {
        submit(buyer, "{\"rating\":5,\"content\":\"准时\"}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.reviewerRole").value(1));
        submit(seller, "{\"rating\":1}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.reviewerRole").value(2));

        mvc.perform(get("/users/22/reviews")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list.length()").value(1))
                .andExpect(jsonPath("$.data.list[0].reviewerId").value(11))
                .andExpect(jsonPath("$.data.list[0].content").value("准时"));
        mvc.perform(get("/users/11/reviews")).andExpect(jsonPath("$.data.list.length()").value(1))
                .andExpect(jsonPath("$.data.list[0].reviewerId").value(22));
        mvc.perform(get("/users/33/reviews")).andExpect(jsonPath("$.data.list").isEmpty());
        jdbc.update("update review set deleted = 1 where order_id = ? and reviewer_role = 1", order.getId());
        mvc.perform(get("/users/22/reviews")).andExpect(jsonPath("$.data.list").isEmpty());
        submit(buyer, "{\"rating\":3}").andExpect(jsonPath("$.errno").value(ReturnNo.STATENOTALLOW.getErrNo()));
    }

    @Test
    void requiresAuthenticatedParticipantCompletedOrderAndValidInput() throws Exception {
        mvc.perform(post("/orders/{id}/review", order.getId()).contentType("application/json").content("{\"rating\":5}"))
                .andExpect(status().isUnauthorized());
        submit(token(33L), "{\"rating\":5}").andExpect(status().isForbidden());
        for (String invalid : List.of("{}", "{\"rating\":0}", "{\"rating\":6}",
                "{\"rating\":4,\"content\":\"" + "文".repeat(1001) + "\"}")) {
            submit(buyer, invalid).andExpect(status().isBadRequest());
        }
        order.setStatus(Order.DELIVERED);
        orders.saveAndFlush(order);
        submit(buyer, "{\"rating\":4}").andExpect(jsonPath("$.errno").value(ReturnNo.STATENOTALLOW.getErrNo()));
        order.setDeleted(true);
        orders.saveAndFlush(order);
        submit(buyer, "{\"rating\":4}").andExpect(status().isNotFound());
        assertEquals(0, reviewCount());
    }

    @Test
    void databaseEnforcesOneReviewPerOrderAndRole() throws Exception {
        submit(buyer, "{\"rating\":5}").andExpect(status().isCreated());
        assertThrows(DuplicateKeyException.class, () -> jdbc.update("""
                insert into review (order_id, reviewer_role, rating, deleted, gmt_create, gmt_modified)
                values (?, 1, 3, false, current_timestamp, current_timestamp)
                """, order.getId()));
    }

    @Test
    void concurrentSubmissionsBySamePartyCreateOneReview() throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        try {
            var start = new CyclicBarrier(2);
            Callable<Integer> attempt = () -> {
                start.await(10, TimeUnit.SECONDS);
                var response = submit(buyer, "{\"rating\":5}").andReturn().getResponse();
                return json.readTree(response.getContentAsByteArray()).get("errno").intValue();
            };
            var first = pool.submit(attempt);
            var second = pool.submit(attempt);
            var codes = List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS));
            assertTrue(codes.contains(ReturnNo.CREATED.getErrNo()));
            assertTrue(codes.contains(ReturnNo.STATENOTALLOW.getErrNo()));
            assertEquals(1, reviewCount());
        } finally {
            pool.shutdownNow();
        }
    }

    private int reviewCount() {
        return jdbc.queryForObject("select count(*) from review where order_id = ?", Integer.class, order.getId());
    }
}
