package com.mojahid.to_let.util;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

/**
 * Prepares image URIs into multipart/form-data parts named "images"
 * matching the Media API contract (JPEG/PNG/WebP magic bytes, max 5 MB each).
 */
public final class ImageUploadHelper {

    public static final long MAX_FILE_BYTES = 5L * 1024L * 1024L;
    private static final int MAX_DIMENSION_PX = 1920;

    private ImageUploadHelper() {
    }

    public static final class PreparedPart {
        @NonNull
        public final MultipartBody.Part part;
        public final int sizeBytes;

        PreparedPart(@NonNull MultipartBody.Part part, int sizeBytes) {
            this.part = part;
            this.sizeBytes = sizeBytes;
        }
    }

    @NonNull
    public static List<MultipartBody.Part> prepareImageParts(
            @NonNull Context context,
            @NonNull List<Uri> uris
    ) throws IOException {
        List<MultipartBody.Part> parts = new ArrayList<>(uris.size());
        ContentResolver resolver = context.getApplicationContext().getContentResolver();
        for (int i = 0; i < uris.size(); i++) {
            Uri uri = uris.get(i);
            PreparedPart prepared = prepareSinglePart(resolver, uri, i);
            parts.add(prepared.part);
        }
        return parts;
    }

    @NonNull
    public static PreparedPart prepareSinglePart(
            @NonNull ContentResolver resolver,
            @NonNull Uri uri,
            int index
    ) throws IOException {
        byte[] raw = readAllBytes(resolver, uri);
        if (raw.length == 0) {
            throw new IOException("Selected image is empty.");
        }

        // PDFs are accepted for purpose=document; the server rejects them for the image purposes.
        if (raw.length >= 4 && raw[0] == '%' && raw[1] == 'P' && raw[2] == 'D' && raw[3] == 'F') {
            if (raw.length > MAX_FILE_BYTES) {
                throw new IOException("The PDF exceeds the 5 MB limit.");
            }
            RequestBody pdf = RequestBody.create(raw, MediaType.parse("application/pdf"));
            return new PreparedPart(MultipartBody.Part.createFormData("images", "document_" + index + ".pdf", pdf), raw.length);
        }

        String detectedMime = detectImageMimeByMagicBytes(raw);
        if (detectedMime != null && raw.length <= MAX_FILE_BYTES) {
            String ext = extensionForMime(detectedMime);
            RequestBody body = RequestBody.create(raw, MediaType.parse(detectedMime));
            MultipartBody.Part part = MultipartBody.Part.createFormData("images", "image_" + index + "." + ext, body);
            return new PreparedPart(part, raw.length);
        }

        // Decode & re-encode as JPEG if unsupported format (e.g. HEIC) or > 5 MB.
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(raw, 0, raw.length, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("Selected file is not a supported image.");
        }

        BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
        decodeOpts.inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX, MAX_DIMENSION_PX);
        Bitmap bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.length, decodeOpts);
        if (bitmap == null) {
            throw new IOException("Could not decode the selected image.");
        }

        try {
            byte[] jpegBytes = compressToLimit(bitmap);
            RequestBody body = RequestBody.create(jpegBytes, MediaType.parse("image/jpeg"));
            MultipartBody.Part part = MultipartBody.Part.createFormData("images", "image_" + index + ".jpg", body);
            return new PreparedPart(part, jpegBytes.length);
        } finally {
            bitmap.recycle();
        }
    }

    @Nullable
    static String detectImageMimeByMagicBytes(@NonNull byte[] bytes) {
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A) {
            return "image/png";
        }
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    private static String extensionForMime(@NonNull String mime) {
        switch (mime) {
            case "image/png":
                return "png";
            case "image/webp":
                return "webp";
            default:
                return "jpg";
        }
    }

    private static int calculateInSampleSize(int width, int height, int reqWidth, int reqHeight) {
        int inSampleSize = 1;
        if (height > reqHeight || width > reqWidth) {
            int halfHeight = height / 2;
            int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }

    @NonNull
    private static byte[] compressToLimit(@NonNull Bitmap bitmap) throws IOException {
        int quality = 88;
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        while (quality >= 35) {
            baos.reset();
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos);
            if (baos.size() <= MAX_FILE_BYTES) {
                return baos.toByteArray();
            }
            quality -= 12;
        }
        throw new IOException("Image exceeds the 5 MB limit even after compression.");
    }

    @NonNull
    private static byte[] readAllBytes(@NonNull ContentResolver resolver, @NonNull Uri uri) throws IOException {
        try (InputStream is = resolver.openInputStream(uri)) {
            if (is == null) {
                throw new IOException("Unable to read selected file.");
            }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[16384];
            int read;
            while ((read = is.read(chunk)) != -1) {
                buffer.write(chunk, 0, read);
                if (buffer.size() > 25 * 1024 * 1024) {
                    throw new IOException("Selected image file is too large.");
                }
            }
            return buffer.toByteArray();
        }
    }
}
