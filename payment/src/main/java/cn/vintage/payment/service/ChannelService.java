package cn.vintage.payment.service;

import cn.vintage.core.model.ReturnObject;
import cn.vintage.core.model.dto.PageDto;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.payment.dao.ChannelDao;
import cn.vintage.payment.dao.bo.Channel;
import cn.vintage.payment.service.dto.SimpleChannelDto;
import com.github.pagehelper.PageInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static cn.vintage.core.util.Common.createPageObj;

/**
 * 支付渠道服务 (平台渠道, C2C 无用户签约渠道)
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ChannelService {

    private final ChannelDao channelDao;

    /**
     * 修改支付渠道的状态
     * @param channelId 支付渠道ID
     * @param valid 修改的状态
     * @param user 登录用户
     */
    public ReturnObject updateChannelStatus(Long channelId, Byte valid, UserDto user) {
        Channel channel = channelDao.findById(channelId);
        channel.setStatus(valid);
        return channelDao.saveById(channel, user);
    }

    /**
     * 获得有效的支付渠道
     * @param page 页码
     * @param pageSize 页大小
     */
    public PageDto<SimpleChannelDto> retrieveValidChannel(Integer page, Integer pageSize) {
        PageInfo<Channel> channelPageInfo = channelDao.retrieveValid(page, pageSize);
        return createPageObj(channelPageInfo, SimpleChannelDto.class);
    }
}
