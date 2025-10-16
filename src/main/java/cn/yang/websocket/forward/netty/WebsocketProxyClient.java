package cn.yang.websocket.forward.netty;

import cn.yang.websocket.forward.config.properties.WebSocketForwardProperties;
import cn.yang.websocket.forward.enums.AttributeKeyEnums;
import cn.yang.websocket.forward.exception.SessionOperationException;
import cn.yang.websocket.forward.handler.ForwardClientWebSocketHandler;
import cn.yang.websocket.forward.repository.SocketSessionRepo;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.http.DefaultHttpHeaders;
import io.netty.handler.codec.http.HttpClientCodec;
import io.netty.handler.codec.http.HttpHeaders;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.websocketx.WebSocketClientHandshaker;
import io.netty.handler.codec.http.websocketx.WebSocketClientHandshakerFactory;
import io.netty.handler.codec.http.websocketx.WebSocketClientProtocolHandler;
import io.netty.handler.codec.http.websocketx.WebSocketVersion;
import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import javax.net.ssl.SSLException;
import java.net.URI;

/**
 * 转发的代理服务 客户端
 *
 * @author : QingHai
 */
@Component
public class WebsocketProxyClient {

    private static final Logger logger = LoggerFactory.getLogger(WebsocketProxyClient.class);

    private final NioEventLoopGroup clientGroup;

    private final SocketSessionRepo socketSessionRepo;

    private final WebSocketForwardProperties webSocketForwardProperties;

    private final URI FORWARD_SERVER_WEBSOCKET_URI;

    public WebsocketProxyClient(NioEventLoopGroup clientGroup, SocketSessionRepo socketSessionRepo, WebSocketForwardProperties webSocketForwardProperties) {
        this.clientGroup = clientGroup;
        this.socketSessionRepo = socketSessionRepo;
        this.webSocketForwardProperties = webSocketForwardProperties;
        this.FORWARD_SERVER_WEBSOCKET_URI = URI.create(webSocketForwardProperties.getForwardServerConfig().getWebSocketPath());
    }

    /**
     * 创建远程WebSocket连接，新增至仓储层管理
     *
     * @param frontendChannel 前端输入通道
     * @param mark            连接唯一标识
     * @throws SessionOperationException 创建失败异常
     */
    public void createForwardClient(@NotNull(message = "frontendChannel is not null") Channel frontendChannel, @NotBlank(message = "mark is not null") String mark) throws SessionOperationException {
        logger.info("[{}]开始在服务器和转发服务器之间建立连接.", mark);
        if (frontendChannel == null) {
            return;
        }
        SslContext sslCtx;
        try {
            sslCtx = SslContextBuilder.forClient().build();
        } catch (SSLException e) {
            logger.error("服务器和转发服务器之间的连接失败，WebSocket客户端的SSL上下文创建失败", e);
            throw new SessionOperationException("服务器和代理服务器之间的连接失败");
        }

        // 设置请求头
        HttpHeaders headers = new DefaultHttpHeaders();
        if (!CollectionUtils.isEmpty(webSocketForwardProperties.getForwardServerConfig().getHeaders())) {
            for (WebSocketForwardProperties.HeaderConfig header : webSocketForwardProperties.getForwardServerConfig().getHeaders()) {
                headers.set(header.getName(), header.getValue());
            }
        }

        WebSocketClientHandshaker handshaker = WebSocketClientHandshakerFactory.newHandshaker(
                FORWARD_SERVER_WEBSOCKET_URI, WebSocketVersion.V13, null, true, headers, webSocketForwardProperties.getMaxFrameSize());

        Bootstrap bootstrap = new Bootstrap();
        bootstrap.group(clientGroup)
                .channel(NioSocketChannel.class)
                .handler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) {
                        ChannelPipeline p = ch.pipeline();
                        p.addLast(sslCtx.newHandler(ch.alloc(), FORWARD_SERVER_WEBSOCKET_URI.getHost(), FORWARD_SERVER_WEBSOCKET_URI.getPort() == -1 ? 443 : FORWARD_SERVER_WEBSOCKET_URI.getPort()));
                        p.addLast(new HttpClientCodec());
                        p.addLast(new HttpObjectAggregator(8192));
                        p.addLast(new WebSocketClientProtocolHandler(handshaker, true));
                        p.addLast(new ForwardClientWebSocketHandler(socketSessionRepo, webSocketForwardProperties.getTranscodingOpusConfig()));
                    }
                });


        ChannelFuture cf = bootstrap.connect(FORWARD_SERVER_WEBSOCKET_URI.getHost(), FORWARD_SERVER_WEBSOCKET_URI.getPort() == -1 ? 443 : FORWARD_SERVER_WEBSOCKET_URI.getPort());
        // 监听连接
        cf.addListener((ChannelFutureListener) future -> {
            if (!future.isSuccess()) {
                logger.error("[{}]无法在服务器和代理服务器之间建立连接[{}]", mark, FORWARD_SERVER_WEBSOCKET_URI, future.cause());
                closePairedChannels(frontendChannel, cf.channel());
            } else {
                successConnectHandler(mark, frontendChannel, cf.channel());
            }
        });
    }

    /**
     * 成功的处理
     *
     * @param mark            连接唯一标识
     * @param frontendChannel 前端通道
     * @param backendChannel  后端通道
     */
    private void successConnectHandler(String mark, Channel frontendChannel, Channel backendChannel) {
        logger.info("[{}]已成功在服务器和代理服务器之间建立连接。", mark);
        // 成功了的话,新增连接通道
        socketSessionRepo.add(mark, frontendChannel, backendChannel);
        backendChannel.attr(AttributeKeyEnums.MARK).set(mark);
        // 不监听连接,使用处理器进行监听
        // 监听关闭连接
//        backendChannel.closeFuture().addListener((ChannelFutureListener) f -> {
//            socketSessionRepo.remove(backendChannel.attr(AttributeKeyEnums.MARK).get());
//        });
        // 监听关闭连接
//        frontendChannel.closeFuture().addListener((ChannelFutureListener) f -> {
//            socketSessionRepo.remove(frontendChannel.attr(AttributeKeyEnums.MARK).get());
//        });
    }

    /**
     * 关闭通道
     *
     * @param frontendChannel 前端通道
     * @param forwardChannel  转发服务端通道(client连接)
     */
    public static void closePairedChannels(Channel frontendChannel, Channel forwardChannel) {
        if (frontendChannel == null) return;
        try {
            if (frontendChannel.isOpen()) {
                frontendChannel.close();
            }
            if (forwardChannel != null && forwardChannel.isOpen()) {
                forwardChannel.close();
            }
        } catch (Exception ex) {
            logger.error("关闭通道前端通道:[{}],代理通道:[{}]异常", frontendChannel.id().asShortText(), forwardChannel.id().asShortText(), ex);
        } finally {
            if (frontendChannel.isOpen()) {
                frontendChannel.close();
            }
        }
    }
}
