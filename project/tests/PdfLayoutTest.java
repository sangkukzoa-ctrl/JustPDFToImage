import com.hsiwan.pdfimage.PdfLayout;

/**
 * Plain Java tests for the image to PDF page geometry. No emulator, no Android SDK:
 * CI compiles this against PdfLayout.java alone and runs it in a second.
 *
 * These cover the arithmetic behind device checklist items T4 (page order geometry),
 * T5 (rotation), T6 (fit vs cover), T7 (margin) and T8 (DPI budget).
 */
public class PdfLayoutTest {
    static int checks = 0;

    static void eq(String label, long expected, long actual) {
        checks++;
        if (expected != actual) throw new AssertionError(label + ": expected " + expected + ", got " + actual);
    }

    static void near(String label, double expected, double actual, double tolerance) {
        checks++;
        if (Math.abs(expected - actual) > tolerance) {
            throw new AssertionError(label + ": expected " + expected + " +/- " + tolerance + ", got " + actual);
        }
    }

    static void isTrue(String label, boolean value) {
        checks++;
        if (!value) throw new AssertionError(label);
    }

    static void eqStr(String label, String expected, String actual) {
        checks++;
        if (!expected.equals(actual)) throw new AssertionError(label + ": expected '" + expected + "', got '" + actual + "'");
    }

    static void notEmpty(String label, String value) {
        checks++;
        if (value == null || value.isEmpty()) throw new AssertionError(label + ": was empty");
    }

    public static void main(String[] args) {
        // --- page sizes -------------------------------------------------------
        int[] a4 = PdfLayout.pageSize(PdfLayout.PAGE_A4, 4000, 3000);
        eq("A4 width", 595, a4[0]);
        eq("A4 height", 842, a4[1]);

        int[] letter = PdfLayout.pageSize(PdfLayout.PAGE_LETTER, 4000, 3000);
        eq("Letter width", 612, letter[0]);
        eq("Letter height", 792, letter[1]);

        int[] landscape = PdfLayout.pageSize(PdfLayout.PAGE_IMAGE, 4000, 3000);
        eq("fit-to-image long side", 842, landscape[0]);
        eq("fit-to-image short side", 632, landscape[1]);

        int[] portrait = PdfLayout.pageSize(PdfLayout.PAGE_IMAGE, 3000, 4000);
        eq("fit-to-image portrait width", 632, portrait[0]);
        eq("fit-to-image portrait height", 842, portrait[1]);

        // --- content rect -----------------------------------------------------
        float[] full = PdfLayout.contentRect(595, 842, PdfLayout.PAGE_A4, 0);
        near("no margin left", 0, full[0], 0.001);
        near("no margin right", 595, full[2], 0.001);

        float[] normal = PdfLayout.contentRect(595, 842, PdfLayout.PAGE_A4, 14);
        near("5mm margin left", 14, normal[0], 0.001);
        near("5mm margin bottom", 842 - 14, normal[3], 0.001);

        float[] wide = PdfLayout.contentRect(595, 842, PdfLayout.PAGE_A4, 28);
        near("10mm margin left", 28, wide[0], 0.001);
        isTrue("wider margin shrinks the content", wide[2] - wide[0] < normal[2] - normal[0]);

        float[] clamped = PdfLayout.contentRect(595, 842, PdfLayout.PAGE_A4, 10000);
        near("margin is clamped to a quarter of the short side", 148.75, clamped[0], 0.01);

        float[] imagePage = PdfLayout.contentRect(842, 632, PdfLayout.PAGE_IMAGE, 28);
        near("fit-to-image ignores the margin", 0, imagePage[0], 0.001);

        // --- drawn rect: contain ---------------------------------------------
        float[] contain = PdfLayout.drawnRect(full, 4000, 3000, PdfLayout.PAGE_A4, PdfLayout.FIT_CONTAIN);
        near("contain width fills A4", 595, contain[2] - contain[0], 0.01);
        near("contain height keeps the aspect", 446.25, contain[3] - contain[1], 0.01);
        near("contain is vertically centred", 197.875, contain[1], 0.01);
        isTrue("contain never crops", contain[0] >= -0.01 && contain[2] <= 595.01);

        float[] tallContain = PdfLayout.drawnRect(full, 3000, 4000, PdfLayout.PAGE_A4, PdfLayout.FIT_CONTAIN);
        near("portrait contain width", 595, tallContain[2] - tallContain[0], 0.01);
        near("portrait contain height", 793.333, tallContain[3] - tallContain[1], 0.01);
        near("portrait contain is horizontally centred", 0, tallContain[0], 0.01);

        // --- drawn rect: cover ------------------------------------------------
        float[] cover = PdfLayout.drawnRect(full, 4000, 3000, PdfLayout.PAGE_A4, PdfLayout.FIT_COVER);
        near("cover height fills A4", 842, cover[3] - cover[1], 0.01);
        near("cover width overflows", 1122.667, cover[2] - cover[0], 0.01);
        isTrue("cover crops on both sides", cover[0] < -0.01 && cover[2] > 595.01);

        float[] tallCover = PdfLayout.drawnRect(full, 3000, 4000, PdfLayout.PAGE_A4, PdfLayout.FIT_COVER);
        near("portrait cover width fills A4", 595, tallCover[2] - tallCover[0], 0.01);
        near("portrait cover height overflows", 793.333, tallCover[3] - tallCover[1], 0.01);

        // fit-to-image must never crop, whatever the fit setting says
        float[] imageFit = PdfLayout.drawnRect(imagePage, 4000, 3000, PdfLayout.PAGE_IMAGE, PdfLayout.FIT_COVER);
        near("fit-to-image ignores cover", 0, imageFit[0], 0.01);
        near("fit-to-image fills exactly", 842, imageFit[2] - imageFit[0], 0.01);

        // --- aspect ratio is never distorted ---------------------------------
        double sourceAspect = 4000d / 3000d;
        double containAspect = (contain[2] - contain[0]) / (contain[3] - contain[1]);
        near("contain keeps the aspect ratio", sourceAspect, containAspect, 0.001);
        double coverAspect = (cover[2] - cover[0]) / (cover[3] - cover[1]);
        near("cover keeps the aspect ratio", sourceAspect, coverAspect, 0.001);

        // --- DPI budget -------------------------------------------------------
        int at150 = PdfLayout.pixelBudget(contain, 150);
        int at200 = PdfLayout.pixelBudget(contain, 200);
        int at300 = PdfLayout.pixelBudget(contain, 300);
        isTrue("150 < 200 < 300 pixel budget", at150 < at200 && at200 < at300);
        near("200 DPI budget for A4 contain", 2048757, at200, 2000);
        near("300 DPI is 2.25x the 200 DPI area", 2.25, (double) at300 / at200, 0.01);

        float[] huge = {0, 0, 20000, 20000};
        eq("pixel budget is capped", PdfLayout.MAX_PIXELS, PdfLayout.pixelBudget(huge, 300));

        float[] tiny = {0, 0, 0.01f, 0.01f};
        eq("pixel budget never reaches zero", 1, PdfLayout.pixelBudget(tiny, 150));

        // --- EXIF orientation -------------------------------------------------
        int[] rotated90 = PdfLayout.orientedSize(4000, 3000, PdfLayout.ORIENTATION_ROTATE_90);
        eq("rotate 90 swaps width", 3000, rotated90[0]);
        eq("rotate 90 swaps height", 4000, rotated90[1]);
        eq("rotate 270 swaps width", 3000, PdfLayout.orientedSize(4000, 3000, PdfLayout.ORIENTATION_ROTATE_270)[0]);
        eq("transpose swaps width", 3000, PdfLayout.orientedSize(4000, 3000, PdfLayout.ORIENTATION_TRANSPOSE)[0]);
        eq("transverse swaps width", 3000, PdfLayout.orientedSize(4000, 3000, PdfLayout.ORIENTATION_TRANSVERSE)[0]);
        eq("normal keeps width", 4000, PdfLayout.orientedSize(4000, 3000, PdfLayout.ORIENTATION_NORMAL)[0]);
        eq("rotate 180 keeps width", 4000, PdfLayout.orientedSize(4000, 3000, PdfLayout.ORIENTATION_ROTATE_180)[0]);
        eq("flip horizontal keeps width", 4000, PdfLayout.orientedSize(4000, 3000, PdfLayout.ORIENTATION_FLIP_HORIZONTAL)[0]);
        eq("flip vertical keeps width", 4000, PdfLayout.orientedSize(4000, 3000, PdfLayout.ORIENTATION_FLIP_VERTICAL)[0]);

        // --- file naming ------------------------------------------------------
        eqStr("strips the image extension", "IMG_1234", PdfLayout.cleanImageBaseName("IMG_1234.jpg"));
        eqStr("strips a long extension", "scan", PdfLayout.cleanImageBaseName("scan.jpeg"));
        eqStr("replaces path separators", "a_b_c", PdfLayout.cleanImageBaseName("a/b:c.png"));
        eqStr("drops trailing dots and spaces", "spaced", PdfLayout.cleanImageBaseName("  spaced .jpeg"));
        notEmpty("empty name falls back", PdfLayout.cleanImageBaseName("..."));
        notEmpty("null name falls back", PdfLayout.cleanImageBaseName(null));

        eqStr("appends .pdf", "report.pdf", PdfLayout.pdfFileName("report", "x"));
        eqStr("keeps an existing .pdf", "report.PDF", PdfLayout.pdfFileName("report.PDF", "x"));
        eqStr("blank name uses the fallback", "x.pdf", PdfLayout.pdfFileName("   ", "x"));
        eqStr("null name uses the fallback", "x.pdf", PdfLayout.pdfFileName(null, "x"));
        eqStr("sanitises the requested name", "a_b.pdf", PdfLayout.pdfFileName("a/b", "x"));

        System.out.println("PdfLayout tests: PASS (" + checks + " checks)");
    }
}
