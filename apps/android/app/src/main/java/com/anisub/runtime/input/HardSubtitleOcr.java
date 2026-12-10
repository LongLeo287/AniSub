package com.anisub.runtime.input;

import android.graphics.Bitmap;

import com.anisub.runtime.BuildConfig;
import com.google.android.gms.tasks.Task;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.google.mlkit.vision.common.InputImage;

import java.util.ArrayList;
import java.util.List;

/**
 * Local OCR adapter for a single bounded subtitle ROI.
 *
 * <p>The caller owns capture and consent. This adapter receives one already
 * cropped bitmap, runs Latin and Chinese recognition locally, emits the best
 * bounded text into {@link SubtitleInputPipeline}, and releases the crop after
 * both tasks complete. It never stores or logs pixels/text.</p>
 */
public final class HardSubtitleOcr implements AutoCloseable {
    public interface Callback {
        void onAccepted(SubtitleInputPipeline.Outcome outcome);
        void onRejected(SubtitleInputPipeline.Decision decision);
    }

    private final TextRecognizer latin = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    private final TextRecognizer chinese = TextRecognition.getClient(
            new ChineseTextRecognizerOptions.Builder().build());
    private final SubtitleInputPipeline pipeline;

    private static void trace(String message) {
        if (BuildConfig.DEBUG) android.util.Log.i("AniSubOcr", message);
    }

    public HardSubtitleOcr(SubtitleInputPipeline pipeline) {
        if (pipeline == null) throw new IllegalArgumentException("pipeline");
        this.pipeline = pipeline;
    }

    public void recognize(Bitmap frame, SubtitleInputPipeline.FrameSample sample, Callback callback) {
        if (frame == null || sample == null || callback == null
                || !InputContracts.validFrame(new InputContracts.Frame(
                sample.width, sample.height, sample.bytes, sample.trustedProducer))
                || sample.subtitleRoi == null
                || !sample.subtitleRoi.fits(sample.width, sample.height)) {
            if (callback != null) callback.onRejected(SubtitleInputPipeline.Decision.REJECTED);
            return;
        }
        SubtitleInputPipeline.Roi roi = sample.subtitleRoi;
        trace("hardsub frame signal=" + (hasBrightSignal(frame) ? "1" : "0"));
        Bitmap crop = Bitmap.createBitmap(frame, roi.left, roi.top,
                roi.right - roi.left, roi.bottom - roi.top);
        int ocrWidth = Math.min(1600, Math.max(crop.getWidth(), crop.getWidth() * 2));
        int ocrHeight = Math.min(640, Math.max(crop.getHeight(), crop.getHeight() * 2));
        final Bitmap ocrCrop = Bitmap.createScaledBitmap(crop, ocrWidth, ocrHeight, true);
        if (ocrCrop != crop && !crop.isRecycled()) crop.recycle();
        ocrCrop.setHasAlpha(false);
        trace("hardsub roi signal=" + (hasBrightSignal(ocrCrop) ? "1" : "0"));
        InputImage image = InputImage.fromBitmap(ocrCrop, 0);
        Task<Text> latinTask = latin.process(image);
        Task<Text> chineseTask = chinese.process(image);
        com.google.android.gms.tasks.Tasks.whenAllSuccess(latinTask, chineseTask)
                .addOnSuccessListener(values -> {
                    try {
                        Text latinText = (Text) values.get(0);
                        Text chineseText = (Text) values.get(1);
                        Recognition best = choose(latinText, chineseText);
                        if (best.text.isEmpty()) {
                            pipeline.hardSubAbsent(sample);
                            trace("hardsub ocr empty");
                            callback.onRejected(SubtitleInputPipeline.Decision.REJECTED);
                            return;
                        }
                        SubtitleInputPipeline.Outcome outcome = pipeline.hardSub(
                                sample, best.text, best.confidence);
                        if (outcome.decision == SubtitleInputPipeline.Decision.ACCEPT) {
                            trace("hardsub ocr accepted");
                            callback.onAccepted(outcome);
                        } else {
                            trace("hardsub ocr pipeline-rejected");
                            callback.onRejected(outcome.decision);
                        }
                    } finally {
                        if (!ocrCrop.isRecycled()) ocrCrop.recycle();
                    }
                })
                .addOnFailureListener(error -> {
                    if (!ocrCrop.isRecycled()) ocrCrop.recycle();
                    trace("hardsub ocr failed");
                    callback.onRejected(SubtitleInputPipeline.Decision.REJECTED);
                });
    }

    private static Recognition choose(Text latin, Text chinese) {
        Recognition a = read(latin), b = read(chinese);
        if (b.text.length() > a.text.length()) return b;
        if (a.text.length() > b.text.length()) return a;
        return b.confidence >= a.confidence ? b : a;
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
    }
}
