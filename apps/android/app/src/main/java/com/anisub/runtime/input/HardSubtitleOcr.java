package com.anisub.runtime.input;

import android.graphics.Bitmap;

import com.anisub.runtime.BuildConfig;
import com.google.android.gms.tasks.Task;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions;
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions;
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.google.mlkit.vision.common.InputImage;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Local OCR adapter for a single bounded subtitle ROI.
 *
 * <p>The caller owns capture and consent. This adapter receives one already
 * cropped bitmap, runs bundled Latin, Chinese, Japanese and Korean recognition
 * locally, emits the best bounded text into {@link SubtitleInputPipeline}, and
 * releases the crop after all tasks complete. It never stores or logs
 * pixels/text.</p>
 */
public final class HardSubtitleOcr implements AutoCloseable {
    public interface Callback {
        void onRecognized(String text, float confidence);
        void onEmpty();
        void onRejected(SubtitleInputPipeline.Decision decision);
    }

    /** Idempotent ownership handle for the crop retained by ML Kit tasks. */
    public interface Request { void cancel(); }

    private static final Request NOOP_REQUEST = () -> { };

    private static final class BitmapRequest implements Request {
        private final Bitmap bitmap;
        private final AtomicBoolean released = new AtomicBoolean();

        BitmapRequest(Bitmap bitmap) { this.bitmap = bitmap; }

        @Override public void cancel() {
            if (released.compareAndSet(false, true) && bitmap != null && !bitmap.isRecycled()) {
                bitmap.recycle();
            }
        }
    }

    private final TextRecognizer latin = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    private final TextRecognizer chinese = TextRecognition.getClient(
            new ChineseTextRecognizerOptions.Builder().build());
    private final TextRecognizer japanese = TextRecognition.getClient(
            new JapaneseTextRecognizerOptions.Builder().build());
    private final TextRecognizer korean = TextRecognition.getClient(
            new KoreanTextRecognizerOptions.Builder().build());

    private static void trace(String message) {
        if (BuildConfig.DEBUG) android.util.Log.i("AniSubOcr", message);
    }

    public HardSubtitleOcr(SubtitleInputPipeline pipeline) {
        if (pipeline == null) throw new IllegalArgumentException("pipeline");
    }

    public Request recognize(Bitmap frame, SubtitleInputPipeline.FrameSample sample, Callback callback) {
        if (frame == null || sample == null || callback == null
                || !InputContracts.validFrame(new InputContracts.Frame(
                sample.width, sample.height, sample.bytes, sample.trustedProducer))
                || sample.subtitleRoi == null
                || !sample.subtitleRoi.fits(sample.width, sample.height)) {
            if (callback != null) callback.onRejected(SubtitleInputPipeline.Decision.REJECTED);
            return NOOP_REQUEST;
        }
        SubtitleInputPipeline.Roi roi = sample.subtitleRoi;
        trace("hardsub frame signal=" + (hasBrightSignal(frame) ? "1" : "0"));
        Bitmap crop = null;
        Bitmap ocrCrop = null;
        BitmapRequest request = null;
        try {
            crop = Bitmap.createBitmap(frame, roi.left, roi.top,
                    roi.right - roi.left, roi.bottom - roi.top);
            int ocrWidth = Math.min(1600, Math.max(crop.getWidth(), crop.getWidth() * 2));
            int ocrHeight = Math.min(640, Math.max(crop.getHeight(), crop.getHeight() * 2));
            ocrCrop = Bitmap.createScaledBitmap(crop, ocrWidth, ocrHeight, true);
            if (ocrCrop != crop && !crop.isRecycled()) { crop.recycle(); crop = null; }
            ocrCrop.setHasAlpha(false);
            trace("hardsub roi signal=" + (hasBrightSignal(ocrCrop) ? "1" : "0"));
            InputImage image = InputImage.fromBitmap(ocrCrop, 0);
            Task<Text> latinTask = latin.process(image);
            Task<Text> chineseTask = chinese.process(image);
            Task<Text> japaneseTask = japanese.process(image);
            Task<Text> koreanTask = korean.process(image);
            final Bitmap resultCrop = ocrCrop;
            request = new BitmapRequest(resultCrop);
            final BitmapRequest ownedRequest = request;
            com.google.android.gms.tasks.Tasks.whenAllSuccess(
                    latinTask, chineseTask, japaneseTask, koreanTask)
                .addOnSuccessListener(values -> {
                    try {
                        Text latinText = (Text) values.get(0);
                        Text chineseText = (Text) values.get(1);
                        Text japaneseText = (Text) values.get(2);
                        Text koreanText = (Text) values.get(3);
                        Recognition best = choose(latinText, chineseText, japaneseText, koreanText);
                        if (best.text.isEmpty()) {
                            callback.onEmpty();
                            trace("hardsub ocr empty");
                            return;
                        }
                        callback.onRecognized(best.text, best.confidence);
                        trace("hardsub ocr recognized");
                    } finally {
                        ownedRequest.cancel();
                    }
                })
                .addOnFailureListener(error -> {
                    ownedRequest.cancel();
                    trace("hardsub ocr failed");
                    callback.onRejected(SubtitleInputPipeline.Decision.REJECTED);
                });
        } catch (RuntimeException failed) {
            if (request != null) request.cancel();
            else {
                if (ocrCrop != null && !ocrCrop.isRecycled()) ocrCrop.recycle();
                if (crop != null && !crop.isRecycled()) crop.recycle();
            }
            throw failed;
        }
        return request == null ? NOOP_REQUEST : request;
    }

    private static Recognition choose(Text... candidates) {
        Recognition best = new Recognition("", 0f);
        for (Text candidate : candidates) {
            Recognition current = read(candidate);
            if (current.text.length() > best.text.length()
                    || (current.text.length() == best.text.length()
                    && current.confidence > best.confidence)) {
                best = current;
            }
        }
        return best;
    }

    private static Recognition read(Text text) {
        if (text == null) return new Recognition("", 0f);
        List<String> lines = new ArrayList<>();
        float total = 0f; int count = 0;
        for (Text.TextBlock block : text.getTextBlocks()) {
            for (Text.Line line : block.getLines()) {
                String value = line.getText();
                if (value != null && !value.trim().isEmpty()) lines.add(value);
                Float confidence = line.getConfidence();
                if (confidence != null && !Float.isNaN(confidence)) {
                    total += confidence; count++;
                }
            }
        }
        StringBuilder joined = new StringBuilder();
        for (String line : lines) {
            if (joined.length() > 0) joined.append('\n');
            joined.append(line);
        }
        return new Recognition(joined.toString(), count == 0 ? .5f : total / count);
    }

    /** Debug-only bounded presence signal; never emits pixel values or image data. */
    private static boolean hasBrightSignal(Bitmap bitmap) {
        int step = 8;
        for (int y = 0; y < bitmap.getHeight(); y += step) {
            for (int x = 0; x < bitmap.getWidth(); x += step) {
                int pixel = bitmap.getPixel(x, y);
                int luminance = ((pixel >> 16) & 0xff) * 3
                        + ((pixel >> 8) & 0xff) * 6
                        + (pixel & 0xff);
                if (luminance >= 1800) return true;
            }
        }
        return false;
    }

    private static final class Recognition {
        final String text; final float confidence;
        Recognition(String text, float confidence) { this.text = text; this.confidence = confidence; }
    }

    @Override public void close() {
        latin.close();
        chinese.close();
        japanese.close();
        korean.close();
    }
}
