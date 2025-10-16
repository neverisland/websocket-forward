package cn.yang.websocket.forward.handler;

import cn.yang.websocket.forward.config.properties.WebSocketForwardProperties;
import cn.yang.websocket.forward.enums.AttributeKeyEnums;
import cn.yang.websocket.forward.exception.SessionNotExistException;
import cn.yang.websocket.forward.repository.SocketSessionRepo;
import cn.yang.websocket.forward.utils.OpusByteBufDecoder;
import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 代理客户端消息处理程序
 *
 * @author : QingHai
 */
public class ForwardClientWebSocketHandler extends SimpleChannelInboundHandler<WebSocketFrame> {

    private static final Logger logger = LoggerFactory.getLogger(ForwardClientWebSocketHandler.class);

    private final SocketSessionRepo socketSessionRepo;

    private final Boolean enableTranscodingOpus;

    private final OpusByteBufDecoder opusByteBufDecoder;

    public ForwardClientWebSocketHandler(SocketSessionRepo socketSessionRepo, WebSocketForwardProperties.TranscodingOpusConfigProperties transcodingOpusConfigProperties) {
        this.socketSessionRepo = socketSessionRepo;

        // 解码信息配置
        this.enableTranscodingOpus = transcodingOpusConfigProperties.getEnableTranscodingOpus();
        this.opusByteBufDecoder = new OpusByteBufDecoder(transcodingOpusConfigProperties.getDecodeSampleRate(), transcodingOpusConfigProperties.getDecodeChannels(), transcodingOpusConfigProperties.getDecodeFrameDurationMs());
    }

    /**
     * 代理客户端连接完成
     *
     * @param ctx 上下文
     */
    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        logger.info("[{}]服务器和代理服务器之间的连接已建立.", ctx.channel().attr(AttributeKeyEnums.MARK));
        ctx.fireChannelActive();
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, WebSocketFrame frame) {

        String mark = ctx.channel().attr(AttributeKeyEnums.MARK).get();
        // 处理文本消息,转发
        if (frame instanceof TextWebSocketFrame) {
            handlerText(mark, (TextWebSocketFrame) frame);
        } else if (frame instanceof BinaryWebSocketFrame) {
            // 处理二进制音频,解码转发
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
        ByteBuf byteBuf = enableTranscodingOpus ? opusByteBufDecoder.decodeToPcm(opusFrame) : opusFrame.retain();
        try {
            Channel backendChannel = socketSessionRepo.getFrontendChannelByMark(mark);
            if (backendChannel != null && backendChannel.isActive()) {
                backendChannel.writeAndFlush(new BinaryWebSocketFrame(byteBuf));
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
            Channel backendChannel = socketSessionRepo.getFrontendChannelByMark(mark);
            String text = frame.text();
            logger.info("接收和转发代理服务器[{}]连接发送的数据：[{}]", mark, text);
            if (backendChannel != null && backendChannel.isActive()) {
                backendChannel.writeAndFlush(new TextWebSocketFrame(frame.text())).addListener(future -> {
                    if (!future.isSuccess()) {
                        logger.error("转发代理服务器连接[{}]的文本数据[{}]失败：", mark, text, future.cause());
                    } else {
                        logger.debug("[{}]已成功转发代理服务器连接的文本数据[{}]", mark, text);
                    }
                });
            }
        } catch (SessionNotExistException e) {
            logger.error("[{}]连接数据不存在,转发代理服务器文本数据失败", mark);
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        String mark = ctx.channel().attr(AttributeKeyEnums.MARK).get();
        logger.info("[{}]代理服务器已与服务器断开连接.", mark);
        socketSessionRepo.remove(mark);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        String mark = ctx.channel().attr(AttributeKeyEnums.MARK).get();
        logger.error("[{}]服务器和代理服务器之间的连接遇到异常（异常断开连接/协议异常/业务逻辑异常)", mark, cause);
        socketSessionRepo.remove(mark);
    }
}
