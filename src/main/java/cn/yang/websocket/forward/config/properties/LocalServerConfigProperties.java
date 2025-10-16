package cn.yang.websocket.forward.config.properties;

/**
 * @author : QingHai
 */
public class LocalServerConfigProperties {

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

    @Override
    public String toString() {
        return "LocalServerConfigProperties{" +
                "serverPort=" + serverPort +
                ", websocketPath='" + websocketPath + '\'' +
                '}';
    }
}
