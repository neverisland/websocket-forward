package cn.yang.websocket.forward.config.properties;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

/**
 * @author : QingHai
 */
public class ForwardServerConfigProperties {

    /**
     * 转发 → 服务端 WebSocket 路径
     */
    @NotBlank(message = "forward server websocket path is not null")
    private String forwardServerWebSocketPath;

    /**
     * 转发请求头
     */
    private List<HeaderConfig> headers;

    public String getForwardServerWebSocketPath() {
        return forwardServerWebSocketPath;
    }

    public void setForwardServerWebSocketPath(String forwardServerWebSocketPath) {
        this.forwardServerWebSocketPath = forwardServerWebSocketPath;
    }

    public List<HeaderConfig> getHeaders() {
        return headers;
    }

    public void setHeaders(List<HeaderConfig> headers) {
        this.headers = headers;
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

    @Override
    public String toString() {
        return "ForwardServerConfigProperties{" +
                "forwardServerWebSocketPath='" + forwardServerWebSocketPath + '\'' +
                ", headers=" + headers +
                '}';
    }
}
