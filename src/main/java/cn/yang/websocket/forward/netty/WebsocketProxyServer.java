package cn.yang.websocket.forward.netty;

import cn.yang.websocket.forward.config.properties.WebSocketForwardProperties;
import cn.yang.websocket.forward.handler.FrontendWebSocketHandler;
import cn.yang.websocket.forward.repository.SocketSessionRepo;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.stream.ChunkedWriteHandler;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * @author : QingHai
 */
@Component
public class WebsocketProxyServer {

    private static final Logger logger = LoggerFactory.getLogger(WebsocketProxyServer.class);

    private final NioEventLoopGroup bossGroup;

    private final NioEventLoopGroup workerGroup;

    private final WebSocketForwardProperties webSocketForwardProperties;

    private final WebsocketProxyClient websocketProxyClient;

    private final SocketSessionRepo socketSessionRepo;

    public WebsocketProxyServer(NioEventLoopGroup bossGroup, NioEventLoopGroup workerGroup,
                                WebsocketProxyClient websocketProxyClient,
                                SocketSessionRepo socketSessionRepo,
                                WebSocketForwardProperties webSocketForwardProperties) {
        this.bossGroup = bossGroup;
        this.workerGroup = workerGroup;
        this.websocketProxyClient = websocketProxyClient;
        this.socketSessionRepo = socketSessionRepo;
        this.webSocketForwardProperties = webSocketForwardProperties;
    }

    @PostConstruct
    public void start() throws Exception {
        ServerBootstrap sb = new ServerBootstrap();
        sb.group(bossGroup, workerGroup)
                .channel(NioServerSocketChannel.class)
                .childHandler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) {
                        ChannelPipeline p = ch.pipeline();
                        p.addLast(new HttpServerCodec());
                        p.addLast(new HttpObjectAggregator(64 * 1024));
                        p.addLast(new ChunkedWriteHandler());
                        p.addLast(new HttpHandshakeInspector());
                        p.addLast(new WebSocketServerProtocolHandler(webSocketForwardProperties.getLocalServerConfig().getWebsocketPath(), null, true, webSocketForwardProperties.getMaxFrameSize()));
                        p.addLast(new FrontendWebSocketHandler(socketSessionRepo, websocketProxyClient, webSocketForwardProperties));
                    }
                });

        Channel ch = sb.bind(webSocketForwardProperties.getLocalServerConfig().getServerPort()).sync().channel();
        logger.info("WebSocket server startup, port: {}, path:{}, Connection path: {}", webSocketForwardProperties.getLocalServerConfig().getServerPort(),
                webSocketForwardProperties.getLocalServerConfig().getWebsocketPath(),
                "ws://0.0.0.0:" + webSocketForwardProperties.getLocalServerConfig().getServerPort() + webSocketForwardProperties.getLocalServerConfig().getWebsocketPath());
        ch.closeFuture().addListener(f -> {
            logger.error("WebSocket server abnormal stop", f.cause());
            stop();
        });
    }

    public void stop() {
        bossGroup.shutdownGracefully();
        workerGroup.shutdownGracefully();
    }

}
