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
public class MessageVo {
    @NotNull(message = "receiverId不能为空")
    private Long receiverId;

    private Long productId;

    @NotBlank(message = "content不能为空")
    private String content;
}
