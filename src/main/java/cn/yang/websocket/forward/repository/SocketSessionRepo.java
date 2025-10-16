package cn.yang.websocket.forward.repository;

import cn.yang.websocket.forward.exception.SessionNotExistException;
import io.netty.channel.Channel;


/**
 * @author : QingHai
 */
public interface SocketSessionRepo {

    /**
     * 添加socket会话
     *
     * @param mark            连接唯一标识
     * @param frontendChannel 前端通道
     * @param forwardChannel  转发服务端通道
     */
    void add(String mark, Channel frontendChannel, Channel forwardChannel);

    /**
     * 校验当前设备会话是否存在
     *
     * @param mark 连接唯一标识
     * @return 是否存在
     */
    Boolean isExistByMark(String mark);

    /**
     * 获取前端通道
     *
     * @param mark 连接唯一标识
     * @return 前端通道
     */
    Channel getFrontendChannelByMark(String mark) throws SessionNotExistException;

    /**
     * 获取后端频道
     *
     * @param mark 连接唯一标识
     * @return 转发服务端通道
     */
    Channel getForwardChannelByMark(String mark) throws SessionNotExistException;

    /**
     * 删除socket会话
     *
     * @param mark 连接唯一标识
     */
    void remove(String mark);
}
