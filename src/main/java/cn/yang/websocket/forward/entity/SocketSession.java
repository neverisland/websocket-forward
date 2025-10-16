package cn.yang.websocket.forward.entity;

import io.netty.channel.Channel;

/**
 * @author : QingHai
 */
public class SocketSession {

    /**
     * 唯一标识
     */
    private String mark;

    /**
     * 前端通道（客户端连接）
     */
    private Channel frontendChannel;

    /**
     * 转发服务端通道(client连接)
     */
    private Channel forwardChannel;

    public SocketSession(String mark, Channel frontendChannel, Channel forwardChannel) {
        this.mark = mark;
        this.frontendChannel = frontendChannel;
        this.forwardChannel = forwardChannel;
    }

    public String getMark() {
        return mark;
    }

    public void setMark(String mark) {
        this.mark = mark;
    }

    public Channel getFrontendChannel() {
        return frontendChannel;
    }

    public void setFrontendChannel(Channel frontendChannel) {
        this.frontendChannel = frontendChannel;
    }

    public Channel getForwardChannel() {
        return forwardChannel;
    }

    public void setForwardChannel(Channel forwardChannel) {
        this.forwardChannel = forwardChannel;
    }

    @Override
    public String toString() {
        return "SocketSession{" +
                "mark='" + mark + '\'' +
                ", frontendChannel=" + frontendChannel +
                ", forwardChannel=" + forwardChannel +
                '}';
    }
}
