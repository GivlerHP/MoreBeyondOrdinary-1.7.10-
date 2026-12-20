package ru.givler.mbo.cutscene;

import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.*;
import javax.imageio.stream.MemoryCacheImageInputStream;

/** Classic single-RIFF MJPEG. Skip compressed frames before decoding when playback falls behind. */
public final class Avi implements Closeable {
    private final RandomAccessFile file;
    private long end, interval, index;
    private boolean mjpeg;

    public Avi(File path) throws IOException {
        file = new RandomAccessFile(path, "r");
        try {
            require(file.readInt() == 0x52494646); // RIFF
            end = size() + 8;
            require(end <= file.length() && file.readInt() == 0x41564920); // AVI
            while (file.getFilePointer() < end) {
                int tag = file.readInt();
                long length = size(), next = file.getFilePointer() + length;
                require(next <= end);
                if (tag == 0x4c495354 && length >= 4) { // LIST
                    int type = file.readInt();
                    if (type == 0x6d6f7669) { // movi
                        require(mjpeg && interval > 0);
                        end = next;
                        return;
                    }
                    if (type == 0x6864726c || type == 0x7374726c) continue; // hdrl / strl
                } else if (tag == 0x61766968 && length >= 4) { // avih
                    interval = size();
                    require(interval >= 10000 && interval <= 1000000);
                } else if (tag == 0x73747268 && length >= 8) { // strh
                    if (file.readInt() == 0x76696473) mjpeg = file.readInt() == 0x4d4a5047;
                }
                file.seek(next + (length & 1));
            }
            throw new IOException("Missing AVI movie");
        } catch (IOException ex) {
            close();
            throw ex;
        }
    }
    private long size() throws IOException { return Integer.reverseBytes(file.readInt()) & 0xffffffffL; }
    private static void require(boolean ok) throws IOException {
        if (!ok) throw new IOException("Expected classic MJPEG AVI, video stream 00 (1-100 fps)");
    }
    public long nextMs() { return index * interval / 1000; }
    public BufferedImage next(long elapsedMs) throws IOException {
        while (file.getFilePointer() < end && !Thread.currentThread().isInterrupted()) {
            int tag = file.readInt();
            long length = size(), next = file.getFilePointer() + length;
            require(next <= end);
            if (tag == 0x4c495354 && length >= 4 && file.readInt() == 0x72656320) continue; // rec
            if (tag == 0x30306463 || tag == 0x30306462) { // 00dc / 00db
                index++;
                if (length != 0 && (nextMs() > elapsedMs || next >= end)) {
                    require(length <= 16777216);
                    byte[] bytes = new byte[(int)length];
                    file.readFully(bytes);
                    file.seek(next + (length & 1));
                    return image(new ByteArrayInputStream(bytes));
                }
            }
            file.seek(next + (length & 1));
        }
        return null;
    }
    public static BufferedImage image(InputStream stream) throws IOException {
        try (MemoryCacheImageInputStream in = new MemoryCacheImageInputStream(stream)) {
            java.util.Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw new IOException("Unsupported image");
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                int w = reader.getWidth(0), h = reader.getHeight(0);
                if (w > 4096 || h > 4096 || (long)w*h > 8388608)
                    throw new IOException("Image too large");
                return reader.read(0);
            } finally { reader.dispose(); }
        }
    }
    public void close() throws IOException { file.close(); }
}
