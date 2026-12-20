package ru.givler.mbo.cutscene;

import ru.givler.mbo.config.CutsceneConfig;

import java.io.*;
import java.util.concurrent.ArrayBlockingQueue;

/** Optional local decoder. Never accept executable paths or switches from a scene. */
public final class Mp4 implements Closeable {
    private final Process process;
    private final DataInputStream input;
    private byte[] rgb = new byte[0];
    private int width, height;

    public Mp4(File file, int fps) throws IOException {
        String path = System.getProperty("mbo.ffmpeg", System.getenv("MBO_FFMPEG"));
        // Opt-in for local Windows installations. A scene cannot supply an executable path.
        if (path == null && File.separatorChar == '\\'
                && CutsceneConfig.useKmPlayer()) {
            String programs = System.getenv("ProgramW6432");
            if (programs == null) programs = System.getenv("ProgramFiles");
            if (programs != null) path = new File(programs, "KMPlayer 64X/LAVFilters64/ffmpeg.exe").getAbsolutePath();
        }
        if (path == null || !new File(path).isAbsolute() || !new File(path).isFile())
            throw new IOException("Set MBO_FFMPEG to the absolute path to ffmpeg");
        if (!file.isFile() || fps < 1 || fps > 60) throw new IOException("Invalid MP4 file or fps");
        ProcessBuilder builder = new ProcessBuilder(path, "-nostdin", "-loglevel", "error",
                "-protocol_whitelist", "file", "-f", "mov", "-threads", "2", "-i", file.getAbsolutePath(),
                "-map", "0:v:0", "-an", "-sn", "-dn", "-vf", "fps=" + fps,
                "-f", "image2pipe", "-vcodec", "ppm", "pipe:1");
        builder.redirectError(ProcessBuilder.Redirect.INHERIT);
        process = builder.start();
        input = new DataInputStream(new BufferedInputStream(process.getInputStream(), 8192));
    }
    private int number() throws IOException {
        int value = 0;
        for (int i = 0; i < 6; i++) {
            int c = input.readUnsignedByte();
            if ((c == ' ' || c == '\n') && value > 0) return value;
            if (c < '0' || c > '9') break;
            value = value * 10 + c - '0';
        }
        throw new IOException("Bad PPM header");
    }
    public int width() { return width; }
    public int height() { return height; }

    public int[] next(ArrayBlockingQueue<int[]> pool) throws IOException, InterruptedException {
        int first = input.read();
        if (first < 0) {
            if (process.waitFor() != 0) throw new IOException("FFmpeg failed decoding MP4");
            return null;
        }
        if (first != 'P' || input.read() != '6' || input.read() != '\n') throw new IOException("Expected P6");
        width = number();
        height = number();
        if (width > 4096 || height > 4096 || width * height > 8388608 || number() != 255)
            throw new IOException("Unsupported video size or color depth");
        int count = width * height;
        if (rgb.length != count * 3) rgb = new byte[count * 3];
        // Windows pipes may return only a few KB per read. Avoid repeated frame-sized
        // native allocations for each partial read in FileInputStream.
        for (int offset = 0; offset < rgb.length; offset += 8192)
            input.readFully(rgb, offset, Math.min(8192, rgb.length - offset));
        int[] pixels = pool.poll();
        if (pixels == null || pixels.length != count) pixels = new int[count];
        for (int i = 0, j = 0; i < count; i++, j += 3)
            pixels[i] = 0xff000000 | ((rgb[j] & 255) << 16) | ((rgb[j+1] & 255) << 8) | (rgb[j+2] & 255);
        return pixels;
    }
    public void close() {
        process.destroyForcibly();
        try { input.close(); } catch (IOException ignored) {}
    }
}
