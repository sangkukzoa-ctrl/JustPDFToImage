package com.hsiwan.pdfimage;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.pdf.PdfDocument;
import android.media.ExifInterface;
import android.net.Uri;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Images to a single PDF, using platform classes only.
 *
 * PdfDocument writes the pages and ExifInterface restores camera rotation, so this
 * path adds no dependency, no permission and no network access. Pages are built in
 * cache first and copied into the chosen folder only after the whole document is
 * written, so a failure halfway through never leaves a truncated PDF behind.
 */
final class ImageToPdfEngine {
    private ImageToPdfEngine() { }

    static final class InputImage {
        final Uri uri;
        final String name;
        InputImage(Uri uri, String name) { this.uri = uri; this.name = name; }
    }

    static final class Options {
        static final int PAGE_A4 = 0;
        static final int PAGE_LETTER = 1;
        static final int PAGE_IMAGE = 2;
        static final int FIT_CONTAIN = 0;
        static final int FIT_COVER = 1;

        final int pageSize;
        final int fit;
        final int marginPt;
        final int dpi;
        final String fileName;

        Options(int pageSize, int fit, int marginPt, int dpi, String fileName) {
            this.pageSize = pageSize;
            this.fit = fit;
            this.marginPt = marginPt;
            this.dpi = dpi;
            this.fileName = fileName;
        }
    }

    static final class Result {
        int pagesWritten;
        int pagesFailed;
        boolean cancelled;
        long bytesWritten;
        /** The document this run created, so the UI can open it straight away. */
        Uri outputUri;
        final List<String> errors = new ArrayList<>();

        String describe() {
            StringBuilder sb = new StringBuilder(cancelled
                    ? L10n.t("PDF 생성 취소됨", "PDF creation cancelled")
                    : pagesWritten > 0
                            ? L10n.t("PDF 생성 완료", "PDF created")
                            : L10n.t("PDF를 만들지 못했습니다", "Could not create the PDF"));
            if (pagesWritten > 0) {
                sb.append(L10n.t("\n페이지 ", "\nPages ")).append(pagesWritten).append(L10n.t("장", ""));
                if (bytesWritten > 0) {
                    sb.append(L10n.t(" · 용량 ", " · Size ")).append(humanBytes(bytesWritten));
                }
            }
            if (pagesFailed > 0) {
                sb.append(L10n.t("\n건너뛴 이미지 ", "\nSkipped images ")).append(pagesFailed).append(L10n.t("장", ""));
            }
            if (!errors.isEmpty()) {
                sb.append(L10n.t("\n\n오류 내역:", "\n\nErrors:"));
                for (int i = 0; i < Math.min(8, errors.size()); i++) {
                    sb.append("\n• ").append(errors.get(i));
                }
                if (errors.size() > 8) {
                    sb.append(L10n.t("\n… 외 ", "\n… plus ")).append(errors.size() - 8).append(L10n.t("건", " more"));
                }
            }
            return sb.toString();
        }
    }

    interface Progress { void update(int permille, String message); }

    static Result convert(ContentResolver resolver, File cacheDir, List<InputImage> inputs,
                          Uri folder, Options options, AtomicBoolean cancel, Progress progress) {
        // Nothing may escape: an exception on the worker thread would leave the UI stuck on
        // "starting" with no message, which is indistinguishable from the button doing nothing.
        try {
            return convertInner(resolver, cacheDir, inputs, folder, options, cancel, progress);
        } catch (Throwable unexpected) {
            Result result = new Result();
            result.errors.add(L10n.t("예상하지 못한 오류: ", "Unexpected error: ") + readable(unexpected));
            return result;
        }
    }

    private static Result convertInner(ContentResolver resolver, File cacheDir, List<InputImage> inputs,
                                       Uri folder, Options options, AtomicBoolean cancel,
                                       Progress progress) {
        Result result = new Result();
        if (inputs.isEmpty()) {
            result.errors.add(L10n.t("선택한 이미지가 없습니다.", "No images selected."));
            return result;
        }
        File temp = null;
        PdfDocument document = new PdfDocument();
        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        try {
            temp = File.createTempFile("image_pdf_", ".pdf", cacheDir);
            final int total = inputs.size();
            for (int index = 0; index < total; index++) {
                if (cancel.get()) { result.cancelled = true; break; }
                InputImage input = inputs.get(index);
                progress.update(1000 * index / total,
                        L10n.t("이미지 준비 ", "Preparing image ") + (index + 1) + "/" + total + " · " + input.name);
                File source = null;
                Bitmap bitmap = null;
                try {
                    source = copyToCache(resolver, input.uri, cacheDir, cancel);
                    int[] raw = readBounds(source);
                    int orientation = readOrientation(source);
                    int[] size = orientedSize(raw[0], raw[1], orientation);
                    int[] page = pageSize(options, size[0], size[1]);
                    RectF content = contentRect(page[0], page[1], options);
                    RectF drawn = drawnRect(content, size[0], size[1], options);
                    bitmap = decode(source, raw[0], raw[1], orientation, pixelBudget(drawn, options.dpi));

                    PdfDocument.PageInfo info =
                            new PdfDocument.PageInfo.Builder(page[0], page[1], index + 1).create();
                    PdfDocument.Page pdfPage = document.startPage(info);
                    try {
                        Canvas canvas = pdfPage.getCanvas();
                        canvas.drawColor(Color.WHITE);
                        Matrix matrix = new Matrix();
                        matrix.setRectToRect(
                                new RectF(0, 0, bitmap.getWidth(), bitmap.getHeight()),
                                drawn, Matrix.ScaleToFit.FILL);
                        canvas.save();
                        canvas.clipRect(content);
                        canvas.drawBitmap(bitmap, matrix, paint);
                        canvas.restore();
                        document.finishPage(pdfPage);
                        result.pagesWritten++;
                    } catch (RuntimeException | OutOfMemoryError drawError) {
                        try { document.finishPage(pdfPage); } catch (Exception ignored) { }
                        result.pagesFailed++;
                        result.errors.add(input.name + ": " + readable(drawError));
                    }
                } catch (OutOfMemoryError oom) {
                    result.pagesFailed++;
                    result.errors.add(input.name
                            + L10n.t(": 메모리 부족. 해상도를 낮춰 다시 시도하세요.",
                                     ": Out of memory. Try a lower resolution."));
                    System.gc();
                } catch (CancellationException cancelled) {
                    result.cancelled = true;
                    break;
                } catch (Exception e) {
                    result.pagesFailed++;
                    result.errors.add(input.name + ": " + readable(e));
                } finally {
                    if (bitmap != null) bitmap.recycle();
                    if (source != null) {
                        //noinspection ResultOfMethodCallIgnored
                        source.delete();
                    }
                }
                progress.update((int) ((index + 1d) * 1000 / total),
                        (index + 1) + "/" + total
                                + L10n.t(" 이미지 · 페이지 ", " images · pages ") + result.pagesWritten);
            }

            if (!result.cancelled && result.pagesWritten > 0) {
                progress.update(990, L10n.t("PDF 저장 중…", "Writing PDF…"));
                try (OutputStream out = new BufferedOutputStream(new FileOutputStream(temp), 65536)) {
                    document.writeTo(out);
                }
                result.bytesWritten = temp.length();
                writeToFolder(resolver, temp, folder, options.fileName, result);
            } else if (!result.cancelled) {
                result.errors.add(L10n.t("PDF로 만들 수 있는 이미지가 없습니다.",
                        "No image could be turned into a PDF page."));
            }
        } catch (OutOfMemoryError oom) {
            result.errors.add(L10n.t("메모리 부족으로 PDF를 저장하지 못했습니다.",
                    "Out of memory; the PDF was not saved."));
        } catch (Exception e) {
            result.errors.add(L10n.t("PDF를 저장하지 못했습니다: ", "Could not save the PDF: ") + readable(e));
        } finally {
            try { document.close(); } catch (Exception ignored) { }
            if (temp != null) {
                //noinspection ResultOfMethodCallIgnored
                temp.delete();
            }
        }
        if (cancel.get()) result.cancelled = true;
        if (!result.cancelled && result.pagesWritten > 0) {
            progress.update(1000, L10n.t("PDF 생성 완료", "PDF created"));
        }
        return result;
    }

    private static File copyToCache(ContentResolver resolver, Uri uri, File cacheDir,
                                    AtomicBoolean cancel) throws IOException {
        File temp = File.createTempFile("image_src_", ".img", cacheDir);
        boolean complete = false;
        try (InputStream in = resolver.openInputStream(uri)) {
            if (in == null) throw new IOException(L10n.t("이미지를 열 수 없습니다.", "Could not open the image."));
            try (OutputStream out = new BufferedOutputStream(new FileOutputStream(temp), 65536)) {
                byte[] buffer = new byte[65536];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    if (cancel.get()) throw new CancellationException();
                    out.write(buffer, 0, read);
                }
            }
            complete = true;
            return temp;
        } finally {
            if (!complete) {
                //noinspection ResultOfMethodCallIgnored
                temp.delete();
            }
        }
    }

    private static int[] readBounds(File file) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException(L10n.t("이미지 형식을 읽을 수 없습니다. HEIC 등은 기기 지원 여부에 따라 열리지 않을 수 있습니다.",
                    "Unsupported or unreadable image format. HEIC may not open on every device."));
        }
        return new int[]{bounds.outWidth, bounds.outHeight};
    }

    private static int readOrientation(File file) {
        try {
            ExifInterface exif = new ExifInterface(file.getAbsolutePath());
            return exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (Exception | Error ignored) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
    }

    private static int[] orientedSize(int width, int height, int orientation) {
        return PdfLayout.orientedSize(width, height, orientation);
    }

    // The geometry lives in PdfLayout so plain Java tests can cover it without an emulator.
    private static int[] pageSize(Options options, int imageWidth, int imageHeight) {
        return PdfLayout.pageSize(options.pageSize, imageWidth, imageHeight);
    }

    private static RectF contentRect(int pageWidth, int pageHeight, Options options) {
        float[] r = PdfLayout.contentRect(pageWidth, pageHeight, options.pageSize, options.marginPt);
        return new RectF(r[0], r[1], r[2], r[3]);
    }

    private static RectF drawnRect(RectF content, int imageWidth, int imageHeight, Options options) {
        float[] c = {content.left, content.top, content.right, content.bottom};
        float[] r = PdfLayout.drawnRect(c, imageWidth, imageHeight, options.pageSize, options.fit);
        return new RectF(r[0], r[1], r[2], r[3]);
    }

    private static int pixelBudget(RectF drawn, int dpi) {
        float[] r = {drawn.left, drawn.top, drawn.right, drawn.bottom};
        return PdfLayout.pixelBudget(r, dpi);
    }

    private static Bitmap decode(File file, int rawWidth, int rawHeight, int orientation,
                                 int maxPixels) throws IOException {
        int sample = 1;
        while (true) {
            long width = Math.max(1, rawWidth / sample);
            long height = Math.max(1, rawHeight / sample);
            if (width * height <= maxPixels) break;
            if (sample >= 4096) break;
            sample *= 2;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap decoded = BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        if (decoded == null) {
            throw new IOException(L10n.t("이미지를 디코드하지 못했습니다.", "Could not decode the image."));
        }
        Matrix matrix = orientationMatrix(orientation);
        if (matrix == null) return decoded;
        Bitmap rotated;
        try {
            rotated = Bitmap.createBitmap(decoded, 0, 0,
                    decoded.getWidth(), decoded.getHeight(), matrix, true);
        } catch (RuntimeException | OutOfMemoryError e) {
            decoded.recycle();
            throw e;
        }
        if (rotated != decoded) decoded.recycle();
        return rotated;
    }

    private static Matrix orientationMatrix(int orientation) {
        Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                matrix.setScale(-1, 1);
                return matrix;
            case ExifInterface.ORIENTATION_ROTATE_180:
                matrix.setRotate(180);
                return matrix;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                matrix.setScale(1, -1);
                return matrix;
            case ExifInterface.ORIENTATION_TRANSPOSE:
                matrix.setRotate(90);
                matrix.postScale(-1, 1);
                return matrix;
            case ExifInterface.ORIENTATION_ROTATE_90:
                matrix.setRotate(90);
                return matrix;
            case ExifInterface.ORIENTATION_TRANSVERSE:
                matrix.setRotate(-90);
                matrix.postScale(-1, 1);
                return matrix;
            case ExifInterface.ORIENTATION_ROTATE_270:
                matrix.setRotate(-90);
                return matrix;
            default:
                return null;
        }
    }

    private static void copyToDestination(ContentResolver resolver, File source, Uri destination)
            throws IOException {
        // Providers differ in which write modes they accept, so try the strict ones first and
        // keep the last failure to report if none of them work.
        IOException last = null;
        for (String mode : new String[]{"w", "wt", "rw"}) {
            try (InputStream in = new FileInputStream(source);
                 OutputStream out = resolver.openOutputStream(destination, mode)) {
                if (out == null) throw new IOException(L10n.t("PDF를 저장할 수 없습니다.", "Could not write the PDF."));
                byte[] buffer = new byte[65536];
                int read;
                while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
                out.flush();
                return;
            } catch (IOException e) {
                last = e;
            }
        }
        throw last != null ? last
                : new IOException(L10n.t("PDF를 저장할 수 없습니다.", "Could not write the PDF."));
    }

    /**
     * Creates the file inside the folder the user chose and copies the finished PDF into it.
     *
     * The app, not the user, decides the name: PdfLayout guarantees exactly one lower-case
     * ".pdf". Nothing is created until the whole document already exists in cache, and a failed
     * copy deletes the document again, so a broken run never leaves a half-written PDF behind.
     */
    private static void writeToFolder(ContentResolver resolver, File source, Uri folder,
                                      String requestedName, Result result) throws IOException {
        DocumentStorage storage = new DocumentStorage(resolver, folder);
        String name = PdfLayout.pdfFileName(requestedName, L10n.t("문서", "Document"));
        Uri target = storage.createFile(storage.root(), storage.rootNames(), name, "application/pdf");
        try {
            copyToDestination(resolver, source, target);
            result.outputUri = target;
        } catch (IOException e) {
            storage.deleteIfPossible(target);
            throw e;
        }
    }

    static String humanBytes(long bytes) {
        if (bytes < 1024L) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024.0) return String.format(Locale.ROOT, "%.0f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024.0) return String.format(Locale.ROOT, "%.1f MB", mb);
        return String.format(Locale.ROOT, "%.2f GB", mb / 1024.0);
    }

    /** Strips the image extension so the PDF can reuse the stem. */
    static String cleanImageBaseName(String fileName) {
        return PdfLayout.cleanImageBaseName(fileName);
    }

    static String pdfFileName(String requested, String fallback) {
        return PdfLayout.pdfFileName(requested, fallback);
    }

    static String pdfStem(String requested, String fallback) {
        return PdfLayout.pdfStem(requested, fallback);
    }

    private static String readable(Throwable e) {
        String message = e.getMessage();
        return message != null && !message.isEmpty() ? message : e.getClass().getSimpleName();
    }
}
