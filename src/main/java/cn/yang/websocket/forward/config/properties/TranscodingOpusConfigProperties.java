package cn.yang.websocket.forward.config.properties;

/**
 * 转码opus ↔ pem 配置
 *
 * @author : QingHai
 */
public class TranscodingOpusConfigProperties {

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

    @Override
    public String toString() {
        return "TranscodingOpusConfigProperties{" +
                "enableTranscodingOpus=" + enableTranscodingOpus +
                ", decodeSampleRate=" + decodeSampleRate +
                ", decodeChannels=" + decodeChannels +
                ", decodeFrameDurationMs=" + decodeFrameDurationMs +
                ", encodeSampleRate=" + encodeSampleRate +
                ", encodeChannels=" + encodeChannels +
                ", encodeFrameDurationMs=" + encodeFrameDurationMs +
                '}';
    }
}
