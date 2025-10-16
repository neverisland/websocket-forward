package cn.yang.websocket.forward.utils;

import io.github.jaredmdobson.concentus.OpusApplication;
import io.github.jaredmdobson.concentus.OpusEncoder;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * @author : QingHai
 */
public class OpusByteBufEncoder {

    private static final Logger logger = LoggerFactory.getLogger(OpusByteBufEncoder.class);

    private final OpusEncoder encoder;

    private final int frameSize;

    private final int channels;

    /**
     * 构造解码器（之后可以传递入参）
     *
     * @param sampleRate      采样率 (例如 48000)
     * @param channels        声道数 (1=单声道, 2=立体声)
     * @param frameDurationMs 每帧时长 (ms)，常见 20ms/40ms/60ms
     */
    public OpusByteBufEncoder(int sampleRate, int channels, int frameDurationMs) {
        try {
            this.encoder = new OpusEncoder(sampleRate, channels, OpusApplication.OPUS_APPLICATION_AUDIO);
        } catch (Exception e) {
            logger.error("Initialize OpusByteBufEncoder exception", e);
            throw new RuntimeException("Failed to initialize OpusByteBufEncoder", e);
        }
        this.channels = channels;
        this.frameSize = sampleRate * frameDurationMs / 1000;
    }


    /**
     * 将 PCM ByteBuf 转为 Opus 帧列表
     *
     * @param pcmBuf PCM 原始音频 (16-bit little endian)
     * @return List<ByteBuf> 每帧一个 Opus 编码结果
     */
    public List<ByteBuf> encodePcmToOpus(ByteBuf pcmBuf) {
        if (pcmBuf == null || !pcmBuf.isReadable()) {
            logger.warn("Input PCM data is empty or unreadable");
            return Collections.emptyList();
        }

        List<ByteBuf> frames = new ArrayList<>();
        int bytesPerFrame = frameSize * channels * 2; // 16-bit PCM: 每采样点2字节

        try {
            // 临时缓冲区：PCM 帧字节
            byte[] pcmFrameBytes = new byte[bytesPerFrame];
            // PCM 采样点缓冲区（short）
            short[] pcmSamples = new short[frameSize * channels];
            // OPUS 编码输出缓冲区（足够大）
            byte[] opusBuffer = new byte[8192];

            // 循环读取完整帧
            while (pcmBuf.isReadable(bytesPerFrame)) {
                pcmBuf.readBytes(pcmFrameBytes);

                // 转换 byte[] → short[] (小端序)
                for (int i = 0; i < pcmSamples.length; i++) {
                    int low = pcmFrameBytes[2 * i] & 0xFF;
                    int high = (pcmFrameBytes[2 * i + 1] << 8) & 0xFF00;
                    pcmSamples[i] = (short) (low | high);
                }

                // 编码为 OPUS
                int encodedLen = encoder.encode(pcmSamples, 0, frameSize, opusBuffer, 0, opusBuffer.length);

                if (encodedLen <= 0) {
                    logger.warn("OPUS Encoding returns non positive length: {}", encodedLen);
                    continue;
                }

                // 使用 copiedBuffer 确保每帧数据独立
                ByteBuf opusFrame = Unpooled.copiedBuffer(opusBuffer, 0, encodedLen).retain();
                frames.add(opusFrame);
            }

            // 处理尾部不足一帧的数据（补零）
            if (pcmBuf.isReadable()) {
                int remainingBytes = pcmBuf.readableBytes();
                byte[] lastFrameBytes = new byte[bytesPerFrame]; // 初始化为0

                // 只复制剩余有效数据，其余保持0（补零）
                pcmBuf.readBytes(lastFrameBytes, 0, remainingBytes);

                // 转换 byte[] → short[]
                for (int i = 0; i < pcmSamples.length; i++) {
                    int idx = 2 * i;
                    if (idx + 1 < remainingBytes) {
                        int low = lastFrameBytes[idx] & 0xFF;
                        int high = (lastFrameBytes[idx + 1] << 8) & 0xFF00;
                        pcmSamples[i] = (short) (low | high);
                    } else {
                        pcmSamples[i] = 0; // 明确补零
                    }
                }

                // 编码尾帧
                int encodedLen = encoder.encode(pcmSamples, 0, frameSize, opusBuffer, 0, opusBuffer.length);

                if (encodedLen > 0) {
                    // 使用 copiedBuffer
                    ByteBuf opusFrame = Unpooled.copiedBuffer(opusBuffer, 0, encodedLen).retain();
                    frames.add(opusFrame);
                } else {
                    logger.warn("Tail frame OPUS encoding failed, length: {}", encodedLen);
                }
            }

            logger.debug("PCM → OPUS Encoding completed, generating {} frames in total", frames.size());

        } catch (Exception e) {
            logger.error("PCM -> OPUS Encoding exception", e);
            // 可选：释放已分配的 ByteBuf 避免内存泄漏
            frames.forEach(ByteBuf::release);
            frames.clear();
        }

        return frames;
    }
}
