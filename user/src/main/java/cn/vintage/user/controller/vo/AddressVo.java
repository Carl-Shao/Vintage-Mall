package cn.vintage.user.controller.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AddressVo {
    @NotNull(message = "regionId不能为空")
    private Long regionId;

    @NotBlank(message = "addressDetail不能为空")
    private String addressDetail;

    @NotBlank(message = "consignee不能为空")
    private String consignee;

    @NotBlank(message = "mobile不能为空")
    private String mobile;
}
