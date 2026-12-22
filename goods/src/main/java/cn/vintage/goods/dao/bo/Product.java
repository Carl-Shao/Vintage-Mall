package cn.vintage.goods.dao.bo;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.controller.vo.ProductModVo;
import cn.vintage.goods.service.dto.SimpleProductDto;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class Product {
    public static final int BANNED = 0, OFFSHELF = 1, ONSHELF = 2, SOLD = 3, LOCKED = 4;
    private Long id;
    private Long sellerId;
    private Long categoryId;
    private String title;
    private Long price;
    private Long originalPrice;
    private Integer conditionLevel;
    private Integer deliveryType;
    private Long freightFee;
    private String place;
    private Long regionId;
    private String coverImage;
    private Integer status;
    private String objectId;
    private Integer views;
    private boolean deleted;

    private void owner(UserDto actor) {
        if (!sellerId.equals(actor.getId())) throw new BusinessException(ReturnNo.RESOURCE_ID_OUTSCOPE, "只能操作自己发布的商品");
    }

    private void requireMutable() {
        if (status != ONSHELF && status != OFFSHELF) throw stateError();
    }

    public void edit(UserDto actor, ProductModVo vo) {
        owner(actor);
        requireMutable();
        if ((vo.title() != null && vo.title().isBlank()) || (vo.description() != null && vo.description().isBlank())) {
            throw new BusinessException(ReturnNo.FIELD_NOTVALID, "标题和描述不能为空白");
        }
        if (vo.title() != null) title = vo.title();
        if (vo.price() != null) price = vo.price();
        if (vo.originalPrice() != null) originalPrice = vo.originalPrice();
        if (vo.categoryId() != null) categoryId = vo.categoryId();
        if (vo.conditionLevel() != null) conditionLevel = vo.conditionLevel();
        if (vo.deliveryType() != null) deliveryType = vo.deliveryType();
        if (vo.freightFee() != null) freightFee = vo.freightFee();
        if (vo.place() != null) place = vo.place();
        if (vo.regionId() != null) regionId = vo.regionId();
        if (vo.images() != null) coverImage = vo.images().get(0);
    }

    public void shelf(UserDto actor, boolean on) {
        owner(actor);
        requireMutable();
        status = on ? ONSHELF : OFFSHELF;
    }

    public void delete(UserDto actor) {
        owner(actor);
        requireMutable();
        deleted = true;
    }

    public void ban() { status = BANNED; }

    public void reserve() {
        if (deleted || status != ONSHELF) throw stateError();
        status = LOCKED;
    }

    public void completeSale() {
        if (status == BANNED || status == SOLD) return;
        if (status != LOCKED) throw stateError();
        status = SOLD;
    }

    public void restoreQuantity() {
        if (status == LOCKED || status == SOLD) status = ONSHELF;
    }

    private BusinessException stateError() {
        return new BusinessException(ReturnNo.STATENOTALLOW, "商品当前状态不允许此操作");
    }

    public SimpleProductDto summary() {
        return new SimpleProductDto(id, sellerId, categoryId, title, price, coverImage, status, conditionLevel, deliveryType, freightFee);
    }
}
