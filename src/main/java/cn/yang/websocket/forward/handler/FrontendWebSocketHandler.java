package cn.yang.websocket.forward.handler;

import cn.yang.websocket.forward.config.properties.WebSocketForwardProperties;
import cn.yang.websocket.forward.enums.AttributeKeyEnums;
import cn.yang.websocket.forward.exception.SessionNotExistException;
import cn.yang.websocket.forward.exception.SessionOperationException;
import cn.yang.websocket.forward.netty.WebsocketProxyClient;
import cn.yang.websocket.forward.repository.SocketSessionRepo;
import cn.yang.websocket.forward.utils.OpusByteBufEncoder;
import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.CollectionUtils;

import java.util.List;

/**
 * 前端 服务端处理器
 *
 * @author : QingHai
 */
public class FrontendWebSocketHandler extends SimpleChannelInboundHandler<WebSocketFrame> {

    private static final Logger logger = LoggerFactory.getLogger(FrontendWebSocketHandler.class);

    private final OpusByteBufEncoder opusByteBufEncoder;

    private final WebsocketProxyClient websocketProxyClient;

    private final SocketSessionRepo socketSessionRepo;

    private final Boolean enableTranscodingOpus;

    public FrontendWebSocketHandler(SocketSessionRepo socketSessionRepo, WebsocketProxyClient websocketProxyClient, WebSocketForwardProperties webSocketForwardProperties) {
        this.socketSessionRepo = socketSessionRepo;
        this.websocketProxyClient = websocketProxyClient;
        WebSocketForwardProperties.TranscodingOpusConfigProperties transcodingOpusConfigProperties = webSocketForwardProperties.getTranscodingOpusConfig();
        this.enableTranscodingOpus = transcodingOpusConfigProperties.getEnableTranscodingOpus();
        this.opusByteBufEncoder = new OpusByteBufEncoder(transcodingOpusConfigProperties.getEncodeSampleRate(), transcodingOpusConfigProperties.getEncodeChannels(), transcodingOpusConfigProperties.getEncodeFrameDurationMs());
    }

    /**
     * 连接已建立，需要创建连接代理WebSocket客户端，并绑定
     */
    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof WebSocketServerProtocolHandler.HandshakeComplete) {
            // 获取写入的mark,创建WebSocket客户端
            String mark = ctx.channel().attr(AttributeKeyEnums.MARK).get();
            try {
                websocketProxyClient.createForwardClient(ctx.channel(), mark);
            } catch (SessionOperationException sessionOperationException) {
                if (ctx.channel().isOpen()) {
                    ctx.channel().close();
                    return;
                }
            }
        }
        super.userEventTriggered(ctx, evt);
    }

    /**
     * 处理客户端发送的数据
     *
     * @param ctx   通知
     * @param frame 数据
     */
    @Override
    protected void channelRead0(ChannelHandlerContext ctx, WebSocketFrame frame) {
        String mark = ctx.channel().attr(AttributeKeyEnums.MARK).get();
        // 处理文本消息,转发
        if (frame instanceof TextWebSocketFrame) {
            handlerText(mark, (TextWebSocketFrame) frame);
        } else if (frame instanceof BinaryWebSocketFrame) {
            // 处理二进制音频,加码转发
            handlerAudio(mark, (BinaryWebSocketFrame) frame);
        } else if (frame instanceof CloseWebSocketFrame) {
            socketSessionRepo.remove(mark);
        } else if (frame instanceof PingWebSocketFrame) {
            ctx.channel().writeAndFlush(new PongWebSocketFrame(frame.content().retain()));
        }
    }

    /**
     * 处理音频信息
     *
     * @param mark  会话唯一标识
     * @param frame 二进制音频数据
     */
    public void handlerAudio(String mark, BinaryWebSocketFrame frame) {
        ByteBuf opusFrame = frame.content();
        try {
            Channel backendChannel = socketSessionRepo.getForwardChannelByMark(mark);
            if (enableTranscodingOpus) {
                List<ByteBuf> byteBufList = opusByteBufEncoder.encodePcmToOpus(opusFrame);
                if (CollectionUtils.isEmpty(byteBufList)) {
                    logger.warn("Pcm->Opus 编码后无音频数据。");
                    return;
                }
                if (backendChannel != null && backendChannel.isActive()) {
                    for (ByteBuf byteBuf : byteBufList) {
                        backendChannel.writeAndFlush(new BinaryWebSocketFrame(byteBuf));
                    }
                }
            } else {
                if (backendChannel != null && backendChannel.isActive()) {
                    backendChannel.writeAndFlush(new BinaryWebSocketFrame(opusFrame.retain()));
                }
            }
        } catch (SessionNotExistException e) {
            logger.error("[{}]连接数据不存在，转发代理服务器音频数据失败", mark);
        }
    }

    /**
     * 处理文本信息
     */
    private void handlerText(String mark, TextWebSocketFrame frame) {
        try {
            Channel backendChannel = socketSessionRepo.getForwardChannelByMark(mark);
            String text = frame.text();
            logger.info("接收和转发前端[{}]连接发送的数据：[{}]", mark, text);
            if (backendChannel != null && backendChannel.isActive()) {
                backendChannel.writeAndFlush(new TextWebSocketFrame(frame.text())).addListener(future -> {
                    if (!future.isSuccess()) {
                        logger.error("转发前端连接[{}]的文本数据[{}]失败：", mark, text, future.cause());
                    } else {
                        logger.debug("[{}]已成功转发前端连接的文本数据[{}]", mark, text);
                    }
                });
            }
        } catch (SessionNotExistException e) {
            logger.error("[{}]连接数据不存在，转发前端文本数据失败", mark);
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        String mark = ctx.channel().attr(AttributeKeyEnums.MARK).get();
        logger.info("[{}]前端和服务器连接已断开。", mark);
        socketSessionRepo.remove(mark);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        String mark = ctx.channel().attr(AttributeKeyEnums.MARK).get();
        logger.error("[{}]前端和服务器之间的连接遇到异常（异常断开/协议异常/业务逻辑异常）", mark, cause);
        socketSessionRepo.remove(mark);
    }
}