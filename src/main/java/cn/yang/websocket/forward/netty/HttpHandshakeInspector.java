package cn.yang.websocket.forward.netty;

import cn.yang.websocket.forward.enums.AttributeKeyEnums;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/**
 * 握手检查器，校验权限等信息
 *
 * @author : QingHai
 */
public class HttpHandshakeInspector extends SimpleChannelInboundHandler<FullHttpRequest> {

    private static final Logger logger = LoggerFactory.getLogger(WebsocketProxyServer.class);

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, FullHttpRequest req) {
        String token = req.headers().get("token");
        // 校验认证是否正常
        if (!authenticationVerification(token)) {
            logger.warn("前端连接[{}]身份验证失败,令牌： [{}]", ctx.channel().id().asShortText(), token);
            FullHttpResponse response = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, HttpResponseStatus.BAD_REQUEST);
            ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
            return;
        }
        String mark = UUID.randomUUID().toString();
        logger.info("身份验证通过[{}]，前端和服务器连接开始建立.", mark);
        ctx.channel().attr(AttributeKeyEnums.MARK).set(mark);
        ctx.fireChannelRead(req.retain());
    }

    /**
     * 校验认证是否通过
     *
     * @param token token
     * @return 是否通过
     */
    private Boolean authenticationVerification(String token) {
        // todo 校验token权限校验

        return Boolean.TRUE;
    }

    /**
     * 异常断开的时候，需要清理内存等信息
     *
     * @param ctx   连接
     * @param cause 异常信息
     */
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        logger.error("握手异常: {}", ctx.channel().id().asShortText(), cause);
        ctx.close();
    }
}