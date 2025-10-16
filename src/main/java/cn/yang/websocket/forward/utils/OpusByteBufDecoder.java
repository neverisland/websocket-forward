package cn.yang.websocket.forward.utils;

import io.github.jaredmdobson.concentus.OpusDecoder;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Opus音频转码Pcm工具类
 *
 * @author : QingHai
 */
public class OpusByteBufDecoder {

    private static final Logger logger = LoggerFactory.getLogger(OpusByteBufDecoder.class);

    private final OpusDecoder decoder;

    private final int frameSize;

    private final int channels;

    /**
     * 构造解码器（之后可以传递入参）
     *
     * @param sampleRate      采样率 (例如 48000)
     * @param channels        声道数 (1=单声道, 2=立体声)
     * @param frameDurationMs 每帧时长 (ms)，常见 20ms/40ms/60ms
     */
    public OpusByteBufDecoder(int sampleRate, int channels, int frameDurationMs) {
        try {
            this.decoder = new OpusDecoder(sampleRate, channels);
        } catch (Exception e) {
            logger.error("Initialize OpusByteBufDecoder exception", e);
            throw new RuntimeException("Failed to initialize OpusByteBufDecoder", e);
        }
        this.channels = channels;
        this.frameSize = sampleRate * frameDurationMs / 1000;
    }

    /**
     * 解码一个 Opus 帧 (ByteBuf) → PCM (ByteBuf)
     *
     * @param opusFrame Opus 数据 (Netty ByteBuf)
     * @return 解码后的 PCM (Netty ByteBuf)，16bit 小端
     */
    public ByteBuf decodeToPcm(ByteBuf opusFrame) {
        byte[] frameBytes = new byte[opusFrame.readableBytes()];
        opusFrame.readBytes(frameBytes);

        short[] pcmShorts = new short[frameSize * channels];
        try {
            int decodedSamples = decoder.decode(
                    frameBytes, 0, frameBytes.length,
                    pcmShorts, 0, frameSize, false
            );

            // short[] → byte[] (小端)
            byte[] pcmBytes = new byte[decodedSamples * 2];
            for (int i = 0; i < decodedSamples; i++) {
                pcmBytes[i * 2] = (byte) (pcmShorts[i] & 0xff);
                pcmBytes[i * 2 + 1] = (byte) ((pcmShorts[i] >> 8) & 0xff);
            }

            ByteBuf buf = Unpooled.wrappedBuffer(pcmBytes);
            logger.debug("OPUS Data (Hex): {}", ByteBufUtil.hexDump(buf.slice(0, Math.min(20, buf.readableBytes()))));
            return buf;
        } catch (Exception e) {
            throw new RuntimeException("Opus Decoding failed", e);
        }
    }
}
