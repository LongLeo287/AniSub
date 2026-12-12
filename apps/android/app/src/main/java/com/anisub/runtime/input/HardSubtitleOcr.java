package com.anisub.runtime.input;

import android.graphics.Bitmap;

import com.anisub.runtime.BuildConfig;
import com.google.android.gms.tasks.Task;
import com.google.mlkit.common.MlKitException;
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

        boolean cancelled() { return released.get(); }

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
            final Bitmap resultCrop = ocrCrop;
            request = new BitmapRequest(resultCrop);
            final BitmapRequest ownedRequest = request;
            Task<Text> latinTask = latin.process(image);
            latinTask.addOnCompleteListener(result -> {
                if (ownedRequest.cancelled()) return;
                trace("hardsub ocr latin status=" + (result.isSuccessful()
                        ? "ok" : failureCode(result.getException())));
                Recognition latinText = result.isSuccessful() ? read(result.getResult(), "latin")
                        : new Recognition("", 0f, "latin");
                // Latin is the only bundled recognizer that is consistently
                // available on TV/AOSP images. Only fan out to CJK after it
                // has completed, otherwise four model loads can fail each
                // other and make an otherwise valid Latin line disappear.
                if (!latinText.text.isEmpty() && expectedScriptEvidence(latinText) > 0
                        && HardSubtitleCandidatePolicy.accepts(latinText.text,
                        latinText.lineCount, latinText.longestLineUnits)) {
                    try {
                        callback.onRecognized(latinText.text, latinText.confidence);
                        trace("hardsub ocr models=1");
                        trace("hardsub ocr recognized source=latin chars=" + latinText.text.length());
                    } finally { ownedRequest.cancel(); }
                    return;
                }
                if (!latinText.text.isEmpty()) trace("hardsub ocr latin candidate rejected");
                if (ownedRequest.cancelled()) return;
                recognizeCjk(image, callback, ownedRequest);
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

    private void recognizeCjk(InputImage image, Callback callback, BitmapRequest ownedRequest) {
        try {
            Task<Text> chineseTask = chinese.process(image);
            Task<Text> japaneseTask = japanese.process(image);
            Task<Text> koreanTask = korean.process(image);
            com.google.android.gms.tasks.Tasks.whenAllComplete(chineseTask, japaneseTask, koreanTask)
                    .addOnSuccessListener(completed -> {
                        try {
                            if (ownedRequest.cancelled()) return;
                            boolean anyRecognizerReady = false;
                            int readyCount = 0;
                            for (Task<?> task : completed) {
                                if (task.isSuccessful()) { anyRecognizerReady = true; readyCount++; }
                            }
                            trace("hardsub ocr cjk status=" + taskStatus(completed.get(0))
                                    + taskStatus(completed.get(1)) + taskStatus(completed.get(2)));
                            trace("hardsub ocr models=" + (readyCount == 0 ? 0 : readyCount + 1));
                            if (!anyRecognizerReady) {
                                callback.onRejected(SubtitleInputPipeline.Decision.REJECTED);
                                trace("hardsub ocr failed");
                                return;
                            }
                            Recognition best = bestCompatible(new Recognition[]{
                                    result(completed.get(0), "chinese"),
                                    result(completed.get(1), "japanese"),
                                    result(completed.get(2), "korean")});
                            if (best.text.isEmpty()) {
                                callback.onEmpty();
                                trace("hardsub ocr empty");
                                return;
                            }
                            callback.onRecognized(best.text, best.confidence);
                            trace("hardsub ocr recognized source=" + best.recognizer
                                    + " chars=" + best.text.length());
                        } finally { ownedRequest.cancel(); }
                    })
                    .addOnFailureListener(error -> {
                        if (ownedRequest.cancelled()) return;
                        ownedRequest.cancel();
                        trace("hardsub ocr failed");
                        callback.onRejected(SubtitleInputPipeline.Decision.REJECTED);
                    });
        } catch (RuntimeException failed) {
            ownedRequest.cancel();
            trace("hardsub ocr failed");
            callback.onRejected(SubtitleInputPipeline.Decision.REJECTED);
        }
    }

    private static Recognition result(Task<?> task, String recognizer) {
        if (task == null || !task.isSuccessful() || !(task.getResult() instanceof Text)) {
            return new Recognition("", 0f, recognizer);
        }
        return read((Text) task.getResult(), recognizer);
    }

    /** Emits a stable diagnostic without exposing exception messages or OCR content. */
    private static String failureCode(Exception error) {
        if (error instanceof MlKitException) {
            return "mlkit-" + ((MlKitException) error).getErrorCode();
        }
        return error == null ? "unknown" : "exception";
    }

    private static String taskStatus(Task<?> task) {
        return task != null && task.isSuccessful() ? "1" : "0";
    }

    private static Recognition choose(Text latin, Text chinese, Text japanese, Text korean) {
        Recognition[] all = {
                read(latin, "latin"), read(chinese, "chinese"),
                read(japanese, "japanese"), read(korean, "korean")
        };
        return bestCompatible(all);
    }

    private enum Script { ANY, LATIN, CJK, KANA, HANGUL }

    private static Recognition best(Recognition[] candidates, Script script) {
        Recognition best = new Recognition("", 0f, "");
        for (Recognition current : candidates) {
            int evidence = scriptEvidence(current.text, script);
            if (script != Script.ANY && evidence == 0) continue;
            int bestEvidence = scriptEvidence(best.text, script);
            if (current.confidence > best.confidence
                    || (current.confidence == best.confidence && evidence > bestEvidence)
                    || (current.confidence == best.confidence && evidence == bestEvidence
                    && current.text.length() > best.text.length())) {
                best = current;
            }
        }
        return best;
    }

    private static Recognition bestCompatible(Recognition[] candidates) {
        Recognition best = new Recognition("", 0f, "");
        for (Recognition candidate : candidates) {
            int evidence = expectedScriptEvidence(candidate);
            if (evidence == 0 || !HardSubtitleCandidatePolicy.accepts(candidate.text,
                    candidate.lineCount, candidate.longestLineUnits)) continue;
            int bestEvidence = expectedScriptEvidence(best);
            if (evidence > bestEvidence
                    || (evidence == bestEvidence && candidate.confidence > best.confidence)
                    || (evidence == bestEvidence && candidate.confidence == best.confidence
                    && candidate.text.length() > best.text.length())) {
                best = candidate;
            }
        }
        return best.text.isEmpty() ? new Recognition("", 0f, "") : best;
    }

    private static int expectedScriptEvidence(Recognition candidate) {
        String recognizer = candidate.recognizer;
        if (recognizer.equals("chinese")) return scriptEvidence(candidate.text, Script.CJK);
        if (recognizer.equals("japanese")) {
            return scriptEvidence(candidate.text, Script.KANA) + scriptEvidence(candidate.text, Script.CJK);
        }
        if (recognizer.equals("korean")) return scriptEvidence(candidate.text, Script.HANGUL);
        if (recognizer.equals("latin")) return scriptEvidence(candidate.text, Script.LATIN);
        return 0;
    }

    private static int scriptEvidence(String text, Script script) {
        int count = 0;
        if (text == null) return count;
        for (int i = 0; i < text.length();) {
            int codePoint = text.codePointAt(i);
            boolean match = script == Script.ANY
                    || script == Script.HANGUL && codePoint >= 0xac00 && codePoint <= 0xd7af
                    || script == Script.KANA && ((codePoint >= 0x3040 && codePoint <= 0x309f)
                    || (codePoint >= 0x30a0 && codePoint <= 0x30ff))
                    || script == Script.CJK && ((codePoint >= 0x3400 && codePoint <= 0x4dbf)
                    || (codePoint >= 0x4e00 && codePoint <= 0x9fff)
                    || (codePoint >= 0xf900 && codePoint <= 0xfaff))
                    || script == Script.LATIN && ((codePoint >= 0x0041 && codePoint <= 0x024f)
                    || (codePoint >= 0x1e00 && codePoint <= 0x1eff));
            if (match) count++;
            i += Character.charCount(codePoint);
        }
        return count;
    }

    private static Recognition read(Text text, String recognizer) {
        if (text == null) return new Recognition("", 0f, recognizer);
        List<String> lines = new ArrayList<>(); int longestLineUnits = 0;
        float total = 0f; int count = 0;
        for (Text.TextBlock block : text.getTextBlocks()) {
            for (Text.Line line : block.getLines()) {
                String value = line.getText();
                if (value != null && !value.trim().isEmpty()) {
                    lines.add(value);
                    longestLineUnits = Math.max(longestLineUnits, value.trim().length());
                }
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
        return new Recognition(joined.toString(), count == 0 ? .5f : total / count,
                recognizer, lines.size(), longestLineUnits);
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
        final String text; final float confidence; final String recognizer;
        final int lineCount, longestLineUnits;
        Recognition(String text, float confidence, String recognizer) {
            this(text, confidence, recognizer, text == null || text.isEmpty() ? 0 : 1,
                    text == null ? 0 : text.length());
        }
        Recognition(String text, float confidence, String recognizer,
                    int lineCount, int longestLineUnits) {
            this.text = text; this.confidence = confidence; this.recognizer = recognizer;
            this.lineCount = lineCount; this.longestLineUnits = longestLineUnits;
        }
    }

    @Override public void close() {
        latin.close();
        chinese.close();
        japanese.close();
        korean.close();
    }
}
