package cn.vintage.payment.service.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FullPayTransDto {

    private Long id;

    private String outNo;

    private String transNo;

    private Long amount;


    private LocalDateTime successTime;

    private Long buyerId;

    private SimpleChannelDto channel;

    private Byte status;

    private LocalDateTime timeBegin;

    private LocalDateTime timeExpire;

    private SimpleUserDto creator;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;

    private SimpleUserDto modifier;
}