package cn.vintage.order;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.order.controller.vo.DeliverVo;
import cn.vintage.order.controller.vo.OrderVo;
import cn.vintage.order.dao.bo.Order;
import cn.vintage.order.dao.openfeign.dto.AddressDto;
import cn.vintage.order.dao.openfeign.dto.ProductDto;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class OrderValidationCoverageTest {
    private final UserDto buyer = new UserDto(1L, "buyer", 0);
    private final UserDto seller = new UserDto(2L, "seller", 0);
    private final UserDto admin = new UserDto(3L, "admin", 1);
    private final Instant now = Instant.parse("2026-12-22T00:00:00Z");

    private ProductDto product(long price, long freight, int deliveryType) {
        return new ProductDto(9L, seller.getId(), "教材", price, "image", 2, 2, deliveryType, freight);
    }

    private AddressDto address(long id) {
        return new AddressDto(id, 3L, "校区", "3栋", "张同学", "123");
    }

    private OrderVo vo(int deliveryType, Long addressId, String place) {
        return new OrderVo(9L, deliveryType, addressId, place, null);
    }

    @Test
    void createRejectsInvalidProductBuyerDeliveryOrAmount() {
        var offline = new ProductDto(9L, seller.getId(), "教材", 500L, "image", 1, 2, 3, 0L);
        assertErrno(ReturnNo.STATENOTALLOW, () -> Order.create("s", offline,
                buyer.getId(), vo(1, null, "南门"), address(7L), now));
        assertErrno(ReturnNo.STATENOTALLOW, () -> Order.create("s", product(500L, 0L, 3),
                buyer.getId(), new OrderVo(10L, 1, null, "南门", null), address(7L), now));

        var ownProduct = new ProductDto(9L, buyer.getId(), "教材", 500L, "image", 2, 2, 3, 0L);
        assertErrno(ReturnNo.STATENOTALLOW, () -> Order.create("s", ownProduct,
                buyer.getId(), vo(1, null, "南门"), address(7L), now));

        assertErrno(ReturnNo.STATENOTALLOW, () -> Order.create("s", product(500L, 0L, 1),
                buyer.getId(), vo(2, 7L, null), address(7L), now));
        assertErrno(ReturnNo.STATENOTALLOW, () -> Order.create("s", product(500L, 0L, 3),
                buyer.getId(), new OrderVo(9L, 3, 7L, null, null), address(7L), now));

        assertErrno(ReturnNo.STATENOTALLOW, () -> Order.create("s", product(-1L, 0L, 3),
                buyer.getId(), vo(1, null, "南门"), address(7L), now));
        assertErrno(ReturnNo.STATENOTALLOW, () -> Order.create("s", product(500L, -1L, 3),
                buyer.getId(), vo(1, null, "南门"), address(7L), now));

        var nullPrice = new ProductDto(9L, seller.getId(), "教材", null, "image", 2, 2, 3, 0L);
        assertErrno(ReturnNo.STATENOTALLOW, () -> Order.create("s", nullPrice,
                buyer.getId(), vo(1, null, "南门"), address(7L), now));
    }

    @Test
    void createRejectsMissingPlaceOrMismatchedAddress() {
        assertErrno(ReturnNo.FIELD_NOTVALID, () -> Order.create("s", product(500L, 0L, 3),
                buyer.getId(), vo(1, null, null), address(7L), now));
        assertErrno(ReturnNo.FIELD_NOTVALID, () -> Order.create("s", product(500L, 0L, 3),
                buyer.getId(), vo(1, null, "   "), address(7L), now));
        assertErrno(ReturnNo.FIELD_NOTVALID, () -> Order.create("s", product(500L, 0L, 3),
                buyer.getId(), vo(2, 7L, null), null, now));
        assertErrno(ReturnNo.FIELD_NOTVALID, () -> Order.create("s", product(500L, 0L, 3),
                buyer.getId(), vo(2, 8L, null), address(7L), now));
    }

    @Test
    void paymentRequiresOwnerOpenUnpaidOrderAndMatchingAmount() {
        var order = Order.create("s", product(500L, 0L, 3), buyer.getId(), vo(1, null, "南门"), address(7L), now);

        assertErrno(ReturnNo.RESOURCE_ID_OUTSCOPE, () -> order.checkPayer(seller, now));

        var expired = Order.create("s", product(500L, 0L, 3), buyer.getId(), vo(1, null, "南门"), address(7L), now);
        assertErrno(ReturnNo.STATENOTALLOW, () -> expired.checkPayer(buyer, now.plusSeconds(901)));

        assertErrno(ReturnNo.FIELD_NOTVALID, () -> order.confirmPayment(null, 500L));
        assertErrno(ReturnNo.FIELD_NOTVALID, () -> order.confirmPayment(0L, 500L));
        assertErrno(ReturnNo.FIELD_NOTVALID, () -> order.confirmPayment(10L, 499L));

        order.confirmPayment(10L, 500L);
        assertErrno(ReturnNo.STATENOTALLOW, () -> order.checkPayer(buyer, now));
    }

    @Test
    void deliverAndConfirmReceiptEnforceOwnershipStateAndTracking() {
        var order = Order.create("s", product(500L, 0L, 3), buyer.getId(), vo(2, 7L, null), address(7L), now);
        assertErrno(ReturnNo.RESOURCE_ID_OUTSCOPE, () -> order.deliver(buyer, new DeliverVo("t", null)));
        assertErrno(ReturnNo.STATENOTALLOW, () -> order.deliver(seller, new DeliverVo("t", null)));

        order.confirmPayment(10L, 500L);
        assertErrno(ReturnNo.FIELD_NOTVALID, () -> order.deliver(seller, new DeliverVo(" ", null)));
        assertErrno(ReturnNo.FIELD_NOTVALID, () -> order.deliver(seller, new DeliverVo(null, null)));
        assertErrno(ReturnNo.STATENOTALLOW, () -> order.confirmReceipt(buyer));

        var faceToFace = Order.create("s", product(500L, 0L, 3), buyer.getId(), vo(1, null, "南门"), address(7L), now);
        faceToFace.confirmPayment(11L, 500L);
        faceToFace.deliver(seller, new DeliverVo("ignored", "handoff"));
        assertEquals(Order.DELIVERED, faceToFace.getStatus());
        faceToFace.confirmReceipt(buyer);
        assertEquals(Order.COMPLETE, faceToFace.getStatus());
    }

    @Test
    void cancelRequiresParticipantOnlyOnceAndForceCancelRequiresAdmin() {
        var order = Order.create("s", product(500L, 0L, 3), buyer.getId(), vo(1, null, "南门"), address(7L), now);

        assertErrno(ReturnNo.RESOURCE_ID_OUTSCOPE, () -> order.cancel(new UserDto(9L, "other", 0)));
        assertErrno(ReturnNo.RESOURCE_ID_OUTSCOPE, () -> order.forceCancel(new UserDto(9L, "other", 0)));
        assertTrue(order.cancel(buyer));
        assertFalse(order.cancel(buyer));
        assertFalse(order.forceCancel(admin));
    }

    private void assertErrno(ReturnNo expected, Runnable action) {
        var ex = assertThrows(BusinessException.class, action::run);
        assertEquals(expected, ex.getErrno());
    }
}
