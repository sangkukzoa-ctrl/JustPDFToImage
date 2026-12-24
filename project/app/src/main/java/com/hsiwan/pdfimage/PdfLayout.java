package com.hsiwan.pdfimage;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Page geometry and file naming for the image to PDF path.
 *
 * Deliberately free of Android imports: the whole layout can then be exercised by plain Java
 * tests in CI, without an emulator. ImageToPdfEngine owns the pixels, this owns the numbers.
 * Every value is in PostScript points (1/72 inch), which is what PdfDocument expects.
 *
 * Public because the CI test lives outside this package and compiles against this file alone.
 */
public final class PdfLayout {
    private PdfLayout() { }

    public static final int PAGE_A4 = 0;
    public static final int PAGE_LETTER = 1;
    public static final int PAGE_IMAGE = 2;
    public static final int FIT_CONTAIN = 0;
    public static final int FIT_COVER = 1;

    public static final int A4_WIDTH = 595;
    public static final int A4_HEIGHT = 842;
    public static final int LETTER_WIDTH = 612;
    public static final int LETTER_HEIGHT = 792;
    /** Longest side of a "fit to image" page, in points. */
    public static final double IMAGE_PAGE_LONGEST = 842.0;
    /** Hard ceiling on decoded pixels per page, so a huge photo cannot exhaust the heap. */
    public static final int MAX_PIXELS = 18_000_000;

    /** EXIF orientation values, repeated here so this class needs no Android import. */
    public static final int ORIENTATION_NORMAL = 1;
    public static final int ORIENTATION_FLIP_HORIZONTAL = 2;
    public static final int ORIENTATION_ROTATE_180 = 3;
    public static final int ORIENTATION_FLIP_VERTICAL = 4;
    public static final int ORIENTATION_TRANSPOSE = 5;
    public static final int ORIENTATION_ROTATE_90 = 6;
    public static final int ORIENTATION_TRANSVERSE = 7;
    public static final int ORIENTATION_ROTATE_270 = 8;

    public static int[] pageSize(int pageKind, int imageWidth, int imageHeight) {
        if (pageKind == PAGE_LETTER) return new int[]{LETTER_WIDTH, LETTER_HEIGHT};
        if (pageKind == PAGE_A4) return new int[]{A4_WIDTH, A4_HEIGHT};
        double longest = Math.max(imageWidth, imageHeight);
        double scale = IMAGE_PAGE_LONGEST / longest;
        return new int[]{
                (int) Math.max(1, Math.round(imageWidth * scale)),
                (int) Math.max(1, Math.round(imageHeight * scale))
        };
    }

    /** Printable area: the page inset by the margin, clamped so it can never collapse. */
    public static float[] contentRect(int pageWidth, int pageHeight, int pageKind, int marginPt) {
        int margin = pageKind == PAGE_IMAGE ? 0 : marginPt;
        float limit = Math.min(pageWidth, pageHeight) / 4f;
        float m = Math.min(margin, limit);
        return new float[]{m, m, pageWidth - m, pageHeight - m};
    }

    /**
     * Where the image lands inside the content rect.
     * FIT_CONTAIN keeps the whole image and leaves margins; FIT_COVER fills the page and crops.
     * Both keep the aspect ratio, so nothing is ever stretched.
     */
    public static float[] drawnRect(float[] content, int imageWidth, int imageHeight,
                                    int pageKind, int fit) {
        float contentWidth = content[2] - content[0];
        float contentHeight = content[3] - content[1];
        float scaleX = contentWidth / imageWidth;
        float scaleY = contentHeight / imageHeight;
        boolean cover = pageKind != PAGE_IMAGE && fit == FIT_COVER;
        float scale = cover ? Math.max(scaleX, scaleY) : Math.min(scaleX, scaleY);
        float width = imageWidth * scale;
        float height = imageHeight * scale;
        float left = content[0] + (contentWidth - width) / 2f;
        float top = content[1] + (contentHeight - height) / 2f;
        return new float[]{left, top, left + width, top + height};
    }

    /** Decoded pixel budget for one page at the chosen DPI, capped by MAX_PIXELS. */
    public static int pixelBudget(float[] drawn, int dpi) {
        double scale = dpi / 72.0;
        double width = drawn[2] - drawn[0];
        double height = drawn[3] - drawn[1];
        double pixels = width * scale * height * scale;
        if (pixels < 1d) return 1;
        if (pixels > MAX_PIXELS) return MAX_PIXELS;
        return (int) Math.round(pixels);
    }

    /** Swaps width and height for the four EXIF orientations that turn the image sideways. */
    public static int[] orientedSize(int width, int height, int orientation) {
        switch (orientation) {
            case ORIENTATION_TRANSPOSE:
            case ORIENTATION_ROTATE_90:
            case ORIENTATION_TRANSVERSE:
            case ORIENTATION_ROTATE_270:
                return new int[]{height, width};
            default:
                return new int[]{width, height};
        }
    }

    // ------------------------------------------------------------------ naming

    /**
     * Extensions this app itself deals with. Only these are folded out of a typed name, so a
     * name the user means literally ("보고서.v2", "a.b.c.d.e") survives untouched while
     * "report.jpg" still becomes "report".
     */
    private static final Set<String> KNOWN_EXTENSIONS = new HashSet<>(Arrays.asList(
            "pdf", "jpg", "jpeg", "jpe", "jfif", "png", "heic", "heif", "webp",
            "bmp", "gif", "tif", "tiff", "dng", "avif"));

    /** Characters no SAF provider accepts, plus the dots and spaces Windows hides. */
    private static String sanitize(String value) {
        String s = value == null ? "" : value.trim();
        s = s.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        s = s.replaceAll("^[. ]+", "");
        s = s.replaceAll("[. ]+$", "");
        return s;
    }

    private static boolean isKnownExtension(String tail) {
        return KNOWN_EXTENSIONS.contains(tail.toLowerCase(Locale.ROOT));
    }

    /**
     * Removes trailing extensions, but only the ones this app recognises as file types.
     * "report.jpg" and "report.pdf.pdf" both become "report"; "보고서.v2" and "a.b.c.d.e" are
     * kept, because a dot followed by arbitrary text is part of the name, not an extension.
     * Does not trim, so it is safe to run on every keystroke in the name field.
     */
    public static String stripKnownExtensions(String name) {
        String s = name == null ? "" : name;
        while (true) {
            int dot = s.lastIndexOf('.');
            if (dot <= 0 || dot == s.length() - 1) break;
            if (!isKnownExtension(s.substring(dot + 1))) break;
            s = s.substring(0, dot);
        }
        return s;
    }

    /** Strips the image extension so the PDF can reuse the stem. */
    public static String cleanImageBaseName(String fileName) {
        String s = sanitize(stripKnownExtensions(fileName));
        return s.isEmpty() ? L10n.t("이미지", "Image") : s;
    }

    /**
     * The name the app will actually write, minus the extension. Everything the user can
     * influence ends up here; the extension is added back by the app alone.
     */
    public static String pdfStem(String requested, String fallback) {
        String stem = sanitize(stripKnownExtensions(sanitize(requested)));
        if (stem.isEmpty()) stem = sanitize(stripKnownExtensions(fallback));
        if (stem.isEmpty()) stem = L10n.t("문서", "Document");
        return stem;
    }

    /**
     * The only place the app decides what a PDF is called. The extension is not negotiable:
     * whatever the user typed, the result ends in exactly one lower-case ".pdf".
     */
    public static String pdfFileName(String requested, String fallback) {
        return pdfStem(requested, fallback) + ".pdf";
    }
}
