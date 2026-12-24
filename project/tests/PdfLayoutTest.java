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

        // A portrait photo is wider than A4 relative to its height, so cover fills the height
        // and lets the width overflow. The earlier expectations here were contain's numbers.
        float[] tallCover = PdfLayout.drawnRect(full, 3000, 4000, PdfLayout.PAGE_A4, PdfLayout.FIT_COVER);
        near("portrait cover height fills A4", 842, tallCover[3] - tallCover[1], 0.01);
        near("portrait cover width overflows", 631.5, tallCover[2] - tallCover[0], 0.01);
        isTrue("portrait cover crops on both sides", tallCover[0] < -0.01 && tallCover[2] > 595.01);
        near("portrait cover keeps the aspect ratio", 0.75,
                (tallCover[2] - tallCover[0]) / (tallCover[3] - tallCover[1]), 0.001);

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
        eqStr("blank name uses the fallback", "x.pdf", PdfLayout.pdfFileName("   ", "x"));
        eqStr("null name uses the fallback", "x.pdf", PdfLayout.pdfFileName(null, "x"));
        eqStr("sanitises the requested name", "a_b.pdf", PdfLayout.pdfFileName("a/b", "x"));

        // --- the extension belongs to the app, not to the user ----------------
        // Whatever is typed, the result must end in exactly one lower-case ".pdf".
        eqStr("upper-case .PDF is normalised", "report.pdf", PdfLayout.pdfFileName("report.PDF", "x"));
        eqStr("a foreign extension is replaced", "report.pdf", PdfLayout.pdfFileName("report.jpg", "x"));
        eqStr("a doubled extension collapses", "report.pdf", PdfLayout.pdfFileName("report.pdf.pdf", "x"));
        eqStr("png is replaced", "invoice.pdf", PdfLayout.pdfFileName("invoice.PNG", "x"));
        eqStr("heic is replaced", "scan.pdf", PdfLayout.pdfFileName("scan.heic", "x"));
        eqStr("a trailing dot is dropped", "my report.pdf", PdfLayout.pdfFileName("my report.", "x"));
        eqStr("a dot-number is part of the name", "report.4.pdf", PdfLayout.pdfFileName("report.4", "x"));
        eqStr("a date keeps its dot", "2026.12 report.pdf", PdfLayout.pdfFileName("2026.12 report", "x"));
        eqStr("a version keeps its dot", "v1.2.pdf", PdfLayout.pdfFileName("v1.2", "x"));
        eqStr("korean text survives", "인보이스_2026-12.pdf", PdfLayout.pdfFileName("인보이스_2026-12", "x"));
        eqStr("leading dots are dropped", "hidden.pdf", PdfLayout.pdfFileName("..hidden", "x"));
        // The last-resort word is localised ("문서" / "Document"), so only its shape is asserted.
        String emptyFallback = PdfLayout.pdfFileName("", "");
        isTrue("empty fallback still yields .pdf", emptyFallback.endsWith(".pdf"));
        isTrue("empty fallback is not a bare extension", emptyFallback.length() > 4);
        eqStr("empty fallback matches its stem", PdfLayout.pdfStem("", "") + ".pdf", emptyFallback);

        // --- stem and extension are separate ----------------------------------
        eqStr("stem drops the extension", "report", PdfLayout.pdfStem("report.pdf", "x"));
        eqStr("stem of a foreign extension", "report", PdfLayout.pdfStem("report.jpg", "x"));
        eqStr("stem falls back", "x", PdfLayout.pdfStem("   ", "x"));
        eqStr("strip removes one extension", "report", PdfLayout.stripKnownExtensions("report.pdf"));
        eqStr("strip removes them all", "report", PdfLayout.stripKnownExtensions("report.pdf.pdf"));
        eqStr("strip keeps a dot-number", "report.4", PdfLayout.stripKnownExtensions("report.4"));
        eqStr("strip keeps an inner dot", "2026.12 report", PdfLayout.stripKnownExtensions("2026.12 report"));
        eqStr("strip keeps a leading dot", ".nomedia", PdfLayout.stripKnownExtensions(".nomedia"));

        // --- a dot is only an extension when the tail is a file type this app knows -----
        // The user's own dot notation must survive: "보고서.v2" is a name, not a ".v2" file.
        eqStr("an unknown tail is part of the name", "보고서.v2",
                PdfLayout.stripKnownExtensions("보고서.v2"));
        eqStr("a dotted chain is part of the name", "a.b.c.d.e",
                PdfLayout.stripKnownExtensions("a.b.c.d.e"));
        eqStr("a version suffix survives", "보고서.v2.pdf", PdfLayout.pdfFileName("보고서.v2", "x"));
        eqStr("a dotted chain survives", "a.b.c.d.e.pdf", PdfLayout.pdfFileName("a.b.c.d.e", "x"));
        eqStr("a dotted chain with a real extension still folds", "a.b.c.d.pdf",
                PdfLayout.pdfFileName("a.b.c.d.jpg", "x"));
        eqStr("a known extension after a dot-name folds", "보고서.v2.pdf",
                PdfLayout.pdfFileName("보고서.v2.PNG", "x"));
        eqStr("a dot-name is not mistaken for an extension", "보고서.1.2.pdf",
                PdfLayout.pdfFileName("보고서.1.2", "x"));

        // Every produced name must satisfy the invariant, whatever the input.
        String[] hostile = {"a.pdf", "a.PDF", "a.jpg", "a.pdf.jpg", "a.pdf.pdf.pdf", "a.",
                "a ", " a", "a/b", "a\\b", "a:b", "a*b", "a?b", "a\"b", "a<b", "a>b", "a|b",
                "", "   ", ".", "..", "...", "a.b.c.d.e", "보고서.pdf", "보고서.JPG",
                "보고서.v2", "보고서.1.2", "v2.0", "2026.12.24", "a.pdf.jpg"};
        for (String input : hostile) {
            String produced = PdfLayout.pdfFileName(input, "fallback");
            isTrue("ends with .pdf: " + input, produced.endsWith(".pdf"));
            isTrue("exactly one .pdf: " + input,
                    produced.length() - produced.replace(".pdf", "").length() == 4);
            isTrue("no upper-case extension: " + input, !produced.endsWith(".PDF"));
            isTrue("no trailing dot before .pdf: " + input, !produced.endsWith("..pdf"));
            isTrue("no leading dot: " + input, !produced.startsWith("."));
            isTrue("no path separator: " + input,
                    produced.indexOf('/') < 0 && produced.indexOf('\\') < 0);
        }

        // --- exhaustive sweep: every page kind x fit x margin x photo shape ----
        // Automated replacement for device checklist T7 (fit vs fill) and T8 (margin).
        // Every combination must keep the aspect ratio and must either stay inside the
        // printable area (fit) or cover it completely (fill). A fill that overflows is
        // clipped by the PDF page box, so the visible result never leaves the page.
        int[][] shapes = {{4000, 3000}, {3000, 4000}, {4000, 4000}, {6000, 2000},
                {2000, 6000}, {1, 1}, {12000, 9000}, {1000, 999}};
        int[] kinds = {PdfLayout.PAGE_A4, PdfLayout.PAGE_LETTER, PdfLayout.PAGE_IMAGE};
        int[] fits = {PdfLayout.FIT_CONTAIN, PdfLayout.FIT_COVER};
        int[] margins = {0, 14, 28};
        int combinations = 0;
        for (int kind : kinds) {
            for (int[] shape : shapes) {
                int w = shape[0];
                int h = shape[1];
                int[] page = PdfLayout.pageSize(kind, w, h);
                isTrue("page is never empty", page[0] > 0 && page[1] > 0);
                if (kind == PdfLayout.PAGE_IMAGE) {
                    near("fit-to-image page keeps the photo ratio",
                            (double) w / h, (double) page[0] / page[1], 0.01);
                }
                for (int margin : margins) {
                    float[] content = PdfLayout.contentRect(page[0], page[1], kind, margin);
                    isTrue("content rect never collapses",
                            content[2] - content[0] > 0 && content[3] - content[1] > 0);
                    for (int fit : fits) {
                        combinations++;
                        String tag = kind + "/" + fit + "/" + margin + "/" + w + "x" + h;
                        float[] d = PdfLayout.drawnRect(content, w, h, kind, fit);
                        float dw = d[2] - d[0];
                        float dh = d[3] - d[1];
                        isTrue("drawn rect has a size: " + tag, dw > 0 && dh > 0);
                        near("aspect survives " + tag,
                                (double) w / h, dw / dh, 0.002 * ((double) w / h));
                        boolean covers = kind != PdfLayout.PAGE_IMAGE && fit == PdfLayout.FIT_COVER;
                        if (covers) {
                            isTrue("fill covers the printable area: " + tag,
                                    d[0] <= content[0] + 0.01 && d[2] >= content[2] - 0.01
                                            && d[1] <= content[1] + 0.01 && d[3] >= content[3] - 0.01);
                        } else {
                            isTrue("fit stays inside the printable area: " + tag,
                                    d[0] >= content[0] - 0.01 && d[2] <= content[2] + 0.01
                                            && d[1] >= content[1] - 0.01 && d[3] <= content[3] + 0.01);
                        }
                        if (kind == PdfLayout.PAGE_IMAGE) {
                            near("fit-to-image leaves no side margin: " + tag, 0, d[0] - content[0], 1.0);
                            near("fit-to-image fills the height: " + tag, content[3] - content[1], dh, 1.0);
                        }
                        int p150 = PdfLayout.pixelBudget(d, 150);
                        int p200 = PdfLayout.pixelBudget(d, 200);
                        int p300 = PdfLayout.pixelBudget(d, 300);
                        isTrue("DPI budget rises with DPI: " + tag, p150 <= p200 && p200 <= p300);
                        isTrue("DPI budget is capped: " + tag, p300 <= PdfLayout.MAX_PIXELS);
                        isTrue("DPI budget is at least one pixel: " + tag, p150 >= 1);
                    }
                }
            }
        }
        eq("the sweep covered every combination",
                kinds.length * shapes.length * margins.length * fits.length, combinations);
        System.out.println("layout sweep: " + combinations + " combinations");

        // --- a wider margin always shrinks the printable area -----------------
        for (int kind : new int[]{PdfLayout.PAGE_A4, PdfLayout.PAGE_LETTER}) {
            int[] page = PdfLayout.pageSize(kind, 4000, 3000);
            float[] m0 = PdfLayout.contentRect(page[0], page[1], kind, 0);
            float[] m5 = PdfLayout.contentRect(page[0], page[1], kind, 14);
            float[] m10 = PdfLayout.contentRect(page[0], page[1], kind, 28);
            isTrue("5mm is smaller than none", (m5[2] - m5[0]) < (m0[2] - m0[0]));
            isTrue("10mm is smaller than 5mm", (m10[2] - m10[0]) < (m5[2] - m5[0]));
            isTrue("margin is symmetric", Math.abs(m10[0] - (page[0] - m10[2])) < 0.01);
            isTrue("margin is symmetric vertically", Math.abs(m10[1] - (page[1] - m10[3])) < 0.01);
        }

        // --- the four EXIF rotations are the only ones that turn a photo ------
        for (int orientation = 1; orientation <= 8; orientation++) {
            int[] size = PdfLayout.orientedSize(4000, 3000, orientation);
            boolean turns = orientation == 5 || orientation == 6 || orientation == 7 || orientation == 8;
            eq("orientation " + orientation + " width", turns ? 3000 : 4000, size[0]);
            eq("orientation " + orientation + " height", turns ? 4000 : 3000, size[1]);
            isTrue("orientation " + orientation + " keeps the pixel count",
                    (long) size[0] * size[1] == 4000L * 3000L);
        }

        System.out.println("PdfLayout tests: PASS (" + checks + " checks)");
    }
}
