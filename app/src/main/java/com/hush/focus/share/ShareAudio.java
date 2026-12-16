package com.hush.focus.share;

import android.app.Activity;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.core.content.FileProvider;

import com.hush.focus.R;
import com.hush.focus.data.local.Sound;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Audio controller for share.
 */
public final class ShareAudio {

    private static final ExecutorService IO = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "hush-share-audio");
        thread.setDaemon(true);
        return thread;
    });
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private ShareAudio() {
    }



    /**
     * Shares preview.
     *
     * @param context application context
     * @param sound sound data
     * @return a future containing the result
     */
    public static CompletableFuture<Boolean> sharePreview(Context context, Sound sound) {
        if (sound.previewUrl == null || sound.previewUrl.trim().isEmpty()) {
            return CompletableFuture.completedFuture(false);
        }
        Context cacheContext = context.getApplicationContext();
        return CompletableFuture.supplyAsync(() -> {
            try {
                return cachePreview(cacheContext, sound);
            } catch (Exception error) {
                return null;
            }
        }, IO).thenCompose(file -> {
            if (file == null) {
                return CompletableFuture.completedFuture(false);
            }
            CompletableFuture<Boolean> launched = new CompletableFuture<>();
            MAIN.post(() -> launched.complete(launchChooser(context, file)));
            return launched;
        });
    }



    /**
     * Cache preview.
     *
     * @param context application context
     * @param sound sound data
     * @return the resulting value
     */
    private static File cachePreview(Context context, Sound sound) throws IOException {
        File directory = new File(context.getCacheDir(), "audio");
        directory.mkdirs();
        boolean isBundled = sound.previewUrl.startsWith("android.resource://");
        String lower = sound.previewUrl.toLowerCase(Locale.ROOT);
        boolean isOgg = isBundled || lower.endsWith(".ogg");
        boolean isWav = lower.endsWith(".wav");
        String extension = isWav ? "wav" : isOgg ? "ogg" : "mp3";
        File file = new File(directory, "hush-preview-" + sound.id + "." + extension);
        if (file.exists() && file.length() > 0L) {
            return file;
        }

        InputStream input;
        if (isBundled) {
            input = context.getContentResolver().openInputStream(Uri.parse(sound.previewUrl));
            if (input == null) {
                throw new IOException("Could not open bundled preview");
            }
        } else {
            HttpURLConnection connection =
                    (HttpURLConnection) new URL(sound.previewUrl).openConnection();
            connection.setConnectTimeout(15_000);
            connection.setReadTimeout(20_000);
            input = connection.getInputStream();
        }
        try (InputStream source = input;
             OutputStream output = new FileOutputStream(file)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = source.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
        }
        return file;
    }



    /**
     * Launch chooser.
     *
     * @param context application context
     * @param file the file
     * @return true when the condition holds
     */
    private static boolean launchChooser(Context context, File file) {
        try {
            Uri uri = FileProvider.getUriForFile(
                    context,
                    context.getPackageName() + ".fileprovider",
                    file
            );
            String name = file.getName().toLowerCase(Locale.ROOT);
            String mime;
            if (name.endsWith(".wav")) {
                mime = "audio/wav";
            } else if (name.endsWith(".ogg")) {
                mime = "audio/ogg";
            } else {
                mime = "audio/mpeg";
            }
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType(mime);
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.setClipData(ClipData.newRawUri("hush-preview", uri));
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Intent chooser = Intent.createChooser(
                    send,
                    context.getString(R.string.share_chooser_title)
            );
            chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (!(context instanceof Activity)) {
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            context.startActivity(chooser);
            return true;
        } catch (RuntimeException error) {
            return false;
        }
    }
}
