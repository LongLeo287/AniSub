package com.anisub.runtime.input;

import android.graphics.Bitmap;
import android.hardware.display.DisplayManager;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.view.Surface;

import java.nio.ByteBuffer;

/**
 * Explicit, local MediaProjection producer for burned-in subtitles.
 *
 * <p>The caller must obtain a fresh Android consent token. The producer mirrors
 * only a bounded display size, crops one bounded subtitle ROI, drops old
 * frames, and allows one OCR operation at a time. It does not retain images or
 * write recognized text anywhere.</p>
 */
public final class MediaProjectionSubtitleProducer implements AutoCloseable {
    /**
     * ML Kit's first bundled recognizer load can exceed three seconds on low-power TV/AOSP
     * images. Keep the deadline finite, but leave enough time for the Latin-to-CJK fallback
     * before releasing the bitmap that native VisionKit still owns.
     */
    static final long OCR_TIMEOUT_MS = 8_000L;

    private static void trace(String message) {
        if (com.anisub.runtime.BuildConfig.DEBUG) android.util.Log.i("AniSubOcr", message);
    }
    public interface ContextProvider {
        FrameContext current();
    }

    public static final class FrameContext {
        public final String sessionId;
        public final long generation;
        public final long mediaPositionMs;
        public final long anchorElapsedMs;
        public final double speed;
        public final boolean playing;

        public FrameContext(String sessionId, long generation, long mediaPositionMs,
                            boolean playing) {
            this(sessionId, generation, mediaPositionMs, SystemClock.elapsedRealtime(),
                    playing ? 1.0 : 0.0, playing);
        }

        public FrameContext(String sessionId, long generation, long mediaPositionMs,
                            long anchorElapsedMs, double speed, boolean playing) {
            this.sessionId = sessionId;
            this.generation = generation;
            this.mediaPositionMs = mediaPositionMs;
            this.anchorElapsedMs = anchorElapsedMs;
            this.speed = speed;
            this.playing = playing;
        }

        public long mediaPositionAt(long elapsedMs) {
            if (!playing || elapsedMs <= anchorElapsedMs || speed <= 0.0
                    || Double.isNaN(speed) || Double.isInfinite(speed)) return mediaPositionMs;
            double delta = (elapsedMs - anchorElapsedMs) * speed;
            long remaining = Long.MAX_VALUE - mediaPositionMs;
            if (delta >= remaining) return Long.MAX_VALUE;
            return mediaPositionMs + (long) delta;
        }
    }

    public interface Listener {
        void onCue(SubtitleInputPipeline.Outcome outcome);
        void onStopped(String reason);
    }

    private final SubtitleInputPipeline pipeline;
    private final HardSubtitleOcr ocr;
    private final ProjectionCaptureCoordinator coordinator = new ProjectionCaptureCoordinator();
    private HandlerThread thread;
    private Handler handler;
    private ImageReader reader;
    private android.hardware.display.VirtualDisplay virtualDisplay;
    private MediaProjection projection;
    private MediaProjection.Callback projectionCallback;
    private ContextProvider contextProvider;
    private Listener listener;
    private SubtitleInputPipeline.Roi roi;
    private ProjectionCaptureClock clock;
    private Bitmap activeOcrFrame;
    private long activeOcrToken;
    private HardSubtitleOcr.Request activeOcrRequest;

    public MediaProjectionSubtitleProducer(SubtitleInputPipeline pipeline) {
        if (pipeline == null) throw new IllegalArgumentException("pipeline");
        this.pipeline = pipeline;
        this.ocr = new HardSubtitleOcr(pipeline);
    }

    public synchronized boolean start(MediaProjection projection, int displayWidth, int displayHeight,
                                      SubtitleInputPipeline.Roi subtitleRoi,
                                      ContextProvider contextProvider, Listener listener) {
        if (projection == null || contextProvider == null || listener == null
                || !ProjectionCapturePolicy.validDisplay(displayWidth, displayHeight)
                || !ProjectionCapturePolicy.validRoi(subtitleRoi, displayWidth, displayHeight)
                || virtualDisplay != null) return false;
        this.projection = projection;
        this.contextProvider = contextProvider;
        this.listener = listener;
        float scale = displayWidth * (long) displayHeight * 4L > SubtitleInputPipeline.MAX_FRAME_BYTES
                ? .5f : 1f;
        int captureWidth = Math.max(1, Math.round(displayWidth * scale));
        int captureHeight = Math.max(1, Math.round(displayHeight * scale));
        this.roi = scaleRoi(subtitleRoi, scale, captureWidth, captureHeight);
        if (!ProjectionCapturePolicy.validRoi(roi, captureWidth, captureHeight)) {
            clearReferences();
            return false;
        }
        thread = new HandlerThread("anisub-hardsub-ocr");
        thread.start();
        handler = new Handler(thread.getLooper());
        reader = ImageReader.newInstance(captureWidth, captureHeight,
                android.graphics.PixelFormat.RGBA_8888, 2);
        reader.setOnImageAvailableListener(this::onImageAvailable, handler);
        projectionCallback = new MediaProjection.Callback() {
            @Override public void onStop() {
                if (handler != null) handler.post(() -> stopInternal("projection-stopped", true));
            }
        };
        projection.registerCallback(projectionCallback, handler);
        try {
            virtualDisplay = projection.createVirtualDisplay("AniSub hardsub OCR",
                    captureWidth, captureHeight, 1, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    reader.getSurface(), null, handler);
        } catch (RuntimeException unavailable) {
            stopInternal("virtual-display-unavailable", false);
            return false;
        }
        if (virtualDisplay == null) {
            stopInternal("virtual-display-unavailable", false);
            return false;
        }
        coordinator.start();
        return true;
    }

    private void onImageAvailable(ImageReader source) {
        if (!coordinator.active()) return;
        Image image = null;
        Bitmap bitmap = null;
        try {
            image = source.acquireLatestImage();
            if (image == null || !coordinator.active()) return;
            FrameContext context = contextProvider.current();
            if (context == null || !context.playing || context.sessionId == null) return;
            long now = SystemClock.elapsedRealtime();
            long mediaPositionMs = context.mediaPositionAt(now);
            if (clock == null || !clock.session().equals(context.sessionId)
                    || clock.generation() != context.generation) {
                clock = new ProjectionCaptureClock(context.sessionId, context.generation);
            }
            if (clock.admit(context.generation, mediaPositionMs, now)
                    != ProjectionCaptureClock.Decision.ACCEPT) return;
            long ocrToken = coordinator.beginOcr();
            if (ocrToken == 0L) return;
            bitmap = toBitmap(image);
            if (bitmap == null) { coordinator.finishOcr(); return; }
            int bytes = bitmap.getRowBytes() * bitmap.getHeight();
            SubtitleInputPipeline.FrameSample sample = new SubtitleInputPipeline.FrameSample(
                    context.sessionId, context.generation, mediaPositionMs,
                    bitmap.getWidth(), bitmap.getHeight(), bytes, roi, true, true);
            final Bitmap frame = bitmap;
            bitmap = null;
            final long requestToken = ocrToken;
            ownOcrFrame(requestToken, frame);
            try {
                HardSubtitleOcr.Request request = ocr.recognize(frame, sample, new HardSubtitleOcr.Callback() {
                    public void onRecognized(String text, float confidence) {
                        try {
                            SubtitleInputPipeline.Outcome outcome = coordinator.finishOcrAndAccept(
                                    requestToken, () -> pipeline.hardSub(sample, text, confidence));
                        if (outcome != null) {
                            trace("hardsub outcome=" + outcome.decision.name());
                        }
                        // The coordinator gate is the cancellation linearization
                        // point. Do not hold its monitor while calling external
                        // code: listeners may synchronously stop capture.
                        if (outcome != null && outcome.decision == SubtitleInputPipeline.Decision.ACCEPT
                                && coordinator.active()) {
                            Listener current = listener;
                            if (current != null) current.onCue(outcome);
                        }
                        } finally {
                            releaseOcrFrame(requestToken);
                        }
                    }
                    public void onEmpty() {
                        try {
                            coordinator.finishOcrAndAccept(requestToken, () -> {
                                pipeline.hardSubAbsent(sample);
                                return Boolean.TRUE;
                            });
                        } finally {
                            releaseOcrFrame(requestToken);
                        }
                    }
                    public void onRejected(SubtitleInputPipeline.Decision decision) {
                        coordinator.finishOcr(requestToken);
                        releaseOcrFrame(requestToken);
                    }
                });
                ownOcrRequest(requestToken, request);
                if (!handler.postDelayed(() -> {
                    coordinator.finishOcr(requestToken);
                    releaseOcrFrame(requestToken);
                }, OCR_TIMEOUT_MS)) {
                    coordinator.finishOcr(requestToken);
                    releaseOcrFrame(requestToken);
                }
            } catch (RuntimeException failed) {
                coordinator.finishOcr(requestToken);
                releaseOcrFrame(requestToken);
            }
        } catch (RuntimeException ignored) {
            coordinator.finishOcr();
            if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle();
        } finally {
            if (image != null) image.close();
        }
    }

    private static Bitmap toBitmap(Image image) {
        Image.Plane[] planes = image.getPlanes();
        if (planes == null || planes.length == 0) return null;
        Image.Plane plane = planes[0];
        int pixelStride = plane.getPixelStride();
        int rowStride = plane.getRowStride();
        if (pixelStride <= 0 || rowStride <= 0) return null;
        int paddedWidth = Math.max(image.getWidth(), rowStride / pixelStride);
        ByteBuffer buffer = plane.getBuffer();
        buffer.rewind();
        Bitmap padded = Bitmap.createBitmap(paddedWidth, image.getHeight(), Bitmap.Config.ARGB_8888);
        padded.copyPixelsFromBuffer(buffer);
        if (paddedWidth == image.getWidth()) return padded;
        Bitmap cropped = Bitmap.createBitmap(padded, 0, 0, image.getWidth(), image.getHeight());
        padded.recycle();
        return cropped;
    }

    private static SubtitleInputPipeline.Roi scaleRoi(SubtitleInputPipeline.Roi source, float scale,
                                                       int width, int height) {
        int left = Math.max(0, Math.min(width - 1, Math.round(source.left * scale)));
        int top = Math.max(0, Math.min(height - 1, Math.round(source.top * scale)));
        int right = Math.max(left + 1, Math.min(width, Math.round(source.right * scale)));
        int bottom = Math.max(top + 1, Math.min(height, Math.round(source.bottom * scale)));
        return new SubtitleInputPipeline.Roi(left, top, right, bottom);
    }

    public synchronized void stop() { stopInternal("stopped", true); }

    private synchronized void ownOcrFrame(long token, Bitmap frame) {
        activeOcrToken = token;
        activeOcrFrame = frame;
        activeOcrRequest = null;
    }

    private synchronized void ownOcrRequest(long token, HardSubtitleOcr.Request request) {
        if (token != activeOcrToken || request == null) {
            if (request != null) request.cancel();
            return;
        }
        activeOcrRequest = request;
    }

    /** Idempotent ownership release; independent of coordinator token validity during stop. */
    private void releaseOcrFrame(long token) {
        Bitmap frame;
        HardSubtitleOcr.Request request;
        synchronized (this) {
            if (token <= 0L || token != activeOcrToken) return;
            frame = activeOcrFrame;
            request = activeOcrRequest;
            activeOcrFrame = null;
            activeOcrToken = 0L;
            activeOcrRequest = null;
        }
        if (request != null) request.cancel();
        if (frame != null && !frame.isRecycled()) frame.recycle();
    }

    private synchronized void stopInternal(String reason, boolean notify) {
        coordinator.stop();
        releaseOcrFrame(activeOcrToken);
        if (virtualDisplay != null) { virtualDisplay.release(); virtualDisplay = null; }
        if (reader != null) { reader.close(); reader = null; }
        if (projection != null) {
            if (projectionCallback != null) projection.unregisterCallback(projectionCallback);
            projection.stop(); projection = null;
        }
        projectionCallback = null;
        if (thread != null) { thread.quitSafely(); thread = null; }
        handler = null; contextProvider = null; roi = null; clock = null;
        Listener current = listener; listener = null;
        if (notify && current != null) current.onStopped(reason);
    }

    private void clearReferences() {
        MediaProjection current = projection;
        projection = null; contextProvider = null; listener = null; roi = null;
        if (current != null) current.stop();
    }

    @Override public void close() {
        stopInternal("closed", false);
        ocr.close();
    }
}
