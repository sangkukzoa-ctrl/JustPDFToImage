package com.hsiwan.pdfimage;

import android.app.Activity;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import android.app.AlertDialog;
import android.os.Build;
import android.view.WindowInsets;
import android.content.ClipData;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.UriPermission;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/** Native Android activity; no internet permission, account, ads, or paid libraries. */
public final class MainActivity extends Activity {
    private static final int REQUEST_PDFS = 101;
    private static final int REQUEST_FOLDER = 102;
    private static final int REQUEST_IMAGES = 103;
    private static final int REQUEST_PDF_FOLDER = 104;

    private static final int MODE_PDF = 0;
    private static final int MODE_IMAGE = 1;
    private static final int SORT_NAME = 0;
    private static final int SORT_DATE = 1;

    /** The two output folders survive a restart, so the picker is not shown again. */
    private static final String PREFS = "jpti-prefs";
    private static final String KEY_IMAGE_TREE = "imageTree";
    private static final String KEY_PDF_TREE = "pdfTree";
    /** The source the user picked last, and whether the question should stop being asked. */
    private static final String KEY_SRC_IMAGES = "sourceImages";
    private static final String KEY_SRC_PDFS = "sourcePdfs";
    private static final String KEY_SRC_REMEMBER = "sourceRemember";
    private static final String SRC_ANY_APP = "anyApp";
    private static final String SRC_FILES = "files";

    private static final int ACCENT = Color.rgb(10, 128, 124);
    private static final int BACKGROUND = Color.rgb(244, 247, 251);
    private static final int DARK = Color.rgb(30, 43, 53);
    private static final int MUTED = Color.rgb(92, 106, 118);

    /** One picked image; the order of the list is the page order. */
    private static final class ImageItem {
        final Uri uri;
        final String name;
        final long modified;
        ImageItem(Uri uri, String name, long modified) {
            this.uri = uri;
            this.name = name;
            this.modified = modified;
        }
    }

    private int mode = MODE_PDF;

    private final List<PdfConversionEngine.InputPdf> selected = new ArrayList<>();
    private Uri outputTree;

    private final List<ImageItem> images = new ArrayList<>();
    private final Map<String, Bitmap> thumbs = new HashMap<>();
    private final Set<String> thumbLoading = new HashSet<>();
    private final Set<String> thumbFailed = new HashSet<>();
    private Uri outputPdfFolder;
    private Uri lastOutputPdf;
    private String lastAutoName = "";
    private boolean rewritingName = false;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private AtomicBoolean cancelFlag = new AtomicBoolean();
    private boolean converting = false;

    private TextView subtitleView;
    private Button modePdfButton;
    private Button modeImageButton;
    private LinearLayout pdfPanel;
    private LinearLayout imagePanel;

    private TextView selectedText;
    private TextView folderText;
    private TextView qualityText;
    private TextView progressText;
    private TextView resultText;
    private Button selectButton;
    private Button clearButton;
    private Button folderButton;
    private Button convertButton;
    private Button cancelButton;
    private RadioGroup formatGroup;
    private RadioButton jpgButton;
    private RadioButton rawJpegButton;
    private View dpiLabel;
    private LinearLayout jpgOptions;
    private SeekBar qualitySlider;
    private Spinner dpiSpinner;
    private EditText pagesEdit;
    private ProgressBar progressBar;

    private Button imageAddButton;
    private Button imageClearButton;
    private Button imageSortNameButton;
    private Button imageSortDateButton;
    private LinearLayout imageListBox;
    private TextView imageCountText;
    private Button imageSaveButton;
    private TextView imageSaveText;
    private EditText pdfNameEdit;
    private Spinner imagePageSpinner;
    private LinearLayout imageFitBox;
    private RadioGroup imageFitGroup;
    private RadioButton imageFitButton;
    private RadioButton imageFillButton;
    private LinearLayout imageMarginBox;
    private Spinner imageMarginSpinner;
    private Spinner imageDpiSpinner;
    private Button imageConvertButton;
    private Button imageCancelButton;
    private ProgressBar imageProgressBar;
    private TextView imageProgressText;
    private TextView imageResultText;
    private Button imageOpenButton;
    private Button folderOpenButton;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        PDFBoxResourceLoader.init(getApplicationContext());
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        buildUi();
        loadSavedFolders();
        if (state != null) restoreState(state);
        setMode(mode);
        refreshSelected();
        refreshFolder();
        refreshImageList();
        refreshPdfTarget();
        refreshEnabled();
    }

    @Override public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BACKGROUND);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20), dp(24), dp(20), dp(32));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));
        setContentView(scroll);
        // On API 35+ the content extends beneath system bars; preserve safe insets.
        if (Build.VERSION.SDK_INT >= 35) {
            scroll.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets safe = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(safe.left, safe.top, safe.right, safe.bottom);
                return insets;
            });
            scroll.requestApplyInsets();
        }

        body.addView(label("2bornot", 12, ACCENT, true));
        body.addView(label("Just PDF & Image", 31, DARK, true), space(-1, -2, 8, 0));
        subtitleView = label("", 14, MUTED, false);
        subtitleView.setLineSpacing(dp(3), 1f);
        body.addView(subtitleView, space(-1, -2, 3, 16));

        LinearLayout switcher = row();
        modePdfButton = action(L10n.t("PDF → 이미지", "PDF → Image"), true);
        modeImageButton = action(L10n.t("이미지 → PDF", "Image → PDF"), false);
        switcher.addView(modePdfButton, weighted(46, 0));
        switcher.addView(modeImageButton, weighted(46, 8));
        modePdfButton.setOnClickListener(v -> { if (!converting) setMode(MODE_PDF); });
        modeImageButton.setOnClickListener(v -> { if (!converting) setMode(MODE_IMAGE); });
        body.addView(switcher, space(-1, -2, 0, 18));

        pdfPanel = new LinearLayout(this);
        pdfPanel.setOrientation(LinearLayout.VERTICAL);
        body.addView(pdfPanel, new LinearLayout.LayoutParams(-1, -2));
        buildPdfPanel(pdfPanel);

        imagePanel = new LinearLayout(this);
        imagePanel.setOrientation(LinearLayout.VERTICAL);
        body.addView(imagePanel, new LinearLayout.LayoutParams(-1, -2));
        buildImagePanel(imagePanel);

        TextView footer = label(L10n.t("100% 오프라인 · 저장소 전체 접근 권한 불필요 · 광고/추적 없음\n버전 1.4.2",
                "100% offline · No broad storage access · No ads or tracking\nVersion 1.4.2"), 12, MUTED, false);
        footer.setGravity(Gravity.CENTER);
        footer.setLineSpacing(dp(4), 1f);
        body.addView(footer, space(-1, -2, 0, 8));
        TextView policy = label(L10n.t("개인정보 안내", "Privacy notice"), 12, ACCENT, false);
        policy.setGravity(Gravity.CENTER);
        policy.setPadding(0, dp(12), 0, dp(12));
        policy.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(L10n.t("개인정보 안내", "Privacy notice"))
                .setMessage(L10n.t("이 앱은 광고, 분석 도구, 인터넷 연결을 사용하지 않습니다. ",
                                "This app uses no ads, analytics or internet connection. ")
                        + L10n.t("PDF 원본과 변환된 이미지·PDF는 사용자가 선택한 파일과 폴더에서 ",
                                "Your PDFs and images are processed only on the device in files and folders you choose. ")
                        + L10n.t("기기 내부에서만 처리되며 개발자 서버로 전송하지 않습니다. ",
                                "Files are never uploaded to developer servers. ")
                        + L10n.t("사용자 개인정보나 파일 내용을 수집하거나 공유하지 않습니다. ",
                                "We do not collect or share personal data or file contents. ")
                        + L10n.t("앱 사용에 필요한 파일 접근은 Android 문서 선택기를 통해 ",
                                "File access is limited to files and folders selected through the Android file picker. ")
                        + L10n.t("사용자가 선택한 항목에 한정됩니다.", ""))
                .setPositiveButton(L10n.t("확인", "OK"), null)
                .show());
        body.addView(policy);
    }

    private void buildPdfPanel(LinearLayout body) {
        LinearLayout filesCard = card();
        body.addView(filesCard, space(-1, -2, 0, 14));
        filesCard.addView(label(L10n.t("01   PDF 문서", "01   PDF documents"), 17, DARK, true));
        filesCard.addView(label(L10n.t("여러 PDF를 한 번에 선택할 수 있습니다.", "Select multiple PDFs at once."), 13, MUTED, false),
                space(-1, -2, 0, 10));
        LinearLayout fileButtons = row();
        selectButton = action(L10n.t("PDF 추가", "Add PDFs"), true);
        clearButton = action(L10n.t("목록 비우기", "Clear list"), false);
        fileButtons.addView(selectButton, weighted(47, 0));
        fileButtons.addView(clearButton, weighted(47, 8));
        filesCard.addView(fileButtons);
        selectedText = label(L10n.t("선택한 PDF 없음", "No PDFs selected"), 13, MUTED, false);
        selectedText.setLineSpacing(dp(3), 1.0f);
        filesCard.addView(selectedText, space(-1, -2, 0, 12));
        selectButton.setOnClickListener(v -> pickPdfs());
        selectButton.setOnLongClickListener(v -> { chooseSource(false, true); return true; });
        clearButton.setOnClickListener(v -> { selected.clear(); refreshSelected(); refreshEnabled(); });

        LinearLayout saveCard = card();
        body.addView(saveCard, space(-1, -2, 0, 14));
        saveCard.addView(label(L10n.t("02   저장 폴더", "02   Output folder"), 17, DARK, true));
        saveCard.addView(label(L10n.t("변환된 이미지를 저장할 위치를 지정하세요.", "Choose where to save converted images."), 13, MUTED, false),
                space(-1, -2, 0, 12));
        folderButton = action(L10n.t("저장 폴더 선택", "Choose output folder"), false);
        saveCard.addView(folderButton, new LinearLayout.LayoutParams(-1, dp(47)));
        folderText = label(L10n.t("저장 폴더가 지정되지 않았습니다.", "No output folder selected."), 13, MUTED, false);
        saveCard.addView(folderText, space(-1, -2, 0, 11));
        folderButton.setOnClickListener(v -> pickFolder());

        LinearLayout optionsCard = card();
        body.addView(optionsCard, space(-1, -2, 0, 14));
        optionsCard.addView(label(L10n.t("03   출력 설정", "03   Output settings"), 17, DARK, true));
        optionsCard.addView(label(L10n.t("이미지 형식", "Image format"), 14, DARK, true), space(-1, -2, 0, 13));
        formatGroup = new RadioGroup(this);
        formatGroup.setOrientation(RadioGroup.VERTICAL);
        RadioButton pngButton = new RadioButton(this);
        pngButton.setId(View.generateViewId());
        pngButton.setText(L10n.t("PNG · 무손실", "PNG · Lossless"));
        pngButton.setTextSize(14);
        jpgButton = new RadioButton(this);
        jpgButton.setId(View.generateViewId());
        jpgButton.setText(L10n.t("JPG · 용량 절약", "JPG · Smaller files"));
        jpgButton.setTextSize(14);
        rawJpegButton = new RadioButton(this);
        rawJpegButton.setId(View.generateViewId());
        rawJpegButton.setText(L10n.t("원본 JPEG 추출 · 재압축 없음", "Extract embedded JPEG · No re-encoding"));
        rawJpegButton.setTextSize(14);
        formatGroup.addView(pngButton, new RadioGroup.LayoutParams(-1, -2));
        formatGroup.addView(jpgButton, new RadioGroup.LayoutParams(-1, -2));
        formatGroup.addView(rawJpegButton, new RadioGroup.LayoutParams(-1, -2));
        pngButton.setChecked(true);
        optionsCard.addView(formatGroup);

        jpgOptions = new LinearLayout(this);
        jpgOptions.setOrientation(LinearLayout.VERTICAL);
        qualityText = label(L10n.t("JPG 품질: 95%", "JPG quality: 95%"), 13, MUTED, false);
        jpgOptions.addView(qualityText);
        qualitySlider = new SeekBar(this);
        qualitySlider.setMax(30);  // 70-100
        qualitySlider.setProgress(25);
        jpgOptions.addView(qualitySlider);
        jpgOptions.setVisibility(View.GONE);
        optionsCard.addView(jpgOptions, space(-1, -2, 0, 7));
        qualitySlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                qualityText.setText(L10n.t("JPG 품질: ", "JPG quality: ") + (70 + progress) + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        formatGroup.setOnCheckedChangeListener((group, id) -> {
            jpgOptions.setVisibility(id == jpgButton.getId() ? View.VISIBLE : View.GONE);
            boolean renderMode = id != rawJpegButton.getId();
            dpiLabel.setVisibility(renderMode ? View.VISIBLE : View.GONE);
            dpiSpinner.setVisibility(renderMode ? View.VISIBLE : View.GONE);
        });
        optionsCard.addView(label(L10n.t("원본 추출은 PDF에 내장된 JPEG만 대상으로 합니다. 글자·주석·도형을 이미지화하려면 PNG/JPG 변환을 선택하세요.",
                        "Extraction saves only JPEGs embedded in the PDF. For text, annotations and vector graphics, choose PNG/JPG rendering."),
                12, MUTED, false), space(-1, -2, 0, 10));
        dpiLabel = label(L10n.t("해상도", "Resolution"), 14, DARK, true);
        optionsCard.addView(dpiLabel, space(-1, -2, 0, 16));
        dpiSpinner = new Spinner(this);
        String[] dpiItems = {L10n.t("150 DPI · 빠른 변환", "150 DPI · Fast"),
                L10n.t("200 DPI · 기본 추천", "200 DPI · Recommended"),
                L10n.t("300 DPI · 고화질", "300 DPI · High quality")};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, dpiItems);
        dpiSpinner.setAdapter(adapter);
        dpiSpinner.setSelection(1);
        optionsCard.addView(dpiSpinner, new LinearLayout.LayoutParams(-1, dp(48)));
        optionsCard.addView(label(L10n.t("페이지 범위 (선택 사항)", "Page range (optional)"), 14, DARK, true), space(-1, -2, 0, 13));
        pagesEdit = new EditText(this);
        pagesEdit.setSingleLine(true);
        pagesEdit.setTextSize(15);
        pagesEdit.setHint(L10n.t("비우면 전체 · 예: 1,3-5", "Blank = all pages · e.g. 1,3-5"));
        pagesEdit.setPadding(dp(12), dp(5), dp(12), dp(5));
        pagesEdit.setBackground(round(Color.rgb(247, 249, 251), 10, Color.rgb(214, 223, 229)));
        optionsCard.addView(pagesEdit, new LinearLayout.LayoutParams(-1, dp(48)));
        optionsCard.addView(label(L10n.t("이미지가 여러 장이면 PDF별 하위 폴더에 저장합니다. 원본 추출은 DPI/JPG 품질과 무관합니다.",
                        "Multi-image results go into a folder per PDF. Original extraction ignores DPI and JPG quality."),
                12, MUTED, false), space(-1, -2, 0, 12));

        LinearLayout runCard = card();
        body.addView(runCard, space(-1, -2, 0, 14));
        runCard.addView(label(L10n.t("04   변환 실행", "04   Convert"), 17, DARK, true));
        convertButton = action(L10n.t("이미지로 변환하기", "Convert to images"), true);
        runCard.addView(convertButton, space(-1, dp(52), 0, 14));
        cancelButton = action(L10n.t("진행 중 취소", "Cancel conversion"), false);
        cancelButton.setVisibility(View.GONE);
        runCard.addView(cancelButton, space(-1, dp(44), 0, 8));
        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(1000);
        progressBar.setProgress(0);
        runCard.addView(progressBar, space(-1, dp(8), 0, 14));
        progressText = label(L10n.t("대기 중", "Ready"), 13, MUTED, false);
        runCard.addView(progressText, space(-1, -2, 0, 9));
        resultText = label("", 13, DARK, false);
        resultText.setLineSpacing(dp(3), 1.0f);
        runCard.addView(resultText);
        folderOpenButton = action(L10n.t("저장 폴더 열기", "Open save folder"), false);
        folderOpenButton.setVisibility(View.GONE);
        runCard.addView(folderOpenButton, space(-1, dp(44), 0, 10));
        folderOpenButton.setOnClickListener(v -> openOutputFolder());
        convertButton.setOnClickListener(v -> startConversion());
        cancelButton.setOnClickListener(v -> {
            cancelFlag.set(true);
            progressText.setText(L10n.t("취소 요청 중 · 현재 작업을 정리하고 있습니다…",
                    "Cancelling · Finishing the current operation…"));
            cancelButton.setEnabled(false);
        });
    }

    private void buildImagePanel(LinearLayout body) {
        LinearLayout filesCard = card();
        body.addView(filesCard, space(-1, -2, 0, 14));
        filesCard.addView(label(L10n.t("01   이미지", "01   Images"), 17, DARK, true));
        filesCard.addView(label(L10n.t("위에서부터 차례로 PDF 페이지가 됩니다. 화살표로 순서를 바꾸세요.",
                        "Images become PDF pages from top to bottom. Use the arrows to reorder."),
                13, MUTED, false), space(-1, -2, 0, 10));
        LinearLayout fileButtons = row();
        imageAddButton = action(L10n.t("이미지 추가", "Add images"), true);
        imageClearButton = action(L10n.t("목록 비우기", "Clear list"), false);
        fileButtons.addView(imageAddButton, weighted(47, 0));
        fileButtons.addView(imageClearButton, weighted(47, 8));
        filesCard.addView(fileButtons);
        LinearLayout sortRow = row();
        imageSortNameButton = action(L10n.t("파일명 순", "By name"), false);
        imageSortDateButton = action(L10n.t("촬영·수정 순", "By date"), false);
        sortRow.addView(imageSortNameButton, weighted(40, 0));
        sortRow.addView(imageSortDateButton, weighted(40, 8));
        filesCard.addView(sortRow, space(-1, -2, 0, 10));
        imageCountText = label(L10n.t("선택한 이미지 없음", "No images selected"), 13, MUTED, false);
        filesCard.addView(imageCountText, space(-1, -2, 0, 12));
        imageListBox = new LinearLayout(this);
        imageListBox.setOrientation(LinearLayout.VERTICAL);
        filesCard.addView(imageListBox, new LinearLayout.LayoutParams(-1, -2));
        imageAddButton.setOnClickListener(v -> pickImages());
        imageAddButton.setOnLongClickListener(v -> { chooseSource(true, true); return true; });
        imageClearButton.setOnClickListener(v -> {
            images.clear();
            refreshImageList();
        });
        imageSortNameButton.setOnClickListener(v -> sortImages(SORT_NAME));
        imageSortDateButton.setOnClickListener(v -> sortImages(SORT_DATE));

        LinearLayout saveCard = card();
        body.addView(saveCard, space(-1, -2, 0, 14));
        saveCard.addView(label(L10n.t("02   저장 파일", "02   Output file"), 17, DARK, true));
        saveCard.addView(label(L10n.t("PDF 파일 이름과 저장 폴더를 정하세요. 확장자는 .pdf로 고정됩니다.",
                        "Choose the PDF file name and the folder to save it in. The extension is always .pdf."),
                13, MUTED, false), space(-1, -2, 0, 12));
        pdfNameEdit = new EditText(this);
        pdfNameEdit.setSingleLine(true);
        pdfNameEdit.setTextSize(15);
        pdfNameEdit.setHint(L10n.t("예: 인보이스_2026-12", "e.g. invoices_2026-12"));
        pdfNameEdit.setPadding(dp(12), dp(5), dp(12), dp(5));
        pdfNameEdit.setBackground(round(Color.rgb(247, 249, 251), 10, Color.rgb(214, 223, 229)));
        // The extension is not the user's to type. Only extensions this app recognises are
        // folded out, so a name the user means literally ("보고서.v2", "a.b.c.d.e") survives,
        // while "invoice.pdf" cannot become "invoice.pdf.pdf". ".pdf" is shown as a fixed
        // suffix next to the field, so the extension never has to be part of what is typed.
        pdfNameEdit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                if (rewritingName) return;
                String typed = s.toString();
                String stem = PdfLayout.stripKnownExtensions(typed);
                if (stem.equals(typed)) return;
                rewritingName = true;
                pdfNameEdit.setText(stem);
                pdfNameEdit.setSelection(stem.length());
                rewritingName = false;
            }
        });
        pdfNameEdit.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) normalizePdfNameField();
        });
        LinearLayout nameRow = row();
        nameRow.addView(pdfNameEdit, weighted(48, 0));
        TextView nameSuffix = label(".pdf", 15, MUTED, true);
        nameSuffix.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams nameSuffixLp = new LinearLayout.LayoutParams(-2, dp(48));
        nameSuffixLp.leftMargin = dp(8);
        nameRow.addView(nameSuffix, nameSuffixLp);
        saveCard.addView(nameRow);
        imageSaveButton = action(L10n.t("저장 폴더 선택", "Choose save folder"), false);
        saveCard.addView(imageSaveButton, space(-1, dp(47), 0, 10));
        imageSaveText = label(L10n.t("저장 폴더가 지정되지 않았습니다.", "No save folder selected."), 13, MUTED, false);
        saveCard.addView(imageSaveText, space(-1, -2, 0, 11));
        imageSaveButton.setOnClickListener(v -> pickPdfFolder());

        LinearLayout optionsCard = card();
        body.addView(optionsCard, space(-1, -2, 0, 14));
        optionsCard.addView(label(L10n.t("03   페이지 설정", "03   Page settings"), 17, DARK, true));
        optionsCard.addView(label(L10n.t("용지 크기", "Paper size"), 14, DARK, true), space(-1, -2, 0, 13));
        imagePageSpinner = new Spinner(this);
        String[] pageItems = {L10n.t("A4 · 210 × 297 mm", "A4 · 210 × 297 mm"),
                L10n.t("Letter · 216 × 279 mm", "Letter · 216 × 279 mm"),
                L10n.t("이미지에 맞춤", "Fit to image")};
        imagePageSpinner.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, pageItems));
        imagePageSpinner.setSelection(0);
        optionsCard.addView(imagePageSpinner, new LinearLayout.LayoutParams(-1, dp(48)));

        imageFitBox = new LinearLayout(this);
        imageFitBox.setOrientation(LinearLayout.VERTICAL);
        imageFitBox.addView(label(L10n.t("배치", "Placement"), 14, DARK, true), space(-1, -2, 0, 13));
        imageFitGroup = new RadioGroup(this);
        imageFitGroup.setOrientation(RadioGroup.VERTICAL);
        imageFitButton = new RadioButton(this);
        imageFitButton.setId(View.generateViewId());
        imageFitButton.setText(L10n.t("맞춤 · 잘리지 않게 (여백 생김)", "Fit · Nothing cropped (may leave margins)"));
        imageFitButton.setTextSize(14);
        imageFillButton = new RadioButton(this);
        imageFillButton.setId(View.generateViewId());
        imageFillButton.setText(L10n.t("채움 · 페이지를 꽉 채움 (가장자리 잘림)", "Fill · Covers the page (edges cropped)"));
        imageFillButton.setTextSize(14);
        imageFitGroup.addView(imageFitButton, new RadioGroup.LayoutParams(-1, -2));
        imageFitGroup.addView(imageFillButton, new RadioGroup.LayoutParams(-1, -2));
        imageFitButton.setChecked(true);
        imageFitBox.addView(imageFitGroup);
        optionsCard.addView(imageFitBox);

        imageMarginBox = new LinearLayout(this);
        imageMarginBox.setOrientation(LinearLayout.VERTICAL);
        imageMarginBox.addView(label(L10n.t("여백", "Margin"), 14, DARK, true), space(-1, -2, 0, 13));
        imageMarginSpinner = new Spinner(this);
        String[] marginItems = {L10n.t("없음", "None"), L10n.t("보통 · 5 mm", "Normal · 5 mm"),
                L10n.t("넓게 · 10 mm", "Wide · 10 mm")};
        imageMarginSpinner.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, marginItems));
        imageMarginSpinner.setSelection(0);
        imageMarginBox.addView(imageMarginSpinner, new LinearLayout.LayoutParams(-1, dp(48)));
        optionsCard.addView(imageMarginBox);

        optionsCard.addView(label(L10n.t("해상도", "Resolution"), 14, DARK, true), space(-1, -2, 0, 13));
        imageDpiSpinner = new Spinner(this);
        String[] imageDpiItems = {L10n.t("150 DPI · 작은 파일", "150 DPI · Smaller file"),
                L10n.t("200 DPI · 기본 추천", "200 DPI · Recommended"),
                L10n.t("300 DPI · 인쇄용", "300 DPI · For printing")};
        imageDpiSpinner.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, imageDpiItems));
        imageDpiSpinner.setSelection(1);
        optionsCard.addView(imageDpiSpinner, new LinearLayout.LayoutParams(-1, dp(48)));
        optionsCard.addView(label(L10n.t("해상도는 원본을 키우지 않고 줄이기만 합니다. 낮추면 파일이 작아집니다.",
                        "Resolution only ever shrinks the original. Lowering it makes the file smaller."),
                12, MUTED, false), space(-1, -2, 0, 10));
        imagePageSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                boolean fitToImage = position == ImageToPdfEngine.Options.PAGE_IMAGE;
                imageFitBox.setVisibility(fitToImage ? View.GONE : View.VISIBLE);
                imageMarginBox.setVisibility(fitToImage ? View.GONE : View.VISIBLE);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });

        LinearLayout runCard = card();
        body.addView(runCard, space(-1, -2, 0, 14));
        runCard.addView(label(L10n.t("04   PDF 만들기", "04   Create PDF"), 17, DARK, true));
        imageConvertButton = action(L10n.t("PDF로 만들기", "Create PDF"), true);
        runCard.addView(imageConvertButton, space(-1, dp(52), 0, 14));
        imageCancelButton = action(L10n.t("진행 중 취소", "Cancel conversion"), false);
        imageCancelButton.setVisibility(View.GONE);
        runCard.addView(imageCancelButton, space(-1, dp(44), 0, 8));
        imageProgressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        imageProgressBar.setMax(1000);
        imageProgressBar.setProgress(0);
        runCard.addView(imageProgressBar, space(-1, dp(8), 0, 14));
        imageProgressText = label(L10n.t("대기 중", "Ready"), 13, MUTED, false);
        runCard.addView(imageProgressText, space(-1, -2, 0, 9));
        imageResultText = label("", 13, DARK, false);
        imageResultText.setLineSpacing(dp(3), 1.0f);
        runCard.addView(imageResultText);
        imageOpenButton = action(L10n.t("PDF 열기", "Open PDF"), false);
        imageOpenButton.setVisibility(View.GONE);
        runCard.addView(imageOpenButton, space(-1, dp(44), 0, 10));
        imageOpenButton.setOnClickListener(v -> openOutputPdf());
        imageConvertButton.setOnClickListener(v -> startImageConversion());
        imageCancelButton.setOnClickListener(v -> {
            cancelFlag.set(true);
            imageProgressText.setText(L10n.t("취소 요청 중 · 현재 작업을 정리하고 있습니다…",
                    "Cancelling · Finishing the current operation…"));
            imageCancelButton.setEnabled(false);
        });
    }

    private void setMode(int next) {
        mode = next;
        boolean pdf = next == MODE_PDF;
        pdfPanel.setVisibility(pdf ? View.VISIBLE : View.GONE);
        imagePanel.setVisibility(pdf ? View.GONE : View.VISIBLE);
        styleSegment(modePdfButton, pdf);
        styleSegment(modeImageButton, !pdf);
        subtitleView.setText(pdf
                ? L10n.t("PDF를 PNG · JPG로 변환하세요.\n광고 없이, 인터넷 없이, 휴대폰 안에서만.",
                         "Convert PDF to PNG or JPG.\nNo ads. No internet. On-device only.")
                : L10n.t("사진을 PDF 한 부로 묶으세요.\n순서대로, 잘리지 않게, 광고 없이.",
                         "Turn photos into one PDF.\nIn order, nothing cropped, no ads."));
        refreshEnabled();
    }

    private void styleSegment(Button button, boolean active) {
        button.setTextColor(active ? Color.WHITE : ACCENT);
        button.setBackground(round(active ? ACCENT : Color.rgb(236, 248, 247), 11,
                active ? ACCENT : Color.rgb(195, 226, 224)));
    }

    private void pickPdfs() {
        chooseSource(false);
    }

    private void pickFolder() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        if (outputTree != null) intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, outputTree);
        startActivityForResult(intent, REQUEST_FOLDER);
    }

    private void pickImages() {
        chooseSource(true);
    }

    private void chooseSource(boolean images) {
        chooseSource(images, false);
    }

    /**
     * Asks which app should supply the files. Android's own document picker is the only source
     * that can return a durable grant, but it is also the least convenient, so the user decides.
     * The answer can be remembered; a long press on the add button asks again and lets the user
     * clear it, so nobody gets locked into a choice they made once.
     */
    private void chooseSource(boolean images, boolean forceAsk) {
        final String mime = images ? "image/*" : "application/pdf";
        final int request = images ? REQUEST_IMAGES : REQUEST_PDFS;
        final String key = images ? KEY_SRC_IMAGES : KEY_SRC_PDFS;
        final SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String saved = prefs.getString(key, null);
        if (!forceAsk && saved != null && prefs.getBoolean(KEY_SRC_REMEMBER, false)) {
            if (!SRC_ANY_APP.equals(saved)) pickSystemFiles(mime, request);
            else if (images) pickGallery(request);
            else pickAnyApp(mime, request);
            return;
        }

        final String[] labels = images
                ? new String[]{L10n.t("갤러리 · 사진 앱", "Gallery / photo app"),
                        L10n.t("파일 관리자", "File manager")}
                : new String[]{L10n.t("파일 관리자", "File manager"),
                        L10n.t("다른 앱 (드라이브·다운로드 등)", "Another app (Drive, Downloads...)")};
        // In image mode the first row is the app chooser; in PDF mode the first row is the file manager.
        final boolean[] anyAppRow = images ? new boolean[]{true, false} : new boolean[]{false, true};

        final int side = dp(20);
        final AlertDialog[] holder = new AlertDialog[1];

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(6), 0, 0);

        final CheckBox remember = new CheckBox(this);
        remember.setText(L10n.t("다시 묻지 않기", "Don't ask again"));
        remember.setChecked(prefs.getBoolean(KEY_SRC_REMEMBER, false));
        remember.setTextColor(DARK);
        remember.setTextSize(14);
        remember.setPadding(side, dp(12), side, dp(12));

        for (int i = 0; i < labels.length; i++) {
            final int which = i;
            TextView row = new TextView(this);
            row.setText(labels[i]);
            row.setTextColor(DARK);
            row.setTextSize(16);
            row.setPadding(side, dp(15), side, dp(15));
            row.setOnClickListener(v -> {
                prefs.edit()
                        .putBoolean(KEY_SRC_REMEMBER, remember.isChecked())
                        .putString(key, anyAppRow[which] ? SRC_ANY_APP : SRC_FILES)
                        .apply();
                if (holder[0] != null) holder[0].dismiss();
                if (!anyAppRow[which]) pickSystemFiles(mime, request);
                else if (images) pickGallery(request);
                else pickAnyApp(mime, request);
            });
            box.addView(row);
        }
        box.addView(remember);

        holder[0] = new AlertDialog.Builder(this)
                .setTitle(L10n.t("어디에서 가져올까요?", "Where should it come from?"))
                .setView(box)
                .setNegativeButton(L10n.t("취소", "Cancel"), null)
                .create();
        holder[0].show();
    }

    /**
     * The system photo picker. It is the only source that shows a photo grid instead of a file
     * browser, and it closes with a single tap. ACTION_GET_CONTENT cannot reach it: the photo
     * picker registers only android.provider.action.PICK_IMAGES, so an image GET_CONTENT
     * request is answered by the document picker. That is why the gallery row and the
     * file-manager row used to open the same screen.
     */
    private void pickGallery(int request) {
        Intent picker = new Intent(MediaStore.ACTION_PICK_IMAGES);
        picker.setType("image/*");
        picker.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        picker.putExtra(MediaStore.EXTRA_PICK_IMAGES_MAX, 50);
        if (picker.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(picker, request);
            return;
        }
        // Android 10 and older ship no photo picker; fall back to the app chooser.
        pickAnyApp("image/*", request);
    }

    /** Every installed app that can supply the type: cloud drives, download managers, viewers. */
    private void pickAnyApp(String mime, int request) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType(mime);
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(Intent.createChooser(intent,
                L10n.t("앱 선택", "Choose an app")), request);
    }

    /** The system file picker; the only source that can hand back a durable grant. */
    private void pickSystemFiles(String mime, int request) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(mime);
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        // The picker reopens wherever it was left last time, and climbing out of a deep folder
        // takes a stack of back presses. Starting at Downloads keeps cancelling to one or two.
        Uri start = startFolder();
        if (start != null) intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, start);
        startActivityForResult(intent, request);
    }

    /** Downloads, one level under the storage root, and only if this phone has that provider. */
    private Uri startFolder() {
        if (getPackageManager().resolveContentProvider(
                "com.android.externalstorage.documents", 0) == null) return null;
        return Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload");
    }

    /**
     * Picks the folder only. The file is created by the app inside it, so the system dialog
     * never gets a chance to hand back a name with a different extension.
     */
    private void pickPdfFolder() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        if (outputPdfFolder != null) {
            intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, outputPdfFolder);
        }
        startActivityForResult(intent, REQUEST_PDF_FOLDER);
    }

    /** Folds the field back to a bare stem when it loses focus. */
    private void normalizePdfNameField() {
        if (pdfNameEdit == null) return;
        String typed = pdfNameEdit.getText().toString();
        String stem = PdfLayout.stripKnownExtensions(typed);
        if (!stem.equals(typed)) {
            pdfNameEdit.setText(stem);
            pdfNameEdit.setSelection(stem.length());
        }
    }

    /** The name the PDF will get, minus the extension the app adds itself. */
    private String suggestedPdfStem() {
        String typed = pdfNameEdit == null ? "" : pdfNameEdit.getText().toString().trim();
        String fallback = images.isEmpty()
                ? L10n.t("문서", "Document")
                : ImageToPdfEngine.cleanImageBaseName(images.get(0).name);
        return PdfLayout.pdfStem(typed, fallback);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        if (requestCode == REQUEST_PDFS) {
            Set<String> prior = new HashSet<>();
            for (PdfConversionEngine.InputPdf p : selected) prior.add(p.uri.toString());
            ClipData items = data.getClipData();
            int added = 0;
            if (items != null) {
                for (int i = 0; i < items.getItemCount(); i++) {
                    if (addPdf(items.getItemAt(i).getUri(), prior)) added++;
                }
            } else if (data.getData() != null) {
                if (addPdf(data.getData(), prior)) added++;
            }
            if (added == 0) toast(L10n.t("새로 추가한 PDF가 없습니다.", "No new PDFs were added."));
            refreshSelected();
        } else if (requestCode == REQUEST_FOLDER && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                outputTree = uri;
                rememberTree(KEY_IMAGE_TREE, uri);
                refreshFolder();
            } catch (SecurityException ex) {
                outputTree = null;
                rememberTree(KEY_IMAGE_TREE, null);
                toast(L10n.t("폴더 쓰기 권한을 부여하지 못했습니다. 다시 선택하세요.",
                        "Could not grant folder write access. Please choose again."));
                refreshFolder();
            }
        } else if (requestCode == REQUEST_IMAGES) {
            Set<String> prior = new HashSet<>();
            for (ImageItem item : images) prior.add(item.uri.toString());
            ClipData items = data.getClipData();
            int added = 0;
            if (items != null) {
                for (int i = 0; i < items.getItemCount(); i++) {
                    if (addImage(items.getItemAt(i).getUri(), prior)) added++;
                }
            } else if (data.getData() != null) {
                if (addImage(data.getData(), prior)) added++;
            }
            if (added == 0) toast(L10n.t("새로 추가한 이미지가 없습니다.", "No new images were added."));
            refreshImageList();
        } else if (requestCode == REQUEST_PDF_FOLDER && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                outputPdfFolder = uri;
                rememberTree(KEY_PDF_TREE, uri);
            } catch (SecurityException ex) {
                outputPdfFolder = null;
                rememberTree(KEY_PDF_TREE, null);
                toast(L10n.t("폴더 쓰기 권한을 부여하지 못했습니다. 다시 선택하세요.",
                        "Could not grant folder write access. Please choose again."));
            }
            refreshPdfTarget();
        }
        refreshEnabled();
    }

    private boolean addPdf(Uri uri, Set<String> existing) {
        if (uri == null || !existing.add(uri.toString())) return false;
        try {
            getContentResolver().takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException ignored) {
            // URI is still readable for the current session on many providers.
        }
        selected.add(new PdfConversionEngine.InputPdf(uri, displayName(uri)));
        return true;
    }

    private boolean addImage(Uri uri, Set<String> existing) {
        if (uri == null || !existing.add(uri.toString())) return false;
        try {
            getContentResolver().takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException ignored) {
            // URI is still readable for the current session on many providers.
        }
        images.add(new ImageItem(uri, displayName(uri), lastModified(uri)));
        return true;
    }

    private long lastModified(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri,
                new String[]{DocumentsContract.Document.COLUMN_LAST_MODIFIED}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0)) return cursor.getLong(0);
        } catch (Exception ignored) { }
        return 0L;
    }

    private String displayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                String name = cursor.getString(0);
                if (name != null && !name.trim().isEmpty()) return name;
            }
        } catch (Exception ignored) { }
        String fallback = uri.getLastPathSegment();
        return fallback == null ? L10n.t("문서.pdf", "document.pdf") : fallback;
    }

    private void refreshSelected() {
        if (selected.isEmpty()) {
            selectedText.setText(L10n.t("선택한 PDF가 없습니다.", "No PDFs selected."));
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(L10n.t("선택한 PDF ", "Selected PDFs: ")).append(selected.size()).append(L10n.t("개", ""));
        for (int i = 0; i < Math.min(12, selected.size()); i++) {
            sb.append("\n").append(i + 1).append(". ").append(selected.get(i).name);
        }
        if (selected.size() > 12) {
            sb.append(L10n.t("\n… 외 ", "\n… plus ")).append(selected.size() - 12).append(L10n.t("개", ""));
        }
        selectedText.setText(sb.toString());
    }

    /** Reads the two output folders back from disk and checks the grant is still valid. */
    private void loadSavedFolders() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        outputTree = persistedTree(prefs.getString(KEY_IMAGE_TREE, null));
        outputPdfFolder = persistedTree(prefs.getString(KEY_PDF_TREE, null));
    }

    /**
     * A stored folder is only reused while Android still holds a write grant for it. If the
     * grant was revoked (app data cleared, folder deleted, permission reset) the folder is
     * dropped and the user is asked to pick one again.
     */
    private Uri persistedTree(String value) {
        if (value == null) return null;
        Uri uri = Uri.parse(value);
        for (UriPermission permission : getContentResolver().getPersistedUriPermissions()) {
            if (permission.isWritePermission() && permission.getUri().equals(uri)) return uri;
        }
        return null;
    }

    private void rememberTree(String key, Uri uri) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(key, uri == null ? null : uri.toString())
                .apply();
    }

    private void refreshFolder() {
        folderButton.setText(outputTree == null
                ? L10n.t("저장 폴더 선택", "Choose output folder")
                : L10n.t("저장 폴더 변경", "Change output folder"));
        if (folderOpenButton != null) {
            folderOpenButton.setVisibility(outputTree == null ? View.GONE : View.VISIBLE);
        }
        if (outputTree == null) {
            folderText.setText(L10n.t("저장 폴더가 지정되지 않았습니다.", "No output folder selected."));
            return;
        }
        String name = null;
        try {
            Uri documentUri = DocumentsContract.buildDocumentUriUsingTree(outputTree,
                    DocumentsContract.getTreeDocumentId(outputTree));
            try (Cursor cursor = getContentResolver().query(documentUri,
                    new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) name = cursor.getString(0);
            }
        } catch (Exception ignored) { }
        folderText.setText(L10n.t("저장 위치: ", "Save to: ") + (name != null ? name : outputTree.toString()));
    }

    private void refreshPdfTarget() {
        if (imageSaveText == null) return;
        imageSaveButton.setText(outputPdfFolder == null
                ? L10n.t("저장 폴더 선택", "Choose save folder")
                : L10n.t("저장 폴더 변경", "Change save folder"));
        if (outputPdfFolder == null) {
            imageSaveText.setText(L10n.t("저장 폴더가 지정되지 않았습니다.", "No save folder selected."));
            return;
        }
        String name = null;
        try {
            Uri documentUri = DocumentsContract.buildDocumentUriUsingTree(outputPdfFolder,
                    DocumentsContract.getTreeDocumentId(outputPdfFolder));
            try (Cursor cursor = getContentResolver().query(documentUri,
                    new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) name = cursor.getString(0);
            }
        } catch (Exception ignored) { }
        imageSaveText.setText(L10n.t("저장 위치: ", "Save to: ")
                + (name != null ? name : outputPdfFolder.toString())
                + " / " + suggestedPdfStem() + ".pdf");
    }

    private void refreshImageList() {
        if (imageListBox == null) return;
        imageListBox.removeAllViews();
        imageCountText.setText(images.isEmpty()
                ? L10n.t("선택한 이미지 없음", "No images selected")
                : L10n.t("선택한 이미지 ", "Selected images: ") + images.size() + L10n.t("장", ""));
        for (int i = 0; i < images.size(); i++) {
            final int index = i;
            ImageItem item = images.get(i);
            LinearLayout line = row();
            line.setPadding(0, dp(6), 0, dp(6));

            ImageView thumb = new ImageView(this);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumb.setBackground(round(Color.rgb(238, 243, 246), 8, Color.rgb(219, 228, 233)));
            line.addView(thumb, new LinearLayout.LayoutParams(dp(52), dp(52)));
            requestThumb(thumb, item.uri);

            TextView name = label((i + 1) + ". " + item.name, 13, DARK, false);
            name.setMaxLines(2);
            name.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(0, -2, 1f);
            nameLp.leftMargin = dp(10);
            line.addView(name, nameLp);

            Button up = action("↑", false);
            up.setTextSize(15);
            up.setEnabled(!converting && index > 0);
            up.setOnClickListener(v -> moveImage(index, -1));
            line.addView(up, new LinearLayout.LayoutParams(dp(40), dp(40)));

            Button down = action("↓", false);
            down.setTextSize(15);
            down.setEnabled(!converting && index < images.size() - 1);
            down.setOnClickListener(v -> moveImage(index, 1));
            LinearLayout.LayoutParams downLp = new LinearLayout.LayoutParams(dp(40), dp(40));
            downLp.leftMargin = dp(6);
            line.addView(down, downLp);

            Button remove = action("✕", false);
            remove.setTextSize(15);
            remove.setEnabled(!converting);
            remove.setOnClickListener(v -> {
                if (index < images.size()) {
                    images.remove(index);
                    refreshImageList();
                }
            });
            LinearLayout.LayoutParams removeLp = new LinearLayout.LayoutParams(dp(40), dp(40));
            removeLp.leftMargin = dp(6);
            line.addView(remove, removeLp);

            imageListBox.addView(line, new LinearLayout.LayoutParams(-1, -2));
        }
        if (pdfNameEdit != null) {
            // The field carries a stem only; PdfLayout appends ".pdf" when the file is written.
            String auto = images.isEmpty()
                    ? ""
                    : ImageToPdfEngine.cleanImageBaseName(images.get(0).name);
            String current = pdfNameEdit.getText().toString().trim();
            if (!auto.isEmpty() && (current.isEmpty() || current.equals(lastAutoName))) {
                pdfNameEdit.setText(auto);
            }
            lastAutoName = auto;
        }
        refreshEnabled();
    }

    /**
     * Shows the folder the images were written to. Android has no intent that every phone
     * answers for "open this folder", so this asks a file manager first and falls back to
     * opening the first image inside it, which any gallery handles.
     */
    private void openOutputFolder() {
        if (outputTree == null) return;
        try {
            Uri folderDoc = DocumentsContract.buildDocumentUriUsingTree(outputTree,
                    DocumentsContract.getTreeDocumentId(outputTree));
            Intent folder = new Intent(Intent.ACTION_VIEW);
            folder.setDataAndType(folderDoc, DocumentsContract.Document.MIME_TYPE_DIR);
            folder.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(folder);
            return;
        } catch (Exception ignored) {
            // No file manager claims a folder URI; fall through to the first image.
        }
        Uri image = firstImageIn(outputTree, DocumentsContract.getTreeDocumentId(outputTree), 2);
        if (image != null) {
            try {
                Intent view = new Intent(Intent.ACTION_VIEW);
                view.setDataAndType(image, "image/*");
                view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(view);
                return;
            } catch (Exception ignored) {
                // Fall through to the message below.
            }
        }
        toast(L10n.t("이 폴더를 열 수 있는 앱을 찾지 못했습니다.",
                "No app on this phone can open this folder."));
    }

    /** First image under a document, looking a couple of levels down for per-PDF subfolders. */
    private Uri firstImageIn(Uri tree, String documentId, int depth) {
        if (depth <= 0 || documentId == null) return null;
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, documentId);
        String[] columns = {DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_MIME_TYPE};
        List<String> subfolders = new ArrayList<>();
        try (Cursor cursor = getContentResolver().query(children, columns, null, null, null)) {
            while (cursor != null && cursor.moveToNext()) {
                String mime = cursor.getString(1);
                String childId = cursor.getString(0);
                if (mime != null && mime.startsWith("image/")) {
                    return DocumentsContract.buildDocumentUriUsingTree(tree, childId);
                }
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) subfolders.add(childId);
            }
        } catch (Exception ignored) {
            return null;
        }
        for (String subfolder : subfolders) {
            Uri found = firstImageIn(tree, subfolder, depth - 1);
            if (found != null) return found;
        }
        return null;
    }

    private void openOutputPdf() {
        if (lastOutputPdf == null) return;
        try {
            Intent view = new Intent(Intent.ACTION_VIEW);
            view.setDataAndType(lastOutputPdf, "application/pdf");
            view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(view);
        } catch (Exception e) {
            toast(L10n.t("PDF를 열 수 있는 앱을 찾지 못했습니다.", "No app on this phone can open the PDF."));
        }
    }

    private void moveImage(int index, int delta) {
        int target = index + delta;
        if (index < 0 || index >= images.size() || target < 0 || target >= images.size()) return;
        ImageItem item = images.remove(index);
        images.add(target, item);
        refreshImageList();
    }

    private void sortImages(int sort) {
        if (images.size() < 2) return;
        if (sort == SORT_NAME) {
            Collections.sort(images, (a, b) -> a.name.compareToIgnoreCase(b.name));
        } else {
            Collections.sort(images, (a, b) -> Long.compare(a.modified, b.modified));
        }
        refreshImageList();
        toast(sort == SORT_NAME
                ? L10n.t("파일명 순으로 정렬했습니다.", "Sorted by file name.")
                : L10n.t("촬영·수정 시각 순으로 정렬했습니다.", "Sorted by date."));
    }

    private void requestThumb(ImageView view, Uri uri) {
        String key = uri.toString();
        Bitmap cached = thumbs.get(key);
        if (cached != null) {
            view.setImageBitmap(cached);
            return;
        }
        if (thumbFailed.contains(key) || !thumbLoading.add(key)) return;
        executor.execute(() -> {
            Bitmap bitmap = loadThumb(uri);
            runOnUiThread(() -> {
                thumbLoading.remove(key);
                if (bitmap == null) {
                    thumbFailed.add(key);
                    return;
                }
                thumbs.put(key, bitmap);
                if (!isFinishing()) refreshImageList();
            });
        });
    }

    private Bitmap loadThumb(Uri uri) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream stream = getContentResolver().openInputStream(uri)) {
                if (stream == null) return null;
                BitmapFactory.decodeStream(stream, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= 160 && bounds.outHeight / (sample * 2) >= 160) {
                sample *= 2;
            }
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            try (InputStream stream = getContentResolver().openInputStream(uri)) {
                if (stream == null) return null;
                return BitmapFactory.decodeStream(stream, null, options);
            }
        } catch (Exception | OutOfMemoryError ignored) {
            return null;
        }
    }

    private void startConversion() {
        if (converting || outputTree == null || selected.isEmpty()) return;
        int[] dpis = {150, 200, 300};
        PdfConversionEngine.Options options = new PdfConversionEngine.Options(
                formatGroup.getCheckedRadioButtonId() != jpgButton.getId(),
                dpis[Math.max(0, Math.min(2, dpiSpinner.getSelectedItemPosition()))],
                70 + qualitySlider.getProgress(), pagesEdit.getText().toString().trim(),
                rawJpegButton.isChecked());
        List<PdfConversionEngine.InputPdf> batch = new ArrayList<>(selected);
        Uri folder = outputTree;
        converting = true;
        cancelFlag = new AtomicBoolean(false);
        AtomicBoolean runCancel = cancelFlag;
        progressBar.setProgress(0);
        resultText.setText("");
        progressText.setText(L10n.t("변환 시작…", "Starting conversion…"));
        refreshEnabled();
        executor.execute(() -> {
            PdfConversionEngine.Result result = options.originalJpeg
                    ? OriginalJpegExtractor.extract(getContentResolver(), getCacheDir(), batch,
                            folder, options, runCancel, (value, message) -> runOnUiThread(() -> {
                                if (!isFinishing()) { progressBar.setProgress(value); progressText.setText(message); }
                            }))
                    : PdfConversionEngine.convert(getContentResolver(),
                    getCacheDir(), batch, folder, options, runCancel,
                    (value, message) -> runOnUiThread(() -> {
                        if (!isFinishing()) {
                            progressBar.setProgress(value);
                            progressText.setText(message);
                        }
                    }));
            runOnUiThread(() -> {
                if (isFinishing()) return;
                converting = false;
                resultText.setText(result.describe());
                if (!result.cancelled) progressBar.setProgress(1000);
                progressText.setText(result.cancelled
                        ? L10n.t("사용자가 취소했습니다.", "Cancelled by user.")
                        : L10n.t("작업 완료", "Finished"));
                cancelButton.setEnabled(true);
                refreshEnabled();
                if (result.totalFailed == 0 && result.totalSaved > 0) {
                    toast(L10n.t("이미지 ", "Saved ") + result.totalSaved + L10n.t("장 저장 완료", " images"));
                }
            });
        });
    }

    private void startImageConversion() {
        if (converting) return;
        if (images.isEmpty()) {
            toast(L10n.t("이미지를 먼저 추가하세요.", "Add images first."));
            return;
        }
        if (outputPdfFolder == null) {
            toast(L10n.t("저장 폴더를 먼저 선택하세요. (02 저장 파일)",
                    "Choose a save folder first (02 Output file)."));
            return;
        }
        int[] dpis = {150, 200, 300};
        int[] margins = {0, 14, 28};
        ImageToPdfEngine.Options options = new ImageToPdfEngine.Options(
                Math.max(0, Math.min(2, imagePageSpinner.getSelectedItemPosition())),
                imageFitGroup.getCheckedRadioButtonId() == imageFillButton.getId()
                        ? ImageToPdfEngine.Options.FIT_COVER
                        : ImageToPdfEngine.Options.FIT_CONTAIN,
                margins[Math.max(0, Math.min(2, imageMarginSpinner.getSelectedItemPosition()))],
                dpis[Math.max(0, Math.min(2, imageDpiSpinner.getSelectedItemPosition()))],
                suggestedPdfStem());
        List<ImageToPdfEngine.InputImage> batch = new ArrayList<>();
        for (ImageItem item : images) batch.add(new ImageToPdfEngine.InputImage(item.uri, item.name));
        Uri folder = outputPdfFolder;
        converting = true;
        cancelFlag = new AtomicBoolean(false);
        AtomicBoolean runCancel = cancelFlag;
        imageProgressBar.setProgress(0);
        imageResultText.setText("");
        imageProgressText.setText(L10n.t("PDF 생성 시작…", "Starting…"));
        refreshEnabled();
        executor.execute(() -> {
            ImageToPdfEngine.Result result = ImageToPdfEngine.convert(getContentResolver(),
                    getCacheDir(), batch, folder, options, runCancel,
                    (value, message) -> runOnUiThread(() -> {
                        if (!isFinishing()) {
                            imageProgressBar.setProgress(value);
                            imageProgressText.setText(message);
                        }
                    }));
            runOnUiThread(() -> {
                if (isFinishing()) return;
                converting = false;
                imageResultText.setText(result.describe());
                if (!result.cancelled && result.pagesWritten > 0) imageProgressBar.setProgress(1000);
                imageProgressText.setText(result.cancelled
                        ? L10n.t("사용자가 취소했습니다.", "Cancelled by user.")
                        : L10n.t("작업 완료", "Finished"));
                imageCancelButton.setEnabled(true);
                refreshEnabled();
                boolean made = !result.cancelled && result.pagesWritten > 0;
                lastOutputPdf = made ? result.outputUri : null;
                if (imageOpenButton != null) {
                    imageOpenButton.setVisibility(lastOutputPdf != null ? View.VISIBLE : View.GONE);
                }
                if (result.cancelled) {
                    toast(L10n.t("변환을 취소했습니다.", "Conversion cancelled."));
                } else if (made && result.pagesFailed == 0) {
                    toast(L10n.t("PDF 저장 완료 · ", "PDF saved · ")
                            + ImageToPdfEngine.humanBytes(result.bytesWritten));
                } else if (made) {
                    toast(L10n.t("PDF 저장 완료 · ", "PDF saved · ")
                            + ImageToPdfEngine.humanBytes(result.bytesWritten)
                            + L10n.t(" · ", " · ") + result.pagesFailed
                            + L10n.t("장 건너뜀", " skipped"));
                } else {
                    toast(L10n.t("PDF를 만들지 못했습니다. 오류 내역을 확인하세요.",
                            "Could not create the PDF. Check the error list."));
                }
            });
        });
    }

    private void refreshEnabled() {
        refreshEnabledPdf();
        refreshEnabledImage();
        if (modePdfButton != null) {
            modePdfButton.setEnabled(!converting);
            modeImageButton.setEnabled(!converting);
        }
    }

    private void refreshEnabledPdf() {
        if (selectButton == null) return;
        selectButton.setEnabled(!converting);
        clearButton.setEnabled(!converting && !selected.isEmpty());
        folderButton.setEnabled(!converting);
        formatGroup.setEnabled(!converting);
        for (int i = 0; i < formatGroup.getChildCount(); i++) {
            formatGroup.getChildAt(i).setEnabled(!converting);
        }
        dpiSpinner.setEnabled(!converting);
        pagesEdit.setEnabled(!converting);
        qualitySlider.setEnabled(!converting);
        boolean ready = !converting && !selected.isEmpty() && outputTree != null;
        convertButton.setEnabled(ready);
        convertButton.setAlpha(ready ? 1f : 0.45f);
        cancelButton.setVisibility(converting ? View.VISIBLE : View.GONE);
    }

    private void refreshEnabledImage() {
        if (imageAddButton == null) return;
        imageAddButton.setEnabled(!converting);
        imageClearButton.setEnabled(!converting && !images.isEmpty());
        boolean many = !converting && images.size() > 1;
        imageSortNameButton.setEnabled(many);
        imageSortDateButton.setEnabled(many);
        imageSaveButton.setEnabled(!converting);
        imagePageSpinner.setEnabled(!converting);
        imageFitGroup.setEnabled(!converting);
        for (int i = 0; i < imageFitGroup.getChildCount(); i++) {
            imageFitGroup.getChildAt(i).setEnabled(!converting);
        }
        imageMarginSpinner.setEnabled(!converting);
        imageDpiSpinner.setEnabled(!converting);
        pdfNameEdit.setEnabled(!converting);
        // Left enabled on purpose: a disabled button cannot tell the user what is missing.
        imageConvertButton.setEnabled(!converting);
        imageConvertButton.setAlpha(converting ? 0.45f : 1f);
        imageCancelButton.setVisibility(converting ? View.VISIBLE : View.GONE);
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        ArrayList<String> uris = new ArrayList<>();
        ArrayList<String> names = new ArrayList<>();
        for (PdfConversionEngine.InputPdf p : selected) {
            uris.add(p.uri.toString());
            names.add(p.name);
        }
        state.putStringArrayList("pdfUris", uris);
        state.putStringArrayList("pdfNames", names);
        state.putString("folder", outputTree == null ? null : outputTree.toString());
        state.putBoolean("jpg", formatGroup.getCheckedRadioButtonId() == jpgButton.getId());
        state.putBoolean("rawJpeg", rawJpegButton.isChecked());
        state.putInt("quality", qualitySlider.getProgress());
        state.putInt("dpi", dpiSpinner.getSelectedItemPosition());
        state.putString("pages", pagesEdit.getText().toString());

        state.putInt("mode", mode);
        ArrayList<String> imageUris = new ArrayList<>();
        ArrayList<String> imageNames = new ArrayList<>();
        long[] imageDates = new long[images.size()];
        for (int i = 0; i < images.size(); i++) {
            ImageItem item = images.get(i);
            imageUris.add(item.uri.toString());
            imageNames.add(item.name);
            imageDates[i] = item.modified;
        }
        state.putStringArrayList("imageUris", imageUris);
        state.putStringArrayList("imageNames", imageNames);
        state.putLongArray("imageDates", imageDates);
        state.putString("pdfFolder", outputPdfFolder == null ? null : outputPdfFolder.toString());
        state.putString("pdfName", pdfNameEdit.getText().toString());
        state.putInt("imagePage", imagePageSpinner.getSelectedItemPosition());
        state.putBoolean("imageFill", imageFitGroup.getCheckedRadioButtonId() == imageFillButton.getId());
        state.putInt("imageMargin", imageMarginSpinner.getSelectedItemPosition());
        state.putInt("imageDpi", imageDpiSpinner.getSelectedItemPosition());
    }

    private void restoreState(Bundle state) {
        ArrayList<String> uris = state.getStringArrayList("pdfUris");
        ArrayList<String> names = state.getStringArrayList("pdfNames");
        if (uris != null && names != null) {
            for (int i = 0; i < Math.min(uris.size(), names.size()); i++) {
                selected.add(new PdfConversionEngine.InputPdf(Uri.parse(uris.get(i)), names.get(i)));
            }
        }
        String folder = state.getString("folder");
        if (folder != null) outputTree = Uri.parse(folder);
        if (state.getBoolean("jpg", false)) jpgButton.setChecked(true);
        if (state.getBoolean("rawJpeg", false)) rawJpegButton.setChecked(true);
        qualitySlider.setProgress(state.getInt("quality", 25));
        dpiSpinner.setSelection(Math.max(0, Math.min(2, state.getInt("dpi", 1))));
        pagesEdit.setText(state.getString("pages", ""));

        mode = state.getInt("mode", MODE_PDF);
        ArrayList<String> imageUris = state.getStringArrayList("imageUris");
        ArrayList<String> imageNames = state.getStringArrayList("imageNames");
        long[] imageDates = state.getLongArray("imageDates");
        if (imageUris != null && imageNames != null) {
            for (int i = 0; i < Math.min(imageUris.size(), imageNames.size()); i++) {
                long modified = imageDates != null && i < imageDates.length ? imageDates[i] : 0L;
                images.add(new ImageItem(Uri.parse(imageUris.get(i)), imageNames.get(i), modified));
            }
        }
        String pdfFolder = state.getString("pdfFolder");
        if (pdfFolder != null) outputPdfFolder = Uri.parse(pdfFolder);
        String pdfName = state.getString("pdfName");
        if (pdfName != null) pdfNameEdit.setText(PdfLayout.stripKnownExtensions(pdfName));
        imagePageSpinner.setSelection(Math.max(0, Math.min(2, state.getInt("imagePage", 0))));
        if (state.getBoolean("imageFill", false)) imageFillButton.setChecked(true);
        imageMarginSpinner.setSelection(Math.max(0, Math.min(2, state.getInt("imageMargin", 0))));
        imageDpiSpinner.setSelection(Math.max(0, Math.min(2, state.getInt("imageDpi", 1))));
    }

    @Override protected void onDestroy() {
        cancelFlag.set(true);
        executor.shutdownNow();
        thumbs.clear();
        super.onDestroy();
    }

    private LinearLayout card() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(18), dp(18), dp(18), dp(18));
        layout.setBackground(round(Color.WHITE, 18, Color.rgb(226, 233, 238)));
        layout.setElevation(dp(2));
        return layout;
    }
    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    private TextView label(String value, int sp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }
    private Button action(String value, boolean primary) {
        Button button = new Button(this);
        button.setText(value);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setTextColor(primary ? Color.WHITE : ACCENT);
        button.setPadding(dp(8), 0, dp(8), 0);
        button.setBackground(round(primary ? ACCENT : Color.rgb(236, 248, 247),
                11, primary ? ACCENT : Color.rgb(195, 226, 224)));
        return button;
    }
    private GradientDrawable round(int fill, float radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), stroke);
        return d;
    }
    private LinearLayout.LayoutParams space(int w, int h, int left, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.leftMargin = dp(left); p.topMargin = dp(top);
        return p;
    }
    private LinearLayout.LayoutParams weighted(int heightDp, int leftMarginDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(heightDp), 1f);
        p.leftMargin = dp(leftMarginDp);
        return p;
    }
    private int dp(float dip) { return Math.round(dip * getResources().getDisplayMetrics().density); }
    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_SHORT).show(); }
}
