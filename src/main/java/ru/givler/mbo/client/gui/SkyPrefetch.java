package ru.givler.mbo.client.gui;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.data.TextureMetadataSection;
import net.minecraft.util.ResourceLocation;

/** A bounded pipeline. Normal texture loading takes over if a frame arrives before decoding finishes. */
final class SkyPrefetch {
    private final ArrayDeque<Job> jobs = new ArrayDeque<>();
    private ExecutorService worker;

    private static final class Job {
        final ResourceLocation key;
        final Future<Pixels> image;
        Job(ResourceLocation key, Future<Pixels> image) { this.key = key; this.image = image; }
    }

    private static final class Pixels {
        final int width, height;
        final int[] argb;
        final boolean blur, clamp;
        Pixels(BufferedImage image, boolean blur, boolean clamp) {
            this.blur = blur;
            this.clamp = clamp;
            width = image.getWidth();
            height = image.getHeight();
            argb = image.getRGB(0, 0, width, height, null, 0, width);
        }
    }

    boolean hasRoom() { return jobs.size() < 2; }
    boolean pending() { return !jobs.isEmpty(); }

    void submit(Minecraft mc, ResourceLocation key) throws IOException {
        IResource resource = mc.getResourceManager().getResource(key);
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        final boolean blur, clamp;
        try (InputStream in = resource.getInputStream()) {
            // Match SimpleTexture's filtering even for atlases such as Thaumcraft nodes.
            // Only primitive flags and the compressed bytes cross the thread boundary.
            TextureMetadataSection meta;
            try {
                meta = resource.hasMetadata() ? (TextureMetadataSection)resource.getMetadata("texture") : null;
            } catch (RuntimeException invalidMetadata) {
                return;
            }
            blur = meta != null && meta.getTextureBlur();
            clamp = meta != null && meta.getTextureClamp();
            byte[] part = new byte[16384];
            for (int n; (n = in.read(part)) != -1;) {
                if (data.size() + n > 4 * 1024 * 1024) return;
                data.write(part, 0, n);
            }
        }
        byte[] png = data.toByteArray();
        if (png.length < 24) return;
        java.nio.ByteBuffer header = java.nio.ByteBuffer.wrap(png);
        int width = header.getInt(16), height = header.getInt(20);
        if (header.getInt(0) != 0x89504e47 || width <= 0 || height <= 0 || (long)width * height > 4194304L) return;
        if (worker == null) worker = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "MBO sky PNG");
            thread.setDaemon(true);
            return thread;
        });
        jobs.add(new Job(key, worker.submit(() -> {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
            return image == null ? null : new Pixels(image, blur, clamp);
        })));
    }

    boolean uploadReady(Minecraft mc) {
        Job job = jobs.peek();
        if (job == null || !job.image.isDone()) return false;
        jobs.remove();
        if (mc.getTextureManager().getTexture(job.key) != null) return false;
        try {
            Pixels image = job.image.get();
            return image != null && mc.getTextureManager().loadTexture(job.key, new PreparedTexture(job.key, image));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (java.util.concurrent.ExecutionException invalid) {
            org.apache.logging.log4j.LogManager.getLogger("MBO").debug("Sky decode skipped", invalid);
        }
        return false;
    }

    void reset() {
        for (Job job : jobs) job.image.cancel(true);
        jobs.clear();
        if (worker != null) worker.shutdownNow();
        worker = null;
    }

    private static final class PreparedTexture extends SimpleTexture {
        private Pixels first;
        PreparedTexture(ResourceLocation key, Pixels image) { super(key); first = image; }

        @Override public void loadTexture(IResourceManager resources) throws IOException {
            Pixels image = first;
            first = null;
            if (image == null) super.loadTexture(resources);
            else {
                int id = getGlTextureId();
                TextureUtil.allocateTexture(id, image.width, image.height);
                if (image.blur || image.clamp) {
                    org.lwjgl.opengl.GL11.glBindTexture(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, id);
                    TextureUtil.uploadTextureMipmap(new int[][]{image.argb}, image.width, image.height,
                            0, 0, image.blur, image.clamp);
                } else TextureUtil.uploadTexture(id, image.argb, image.width, image.height);
            }
        }
    }
}
