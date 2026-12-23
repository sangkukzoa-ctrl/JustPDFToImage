package com.hsiwan.pdfimage;

import java.util.Locale;

/**
 * Page geometry and file naming for the image to PDF path.
 *
 * Deliberately free of Android imports: the whole layout can then be exercised by plain Java
 * tests in CI, without an emulator. ImageToPdfEngine owns the pixels, this owns the numbers.
 * Every value is in PostScript points (1/72 inch), which is what PdfDocument expects.
 */
final class PdfLayout {
    private PdfLayout() { }

    static final int PAGE_A4 = 0;
    static final int PAGE_LETTER = 1;
    static final int PAGE_IMAGE = 2;
    static final int FIT_CONTAIN = 0;
    static final int FIT_COVER = 1;

    static final int A4_WIDTH = 595;
    static final int A4_HEIGHT = 842;
    static final int LETTER_WIDTH = 612;
    static final int LETTER_HEIGHT = 792;
    /** Longest side of a "fit to image" page, in points. */
    static final double IMAGE_PAGE_LONGEST = 842.0;
    /** Hard ceiling on decoded pixels per page, so a huge photo cannot exhaust the heap. */
    static final int MAX_PIXELS = 18_000_000;

    /** EXIF orientation values, repeated here so this class needs no Android import. */
    static final int ORIENTATION_NORMAL = 1;
    static final int ORIENTATION_FLIP_HORIZONTAL = 2;
    static final int ORIENTATION_ROTATE_180 = 3;
    static final int ORIENTATION_FLIP_VERTICAL = 4;
    static final int ORIENTATION_TRANSPOSE = 5;
    static final int ORIENTATION_ROTATE_90 = 6;
    static final int ORIENTATION_TRANSVERSE = 7;
    static final int ORIENTATION_ROTATE_270 = 8;

    static int[] pageSize(int pageKind, int imageWidth, int imageHeight) {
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
    static float[] contentRect(int pageWidth, int pageHeight, int pageKind, int marginPt) {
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
    static float[] drawnRect(float[] content, int imageWidth, int imageHeight,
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
    static int pixelBudget(float[] drawn, int dpi) {
        double scale = dpi / 72.0;
        double width = drawn[2] - drawn[0];
        double height = drawn[3] - drawn[1];
        double pixels = width * scale * height * scale;
        if (pixels < 1d) return 1;
        if (pixels > MAX_PIXELS) return MAX_PIXELS;
        return (int) Math.round(pixels);
    }

    /** Swaps width and height for the four EXIF orientations that turn the image sideways. */
    static int[] orientedSize(int width, int height, int orientation) {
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

    /** Strips the image extension so the PDF can reuse the stem. */
    static String cleanImageBaseName(String fileName) {
        String s = fileName == null ? L10n.t("이미지", "Image") : fileName.trim();
        int dot = s.lastIndexOf('.');
        if (dot > 0) s = s.substring(0, dot);
        s = s.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        s = s.replaceAll("[. ]+$", "").trim();
        return s.isEmpty() ? L10n.t("이미지", "Image") : s;
    }

    static String pdfFileName(String requested, String fallback) {
        String s = requested == null ? "" : requested.trim();
        if (s.isEmpty()) s = fallback;
        s = s.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        s = s.replaceAll("[. ]+$", "").trim();
        if (s.isEmpty()) s = fallback;
        if (!s.toLowerCase(Locale.ROOT).endsWith(".pdf")) s = s + ".pdf";
        return s;
    }
}
