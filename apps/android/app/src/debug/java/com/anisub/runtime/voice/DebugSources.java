package com.anisub.runtime.voice;

import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;

/**
 * DEBUG BUILDS ONLY (src/debug): a pinned pack URL whose asset name exists in
 * {@code files/debug-packs/} is served from that local file, so an unpublished pack (e.g. the staged
 * voices-en-v1 assets) can be installed on an emulator through the normal verify/install path. The
 * catalog's size and SHA-256 checks still apply. Network URLs use a direct debug-only HTTPS fetcher
 * before falling back to the system DownloadManager; release builds keep the DownloadManager path.
 */
public final class DebugSources {
    private DebugSources() { }

    public static VoicePackManager.FileFetcher wrap(final VoicePackManager.FileFetcher system, Context app) {
        final File dir = new File(app.getFilesDir(), "debug-packs");
        final HttpFetcher direct = new HttpFetcher((url, offset) -> {
            String current = url;
            for (int hop = 0; hop < 4; hop++) {
                if (!VoiceCatalog.allowedRedirect(current)) throw new IOException("host");
                HttpURLConnection connection = (HttpURLConnection) new URL(current).openConnection();
                connection.setInstanceFollowRedirects(false);
                connection.setConnectTimeout(20_000);
                connection.setReadTimeout(30_000);
                connection.setRequestProperty("User-Agent", "AniSub-debug-pack-fetch/1");
                if (offset > 0) connection.setRequestProperty("Range", "bytes=" + offset + "-");
                int code = connection.getResponseCode();
                if (code == HttpURLConnection.HTTP_MOVED_PERM
                        || code == HttpURLConnection.HTTP_MOVED_TEMP
                        || code == HttpURLConnection.HTTP_SEE_OTHER
                        || code == 307 || code == 308) {
                    String location = connection.getHeaderField("Location");
                    connection.disconnect();
                    if (location == null || location.isEmpty()) throw new IOException("redirect");
                    current = URI.create(current).resolve(location).toString();
                    continue;
                }
                if (code != HttpURLConnection.HTTP_OK && code != HttpURLConnection.HTTP_PARTIAL) {
                    connection.disconnect();
                    throw new IOException("http " + code);
                }
                boolean resumed = offset > 0 && code == HttpURLConnection.HTTP_PARTIAL;
                // getContentLengthLong() is API 24; debug installs target minSdk 23 and packs are
                // currently well below the int range, so keep this fetcher API-23 compatible.
                long length = connection.getContentLength();
                return new HttpSource.Response(connection.getInputStream(), length, resumed, connection::disconnect);
            }
            throw new IOException("redirects");
        });
        final HttpFetcher local = new HttpFetcher((url, offset) -> {
            FileInputStream in = new FileInputStream(localFile(dir, url));
            File f = localFile(dir, url);
            long skip = Math.max(0, Math.min(offset, f.length()));
            if (in.skip(skip) != skip) { in.close(); throw new IOException("seek"); }
            return new HttpSource.Response(in, f.length() - skip, skip > 0, null);
        });
        return new VoicePackManager.FileFetcher() {
            @Override public String fetch(String url, File target, long expected, VoicePackManager.Progress p, VoicePackManager.Cancelled c) {
                File f = localFile(dir, url);
                if (f != null && f.isFile()) return local.fetch(url, target, expected, p, c);
                String result = direct.fetch(url, target, expected, p, c);
                return result == null ? null : system.fetch(url, target, expected, p, c);
            }
            @Override public void abort() { local.abort(); direct.abort(); system.abort(); }
        };
    }

    static File localFile(File dir, String url) {
        String name = url.substring(url.lastIndexOf('/') + 1);
        return name.isEmpty() || name.contains("..") ? null : new File(dir, name);
    }
}
