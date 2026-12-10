package com.anisub.runtime.input;

import org.junit.Test;

import static org.junit.Assert.*;

public class SubtitleInputPipelineTest {
    @Test public void softsubIsNormalizedAndEmittedThroughCommonCueShape() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();

        SubtitleInputPipeline.Outcome outcome = pipeline.softSub(
                "session", 4L, "soft-1", "  Hello\nworld  ", 10_000L, 12_000L);

        assertEquals(SubtitleInputPipeline.Decision.ACCEPT, outcome.decision);
        assertEquals(SubtitleInputPipeline.Origin.SOFTSUB, outcome.cue.origin);
        assertEquals("Hello world", outcome.cue.text);
        assertEquals(10_000L, outcome.cue.startMs);
        assertEquals(12_000L, outcome.cue.endMs);
    }

    @Test public void hardSubRequiresConsentTrustedProducerAndBoundedRoi() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        SubtitleInputPipeline.Roi roi = new SubtitleInputPipeline.Roi(100, 700, 1820, 1040);
        SubtitleInputPipeline.FrameSample sample = new SubtitleInputPipeline.FrameSample(
                "session", 4L, 10_000L, 1920, 1080, 900_000, roi, true, true);

        SubtitleInputPipeline.Outcome accepted = pipeline.hardSub(sample, "你好", 0.95f);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT, accepted.decision);
        assertEquals(SubtitleInputPipeline.Origin.HARDSUB, accepted.cue.origin);
        assertEquals("你好", accepted.cue.text);

        SubtitleInputPipeline.FrameSample noConsent = sample.withConsent(false);
        assertEquals(SubtitleInputPipeline.Decision.REJECTED,
                pipeline.hardSub(noConsent, "再见", 0.95f).decision);
        assertEquals(SubtitleInputPipeline.Decision.REJECTED,
                pipeline.hardSub(sample.withTrustedProducer(false), "再见", 0.95f).decision);
        assertEquals(SubtitleInputPipeline.Decision.REJECTED,
                pipeline.hardSub(sample.withRoi(new SubtitleInputPipeline.Roi(0, 0, 1921, 1080)),
                        "再见", 0.95f).decision);
    }

    @Test public void hardSubRejectsStaleAndDuplicateFramesWithoutLoggingText() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        SubtitleInputPipeline.Roi roi = new SubtitleInputPipeline.Roi(0, 720, 1920, 1080);
        SubtitleInputPipeline.FrameSample current = new SubtitleInputPipeline.FrameSample(
                "session", 8L, 20_000L, 1920, 1080, 500_000, roi, true, true);

        SubtitleInputPipeline.Outcome first = pipeline.hardSub(current, "  你好\n  ", 0.8f);
        SubtitleInputPipeline.Outcome duplicate = pipeline.hardSub(current, "你好", 0.9f);
        SubtitleInputPipeline.Outcome stale = pipeline.hardSub(current.withGeneration(7L), "再见", 0.9f);

        assertEquals(SubtitleInputPipeline.Decision.ACCEPT, first.decision);
        assertEquals(SubtitleInputPipeline.Decision.DUPLICATE, duplicate.decision);
        assertEquals(SubtitleInputPipeline.Decision.STALE, stale.decision);
        assertFalse(first.toString().contains("你好"));
    }

    @Test public void hardSubDoesNotSpeakTheSameBurnedLineAgainWhileItIsVisible() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        SubtitleInputPipeline.Roi roi = new SubtitleInputPipeline.Roi(0, 720, 1920, 1080);
        SubtitleInputPipeline.FrameSample first = new SubtitleInputPipeline.FrameSample(
                "session", 8L, 20_000L, 1920, 1080, 500_000, roi, true, true);

        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(first, "same line", .8f).decision);
        assertEquals(SubtitleInputPipeline.Decision.DUPLICATE,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "session", 8L, 21_000L, 1920, 1080, 500_000, roi, true, true),
                        "same line", .8f).decision);
        assertEquals(SubtitleInputPipeline.Decision.DUPLICATE,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "session", 8L, 23_000L, 1920, 1080, 500_000, roi, true, true),
                        "same line", .8f).decision);
    }

    @Test public void hardSubKeepsAStaleVisibleLineSuppressedUntilTextChanges() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        SubtitleInputPipeline.Roi roi = new SubtitleInputPipeline.Roi(0, 720, 1920, 1080);
        SubtitleInputPipeline.FrameSample atStart = new SubtitleInputPipeline.FrameSample(
                "session", 8L, 20_000L, 1920, 1080, 500_000, roi, true, true);
        SubtitleInputPipeline.FrameSample muchLater = new SubtitleInputPipeline.FrameSample(
                "session", 8L, 120_000L, 1920, 1080, 500_000, roi, true, true);

        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(atStart, "same line", .8f).decision);
        assertEquals(SubtitleInputPipeline.Decision.DUPLICATE,
                pipeline.hardSub(muchLater, "same line", .8f).decision);
    }

    @Test public void hardSubAllowsARepeatedLineAfterTwoConfirmedBlankFrames() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        SubtitleInputPipeline.Roi roi = new SubtitleInputPipeline.Roi(0, 720, 1920, 1080);
        SubtitleInputPipeline.FrameSample first = new SubtitleInputPipeline.FrameSample(
                "session", 8L, 20_000L, 1920, 1080, 500_000, roi, true, true);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(first, "same line", .8f).decision);

        pipeline.hardSubAbsent(new SubtitleInputPipeline.FrameSample(
                "session", 8L, 21_000L, 1920, 1080, 500_000, roi, true, true));
        pipeline.hardSubAbsent(new SubtitleInputPipeline.FrameSample(
                "session", 8L, 21_250L, 1920, 1080, 500_000, roi, true, true));

        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "session", 8L, 22_000L, 1920, 1080, 500_000, roi, true, true),
                        "same line", .8f).decision);
    }

    @Test public void oneOrStaleBlankFrameDoesNotEndTheVisibleRun() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        SubtitleInputPipeline.Roi roi = new SubtitleInputPipeline.Roi(0, 720, 1920, 1080);
        SubtitleInputPipeline.FrameSample first = new SubtitleInputPipeline.FrameSample(
                "session", 8L, 20_000L, 1920, 1080, 500_000, roi, true, true);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(first, "same line", .8f).decision);

        pipeline.hardSubAbsent(new SubtitleInputPipeline.FrameSample(
                "session", 8L, 19_000L, 1920, 1080, 500_000, roi, true, true));
        pipeline.hardSubAbsent(new SubtitleInputPipeline.FrameSample(
                "session", 8L, 21_000L, 1920, 1080, 500_000, roi, true, true));
        pipeline.hardSubAbsent(new SubtitleInputPipeline.FrameSample(
                "session", 8L, 21_000L, 1920, 1080, 500_000, roi, true, true));
        pipeline.hardSubAbsent(new SubtitleInputPipeline.FrameSample(
                "session", 8L, 20_500L, 1920, 1080, 500_000, roi, true, true));

        assertEquals(SubtitleInputPipeline.Decision.DUPLICATE,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "session", 8L, 22_000L, 1920, 1080, 500_000, roi, true, true),
                        "same line", .8f).decision);
    }

    @Test public void confirmedBlankReleasesOldHardsubKeyWithinTheSameBucket() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        SubtitleInputPipeline.Roi roi = new SubtitleInputPipeline.Roi(0, 720, 1920, 1080);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "session", 8L, 20_000L, 1920, 1080, 500_000, roi, true, true),
                        "same line", .8f).decision);

        pipeline.hardSubAbsent(new SubtitleInputPipeline.FrameSample(
                "session", 8L, 20_100L, 1920, 1080, 500_000, roi, true, true));
        pipeline.hardSubAbsent(new SubtitleInputPipeline.FrameSample(
                "session", 8L, 20_200L, 1920, 1080, 500_000, roi, true, true));

        assertEquals(SubtitleInputPipeline.Decision.STALE,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "session", 8L, 20_050L, 1920, 1080, 500_000, roi, true, true),
                        "older line", .8f).decision);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "session", 8L, 20_300L, 1920, 1080, 500_000, roi, true, true),
                        "same line", .8f).decision);
    }

    @Test public void confirmedBlankNeverRemovesASoftsubOwnedKey() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        SubtitleInputPipeline.Roi roi = new SubtitleInputPipeline.Roi(0, 720, 1920, 1080);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "session", 8L, 20_000L, 1920, 1080, 500_000, roi, true, true),
                        "same line", .8f).decision);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.softSub("session", 8L, "soft-1", "same line", 20_000L, 21_000L).decision);

        pipeline.hardSubAbsent(new SubtitleInputPipeline.FrameSample(
                "session", 8L, 20_100L, 1920, 1080, 500_000, roi, true, true));
        pipeline.hardSubAbsent(new SubtitleInputPipeline.FrameSample(
                "session", 8L, 20_200L, 1920, 1080, 500_000, roi, true, true));

        assertEquals(SubtitleInputPipeline.Decision.DUPLICATE,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "session", 8L, 20_300L, 1920, 1080, 500_000, roi, true, true),
                        "same line", .8f).decision);
    }

    @Test public void hardSubAllowsTheSameLineAgainAfterADifferentLineWasObserved() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        SubtitleInputPipeline.Roi roi = new SubtitleInputPipeline.Roi(0, 720, 1920, 1080);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "session", 8L, 20_000L, 1920, 1080, 500_000, roi, true, true),
                        "same line", .8f).decision);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "session", 8L, 22_000L, 1920, 1080, 500_000, roi, true, true),
                        "different line", .8f).decision);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "session", 8L, 24_000L, 1920, 1080, 500_000, roi, true, true),
                        "same line", .8f).decision);
    }

    @Test public void hardSubRejectsAnOlderOcrCallbackAfterANewerFrameWasAdmitted() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        SubtitleInputPipeline.Roi roi = new SubtitleInputPipeline.Roi(0, 720, 1920, 1080);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "session", 8L, 20_000L, 1920, 1080, 500_000, roi, true, true),
                        "new line", .8f).decision);
        assertEquals(SubtitleInputPipeline.Decision.STALE,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "session", 8L, 19_000L, 1920, 1080, 500_000, roi, true, true),
                        "old line", .8f).decision);
    }

    @Test public void directSoftSubWinsOverSameVisibleLineFromHardsubOcr() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.softSub("episode", 3L, "soft-1", "  你好\n世界  ",
                        10_000L, 11_500L).decision);

        SubtitleInputPipeline.FrameSample frame = new SubtitleInputPipeline.FrameSample(
                "episode", 3L, 10_000L, 1280, 720, 100,
                new SubtitleInputPipeline.Roi(0, 500, 1280, 720), true, true);
        assertEquals(SubtitleInputPipeline.Decision.DUPLICATE,
                pipeline.hardSub(frame, "你好 世界", .95f).decision);
    }

    @Test public void directSoftSubWinsAcrossTheFiveHundredMillisecondBucketBoundary() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.softSub("episode", 3L, "soft-1", "same line", 10_499L, 12_000L).decision);
        SubtitleInputPipeline.FrameSample frame = new SubtitleInputPipeline.FrameSample(
                "episode", 3L, 10_500L, 1280, 720, 100,
                new SubtitleInputPipeline.Roi(0, 500, 1280, 720), true, true);
        assertEquals(SubtitleInputPipeline.Decision.DUPLICATE,
                pipeline.hardSub(frame, "same line", .95f).decision);
    }

    @Test public void softSubAfterHardsubWinsAcrossTheFiveHundredMillisecondBucketBoundary() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        SubtitleInputPipeline.Roi roi = new SubtitleInputPipeline.Roi(0, 500, 1280, 720);
        SubtitleInputPipeline.Outcome hard = pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                "episode", 3L, 10_500L, 1280, 720, 100, roi, true, true),
                "same line", .95f);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT, hard.decision);

        SubtitleInputPipeline.Outcome soft = pipeline.softSub(
                "episode", 3L, "soft-1", "same line", 10_499L, 12_000L);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT, soft.decision);
        assertEquals("ocr-10500", soft.replacedCueId);
    }

    @Test public void crossBucketReplacementUsesTheSameCaseInsensitiveIdentityAsDedupe() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        SubtitleInputPipeline.Roi roi = new SubtitleInputPipeline.Roi(0, 500, 1280, 720);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "episode", 3L, 10_500L, 1280, 720, 100, roi, true, true),
                        "HELLO", .95f).decision);

        SubtitleInputPipeline.Outcome soft = pipeline.softSub(
                "episode", 3L, "soft-1", "hello", 10_499L, 12_000L);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT, soft.decision);
        assertEquals("ocr-10500", soft.replacedCueId);
    }

    @Test public void softSubAllowsUnknownEndTimeSentinel() {
        SubtitleInputPipeline.Outcome outcome = new SubtitleInputPipeline().softSub(
                "episode", 1L, "soft-unknown-end", "line", 500L, -1L);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT, outcome.decision);
        assertEquals(-1L, outcome.cue.endMs);
    }

    @Test public void softSubAfterHardsubReturnsTheExistingInternalCueIdentity() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        SubtitleInputPipeline.Roi roi = new SubtitleInputPipeline.Roi(0, 500, 1280, 720);
        SubtitleInputPipeline.FrameSample frame = new SubtitleInputPipeline.FrameSample(
                "episode", 3L, 10_000L, 1280, 720, 100,
                roi, true, true);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(frame, "same line", .95f).decision);

        SubtitleInputPipeline.Outcome soft = pipeline.softSub(
                "episode", 3L, "soft-1", "same line", 10_200L, 11_500L);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT, soft.decision);
        assertEquals("ocr-10000", soft.replacedCueId);
        assertEquals("soft-1", soft.cue.cueId);
    }

    @Test public void lateSoftSubUsesTheMatchingHardsubIdentityNotTheLatestOne() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        SubtitleInputPipeline.Roi roi = new SubtitleInputPipeline.Roi(0, 500, 1280, 720);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "episode", 3L, 10_000L, 1280, 720, 100, roi, true, true),
                        "line A", .95f).decision);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "episode", 3L, 12_000L, 1280, 720, 100, roi, true, true),
                        "line B", .95f).decision);

        SubtitleInputPipeline.Outcome soft = pipeline.softSub(
                "episode", 3L, "soft-A", "line A", 10_200L, 11_500L);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT, soft.decision);
        assertEquals("ocr-10000", soft.replacedCueId);
    }

    @Test public void delayedSoftSubAfterConfirmedHardsubBlankIsStaleButLaterOccurrenceIsAccepted() {
        SubtitleInputPipeline pipeline = new SubtitleInputPipeline();
        SubtitleInputPipeline.Roi roi = new SubtitleInputPipeline.Roi(0, 500, 1280, 720);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.hardSub(new SubtitleInputPipeline.FrameSample(
                        "episode", 3L, 10_000L, 1280, 720, 100, roi, true, true),
                        "line A", .95f).decision);
        pipeline.hardSubAbsent(new SubtitleInputPipeline.FrameSample(
                "episode", 3L, 10_100L, 1280, 720, 100, roi, true, true));
        pipeline.hardSubAbsent(new SubtitleInputPipeline.FrameSample(
                "episode", 3L, 10_200L, 1280, 720, 100, roi, true, true));

        assertEquals(SubtitleInputPipeline.Decision.STALE,
                pipeline.softSub("episode", 3L, "late-A", "line A", 10_150L, 11_500L).decision);
        assertEquals(SubtitleInputPipeline.Decision.ACCEPT,
                pipeline.softSub("episode", 3L, "later-A", "line A", 22_000L, 23_000L).decision);
    }
}
