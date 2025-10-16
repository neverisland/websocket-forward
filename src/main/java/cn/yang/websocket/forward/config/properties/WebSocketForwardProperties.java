package cn.yang.websocket.forward.config.properties;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @author : QingHai
 */
@Component
@ConfigurationProperties(prefix = "websocket.forward")
public class WebSocketForwardProperties {

    /**
     * 是否开启 Opus 转码
     */
    private TranscodingOpusConfigProperties transcodingOpusConfig;

    /**
     * 本地服务端配置
     */
    private LocalServerConfigProperties localServerConfig;

    /**
     * 转发服务端配置
     */
    private ForwardServerConfig forwardServerConfig;

    /**
     * 最大帧大小
     */
    private Integer maxFrameSize = 1024 * 1024 * 8;

    public WebSocketForwardProperties() {
        this.transcodingOpusConfig = new TranscodingOpusConfigProperties();
        this.localServerConfig = new LocalServerConfigProperties();
        this.forwardServerConfig = new ForwardServerConfig();
    }

    public TranscodingOpusConfigProperties getTranscodingOpusConfig() {
        return transcodingOpusConfig;
    }

    public void setTranscodingOpusConfig(TranscodingOpusConfigProperties transcodingOpusConfig) {
        this.transcodingOpusConfig = transcodingOpusConfig;
    }

    public LocalServerConfigProperties getLocalServerConfig() {
        return localServerConfig;
    }

    public void setLocalServerConfig(LocalServerConfigProperties localServerConfig) {
        this.localServerConfig = localServerConfig;
    }

    public ForwardServerConfig getForwardServerConfig() {
        return forwardServerConfig;
    }

    public void setForwardServerConfig(ForwardServerConfig forwardServerConfig) {
        this.forwardServerConfig = forwardServerConfig;
    }

    public Integer getMaxFrameSize() {
        return maxFrameSize;
    }

    public void setMaxFrameSize(Integer maxFrameSize) {
        this.maxFrameSize = maxFrameSize;
    }

    @Override
    public String toString() {
        return "WebSocketForwardProperties{" +
                "transcodingOpusConfig=" + transcodingOpusConfig +
                ", localServerConfig=" + localServerConfig +
                ", forwardServerConfig=" + forwardServerConfig +
                ", maxFrameSize=" + maxFrameSize +
                '}';
    }

    public static class ForwardServerConfig {

        /**
         * 转发 → 服务端 WebSocket 路径
         */
        private String webSocketPath;

        /**
         * 转发请求头
         */
        private List<HeaderConfig> headers;

        public String getWebSocketPath() {
            return webSocketPath;
        }

        public void setWebSocketPath(String webSocketPath) {
            this.webSocketPath = webSocketPath;
        }

        public List<HeaderConfig> getHeaders() {
            return headers;
        }

        public void setHeaders(List<HeaderConfig> headers) {
            this.headers = headers;
        }
    }

    public static class HeaderConfig {
        /**
         * 请求头名称
         */
        @NotBlank(message = "header name is not null")
        private String name;

        /**
         * 请求头值
         */
        @NotBlank(message = "header value is not null")
        private String value;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }
    }

    public static class LocalServerConfigProperties {

        /**
         * websocket服务端启动端口
         */
        private Integer serverPort = 8090;

        /**
         * websocket服务端启动路径
         */
        private String websocketPath = "/ws";

        public Integer getServerPort() {
            return serverPort;
        }

        public void setServerPort(Integer serverPort) {
            this.serverPort = serverPort;
        }

        public String getWebsocketPath() {
            return websocketPath;
        }

        public void setWebsocketPath(String websocketPath) {
            this.websocketPath = websocketPath;
        }

    }

    public static class TranscodingOpusConfigProperties {

        /**
         * 是否开启 Opus 转码
         */
        private Boolean enableTranscodingOpus = false;

        /**
         * 解码 Opus 转码采样率 (例如 48000)
         */
        private Integer decodeSampleRate = 48000;

        /**
         * 解码 Opus 声道数 (1=单声道, 2=立体声)
         */
        private Integer decodeChannels = 1;

        /**
         * 解码 Opus 每帧时长 (ms)，常见 20ms/40ms/60ms
         */
        private Integer decodeFrameDurationMs = 60;

        /**
         * 加码 Opus 转码采样率 (例如 48000)
         */
        private Integer encodeSampleRate = 48000;

        /**
         * 加码 Opus 声道数 (1=单声道, 2=立体声)
         */
        private Integer encodeChannels = 1;

        /**
         * 加码 Opus 每帧时长 (ms)，常见 20ms/40ms/60ms
         */
        private Integer encodeFrameDurationMs = 60;

        public Boolean getEnableTranscodingOpus() {
            return enableTranscodingOpus;
        }

        public void setEnableTranscodingOpus(Boolean enableTranscodingOpus) {
            this.enableTranscodingOpus = enableTranscodingOpus;
        }

        public Integer getDecodeSampleRate() {
            return decodeSampleRate;
        }

        public void setDecodeSampleRate(Integer decodeSampleRate) {
            this.decodeSampleRate = decodeSampleRate;
        }

        public Integer getDecodeChannels() {
            return decodeChannels;
        }

        public void setDecodeChannels(Integer decodeChannels) {
            this.decodeChannels = decodeChannels;
        }

        public Integer getDecodeFrameDurationMs() {
            return decodeFrameDurationMs;
        }

        public void setDecodeFrameDurationMs(Integer decodeFrameDurationMs) {
            this.decodeFrameDurationMs = decodeFrameDurationMs;
        }

        public Integer getEncodeSampleRate() {
            return encodeSampleRate;
        }

        public void setEncodeSampleRate(Integer encodeSampleRate) {
            this.encodeSampleRate = encodeSampleRate;
        }

        public Integer getEncodeChannels() {
            return encodeChannels;
        }

        public void setEncodeChannels(Integer encodeChannels) {
            this.encodeChannels = encodeChannels;
        }

        public Integer getEncodeFrameDurationMs() {
            return encodeFrameDurationMs;
        }

        public void setEncodeFrameDurationMs(Integer encodeFrameDurationMs) {
            this.encodeFrameDurationMs = encodeFrameDurationMs;
        }

    }
}

