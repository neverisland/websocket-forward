package cn.yang.websocket.forward.repository;

import cn.yang.websocket.forward.entity.SocketSession;
import cn.yang.websocket.forward.exception.SessionNotExistException;
import io.netty.channel.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * web socket 对话的仓储层
 *
 * @author : QingHai
 */
@Repository
public class SocketSessionRepoImpl implements SocketSessionRepo {

    private static final Logger logger = LoggerFactory.getLogger(SocketSessionRepoImpl.class);

    private static final Map<String, SocketSession> SOCKET_SESSION_MAP = new ConcurrentHashMap<>();


    /**
     * 添加socket会话
     *
     * @param mark            连接唯一标识
     * @param frontendChannel 前端通道
     * @param forwardChannel  转发服务端通道
     */
    @Override
    public void add(String mark, Channel frontendChannel, Channel forwardChannel) {
        if (isExistByMark(mark)) {
            logger.error("Mark[{}] session is exist, execution override.", mark);
        }
        // 新增对话
        SOCKET_SESSION_MAP.put(mark, new SocketSession(mark, frontendChannel, forwardChannel));
        logger.info("add [{}] session success.", mark);
    }

    /**
     * 校验当前设备会话是否存在
     *
     * @param mark 连接唯一标识
     * @return 是否存在
     */
    @Override
    public Boolean isExistByMark(String mark) {
        SocketSession socketSession = SOCKET_SESSION_MAP.get(mark);
        return socketSession != null;
    }

    /**
     * 获取前端通道
     *
     * @param mark 连接唯一标识
     * @return 前端通道
     */
    @Override
    public Channel getFrontendChannelByMark(String mark) throws SessionNotExistException {
        SocketSession socketSession = SOCKET_SESSION_MAP.get(mark);
        if (socketSession != null) {
            return socketSession.getFrontendChannel();
        }
        throw new SessionNotExistException("current session[" + mark + "]not exist");
    }

    /**
     * 获取后端频道
     *
     * @param mark 连接唯一标识
     * @return 转发服务端通道
     */
    public Channel getForwardChannelByMark(String mark) throws SessionNotExistException {
        SocketSession socketSession = SOCKET_SESSION_MAP.get(mark);
        if (socketSession != null) {
            return socketSession.getForwardChannel();
        }
        throw new SessionNotExistException("current session[" + mark + "]not exist");
    }

    /**
     * 删除socket会话
     *
     * @param mark 连接唯一标识
     */
    @Override
    public void remove(String mark) {
        // 认证失败的时候,异常断开,mark有可能为空
        if (!StringUtils.hasLength(mark)) {
            return;
        }
        SocketSession socketSession = SOCKET_SESSION_MAP.get(mark);
        if (socketSession != null) {
            // 断开连接
            Channel backendChannel = socketSession.getForwardChannel();
            if (backendChannel != null && backendChannel.isOpen()) {
                backendChannel.close();
            }

            Channel frontendChannel = socketSession.getFrontendChannel();
            if (frontendChannel != null && frontendChannel.isOpen()) {
                frontendChannel.close();
            }

            // 移除通道
            SOCKET_SESSION_MAP.remove(mark);
            logger.info("delete mark[{}]session success.", mark);
        }
    }
}
