package com.mojahid.to_let.util;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/** Saves a downloaded document to the cache and hands it to another app (PDF viewer or share sheet). */
public final class FileOpener {

    /** A downloaded file waiting to be opened. */
    public static final class Downloaded {
        public final String name;
        public final String mime;
        public final byte[] bytes;

        public Downloaded(@NonNull String name, @NonNull String mime, @NonNull byte[] bytes) {
            this.name = name;
            this.mime = mime;
            this.bytes = bytes;
        }
    }

    private FileOpener() {
    }

    public static void open(@NonNull Context ctx, @NonNull Downloaded file) throws IOException {
        File dir = new File(ctx.getCacheDir(), "docs");
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("Cannot create cache folder");
        File out = new File(dir, file.name);
        try (FileOutputStream stream = new FileOutputStream(out)) {
            stream.write(file.bytes);
        }
        Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".docs", out);
        boolean pdf = "application/pdf".equals(file.mime);
        Intent intent = new Intent(pdf ? Intent.ACTION_VIEW : Intent.ACTION_SEND);
        if (pdf) {
            intent.setDataAndType(uri, file.mime);
        } else {
            intent.setType(file.mime);
            intent.putExtra(Intent.EXTRA_STREAM, uri);
        }
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        Intent chooser = Intent.createChooser(intent, file.name);
        chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        ctx.startActivity(chooser);
    }
}
