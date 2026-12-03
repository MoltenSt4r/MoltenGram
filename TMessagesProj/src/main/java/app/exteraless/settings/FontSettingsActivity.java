package app.exteraless.settings;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.DocumentSelectActivity;

import java.io.File;
import java.util.ArrayList;

import app.exteraless.appearance.CustomFontManager;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;

/**
 * Typography settings screen:
 * - Separate custom TTF/OTF file pickers for Headers, Body text, and Monospace.
 * - Independent Google Sans Flex toggles with full variable axes (wght, ROND, wdth, opsz, slnt)
 *   for Headers and Body text, with live preview.
 */
public class FontSettingsActivity extends BaseFragment {

    private TextView previewHeaderView;
    private TextView previewBodyView;
    private TextView previewMonoView;

    // Header controls
    private TextCheckCell gsfHeaderCheck;
    private LinearLayout gsfHeaderSliders;
    private TextCell customHeaderPickCell;
    private TextCell customHeaderClearCell;

    // Body controls
    private TextCheckCell gsfBodyCheck;
    private LinearLayout gsfBodySliders;
    private TextCell customBodyPickCell;
    private TextCell customBodyClearCell;

    // Mono controls
    private TextCell customMonoPickCell;
    private TextCell customMonoClearCell;

    private boolean changed;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getString(R.string.CustomFontsTitle));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        ScrollView scrollView = new ScrollView(context);
        scrollView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        scrollView.setFillViewport(true);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        scrollView.addView(root, LayoutHelper.createScroll(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP));

        // ---- Live Preview Card ----
        LinearLayout previewCard = new LinearLayout(context);
        previewCard.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        cardBg.setCornerRadius(dp(16));
        previewCard.setBackground(cardBg);
        previewCard.setPadding(dp(18), dp(16), dp(18), dp(16));

        previewHeaderView = new TextView(context);
        previewHeaderView.setText("MoltenGram · Header 123");
        previewHeaderView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        previewHeaderView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        previewCard.addView(previewHeaderView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));

        previewBodyView = new TextView(context);
        previewBodyView.setText("The quick brown fox jumps over the lazy dog. Съешь ещё этих мягких французских булок, 0123456789.");
        previewBodyView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        previewBodyView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        previewCard.addView(previewBodyView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));

        previewMonoView = new TextView(context);
        previewMonoView.setText("const font = \"MoltenGram\"; // 0xFF");
        previewMonoView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        previewMonoView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
        previewCard.addView(previewMonoView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        root.addView(previewCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 16, 12, 16, 12));

        // ---- Headers Section ----
        LinearLayout headerSection = createSectionContainer(context);
        HeaderCell headerTitle = new HeaderCell(context);
        headerTitle.setText(getString(R.string.CustomFontsHeadersSection));
        headerSection.addView(headerTitle, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        gsfHeaderCheck = new TextCheckCell(context);
        gsfHeaderCheck.setTextAndCheck("Google Sans Flex", CustomFontManager.isGsfHeaderEnabled(), true);
        gsfHeaderCheck.setOnClickListener(v -> {
            boolean next = !CustomFontManager.isGsfHeaderEnabled();
            CustomFontManager.setGsfHeaderEnabled(next);
            gsfHeaderCheck.setChecked(next);
            gsfHeaderSliders.setVisibility(next ? View.VISIBLE : View.GONE);
            onFontChanged();
        });
        headerSection.addView(gsfHeaderCheck, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        gsfHeaderSliders = new LinearLayout(context);
        gsfHeaderSliders.setOrientation(LinearLayout.VERTICAL);
        gsfHeaderSliders.setVisibility(CustomFontManager.isGsfHeaderEnabled() ? View.VISIBLE : View.GONE);
        buildGsfSliders(context, gsfHeaderSliders, true);
        headerSection.addView(gsfHeaderSliders, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        customHeaderPickCell = new TextCell(context);
        customHeaderPickCell.setOnClickListener(v -> pickFontFile(CustomFontManager.SLOT_HEADER));
        headerSection.addView(customHeaderPickCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        customHeaderClearCell = new TextCell(context);
        customHeaderClearCell.setTextAndIcon(getString(R.string.CustomFontsResetSlot), R.drawable.msg_delete, false);
        customHeaderClearCell.setColors(Theme.key_text_RedRegular, Theme.key_text_RedRegular);
        customHeaderClearCell.setOnClickListener(v -> {
            CustomFontManager.clearCustomFont(CustomFontManager.SLOT_HEADER);
            updateCustomFileRows();
            onFontChanged();
        });
        headerSection.addView(customHeaderClearCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        root.addView(headerSection, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        // ---- Body Section ----
        LinearLayout bodySection = createSectionContainer(context);
        HeaderCell bodyTitle = new HeaderCell(context);
        bodyTitle.setText(getString(R.string.CustomFontsBodySection));
        bodySection.addView(bodyTitle, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        gsfBodyCheck = new TextCheckCell(context);
        gsfBodyCheck.setTextAndCheck("Google Sans Flex", CustomFontManager.isGsfBodyEnabled(), true);
        gsfBodyCheck.setOnClickListener(v -> {
            boolean next = !CustomFontManager.isGsfBodyEnabled();
            CustomFontManager.setGsfBodyEnabled(next);
            gsfBodyCheck.setChecked(next);
            gsfBodySliders.setVisibility(next ? View.VISIBLE : View.GONE);
            onFontChanged();
        });
        bodySection.addView(gsfBodyCheck, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        gsfBodySliders = new LinearLayout(context);
        gsfBodySliders.setOrientation(LinearLayout.VERTICAL);
        gsfBodySliders.setVisibility(CustomFontManager.isGsfBodyEnabled() ? View.VISIBLE : View.GONE);
        buildGsfSliders(context, gsfBodySliders, false);
        bodySection.addView(gsfBodySliders, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        customBodyPickCell = new TextCell(context);
        customBodyPickCell.setOnClickListener(v -> pickFontFile(CustomFontManager.SLOT_BODY));
        bodySection.addView(customBodyPickCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        customBodyClearCell = new TextCell(context);
        customBodyClearCell.setTextAndIcon(getString(R.string.CustomFontsResetSlot), R.drawable.msg_delete, false);
        customBodyClearCell.setColors(Theme.key_text_RedRegular, Theme.key_text_RedRegular);
        customBodyClearCell.setOnClickListener(v -> {
            CustomFontManager.clearCustomFont(CustomFontManager.SLOT_BODY);
            updateCustomFileRows();
            onFontChanged();
        });
        bodySection.addView(customBodyClearCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        root.addView(bodySection, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        // ---- Monospace Section ----
        LinearLayout monoSection = createSectionContainer(context);
        HeaderCell monoTitle = new HeaderCell(context);
        monoTitle.setText(getString(R.string.CustomFontsMonoSection));
        monoSection.addView(monoTitle, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        customMonoPickCell = new TextCell(context);
        customMonoPickCell.setOnClickListener(v -> pickFontFile(CustomFontManager.SLOT_MONO));
        monoSection.addView(customMonoPickCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        customMonoClearCell = new TextCell(context);
        customMonoClearCell.setTextAndIcon(getString(R.string.CustomFontsResetSlot), R.drawable.msg_delete, false);
        customMonoClearCell.setColors(Theme.key_text_RedRegular, Theme.key_text_RedRegular);
        customMonoClearCell.setOnClickListener(v -> {
            CustomFontManager.clearCustomFont(CustomFontManager.SLOT_MONO);
            updateCustomFileRows();
            onFontChanged();
        });
        monoSection.addView(customMonoClearCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        root.addView(monoSection, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        // ---- Reset All ----
        LinearLayout resetSection = createSectionContainer(context);
        TextCell resetAllCell = new TextCell(context);
        resetAllCell.setTextAndIcon(getString(R.string.ResetSettings), R.drawable.msg_reset, false);
        resetAllCell.setColors(Theme.key_text_RedRegular, Theme.key_text_RedRegular);
        resetAllCell.setOnClickListener(v -> {
            CustomFontManager.resetAll();
            gsfHeaderCheck.setChecked(false);
            gsfHeaderSliders.setVisibility(View.GONE);
            gsfBodyCheck.setChecked(false);
            gsfBodySliders.setVisibility(View.GONE);
            updateCustomFileRows();
            onFontChanged();
        });
        resetSection.addView(resetAllCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        root.addView(resetSection, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 24));

        updateCustomFileRows();
        updatePreview();

        fragmentView = scrollView;
        return fragmentView;
    }

    private LinearLayout createSectionContainer(Context context) {
        LinearLayout section = new LinearLayout(context);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        return section;
    }

    private void buildGsfSliders(Context context, LinearLayout container, boolean isHeader) {
        int initWght = isHeader ? CustomFontManager.getGsfHeaderWeight() : CustomFontManager.getGsfBodyWeight();
        int initRond = isHeader ? CustomFontManager.getGsfHeaderRoundness() : CustomFontManager.getGsfBodyRoundness();
        int initWdth = isHeader ? CustomFontManager.getGsfHeaderWidth() : CustomFontManager.getGsfBodyWidth();
        int initOpsz = isHeader ? CustomFontManager.getGsfHeaderOpticalSize() : CustomFontManager.getGsfBodyOpticalSize();
        int initSlnt = isHeader ? CustomFontManager.getGsfHeaderSlant() : CustomFontManager.getGsfBodySlant();
        int initGrad = isHeader ? CustomFontManager.getGsfHeaderGrade() : CustomFontManager.getGsfBodyGrade();

        // Weight: 100..900 (step 25 -> 0..32)
        addSlider(context, container, getString(R.string.CustomFontsAxisWeight), 32, (initWght - 100) / 25,
                p -> String.valueOf(100 + p * 25),
                p -> {
                    int v = 100 + p * 25;
                    if (isHeader) CustomFontManager.setGsfHeaderWeight(v);
                    else CustomFontManager.setGsfBodyWeight(v);
                    onFontChanged();
                });

        // Roundness (ROND): 0..100 (step 5 -> 0..20)
        addSlider(context, container, getString(R.string.CustomFontsAxisRoundness), 20, initRond / 5,
                p -> String.valueOf(p * 5),
                p -> {
                    int v = p * 5;
                    if (isHeader) CustomFontManager.setGsfHeaderRoundness(v);
                    else CustomFontManager.setGsfBodyRoundness(v);
                    onFontChanged();
                });

        // Grade (GRAD): 0..100 (step 5 -> 0..20)
        addSlider(context, container, getString(R.string.MaterialSymbolsGrade), 20, initGrad / 5,
                p -> String.valueOf(p * 5),
                p -> {
                    int v = p * 5;
                    if (isHeader) CustomFontManager.setGsfHeaderGrade(v);
                    else CustomFontManager.setGsfBodyGrade(v);
                    onFontChanged();
                });

        // Width (wdth): 50..150 (step 5 -> 0..20)
        addSlider(context, container, getString(R.string.CustomFontsAxisWidth), 20, (initWdth - 50) / 5,
                p -> (50 + p * 5) + "%",
                p -> {
                    int v = 50 + p * 5;
                    if (isHeader) CustomFontManager.setGsfHeaderWidth(v);
                    else CustomFontManager.setGsfBodyWidth(v);
                    onFontChanged();
                });

        // Optical size (opsz): 8..72 (step 2 -> 0..32)
        addSlider(context, container, getString(R.string.CustomFontsAxisOpticalSize), 32, (initOpsz - 8) / 2,
                p -> String.valueOf(8 + p * 2),
                p -> {
                    int v = 8 + p * 2;
                    if (isHeader) CustomFontManager.setGsfHeaderOpticalSize(v);
                    else CustomFontManager.setGsfBodyOpticalSize(v);
                    onFontChanged();
                });

        // Slant (slnt): -10..0 (step 1 -> 0..10, where 0 is -10 and 10 is 0)
        addSlider(context, container, getString(R.string.CustomFontsAxisSlant), 10, initSlnt + 10,
                p -> String.valueOf(p - 10),
                p -> {
                    int v = p - 10;
                    if (isHeader) CustomFontManager.setGsfHeaderSlant(v);
                    else CustomFontManager.setGsfBodySlant(v);
                    onFontChanged();
                });
    }

    private interface IntFormatter {
        String format(int progress);
    }

    private interface IntConsumer {
        void accept(int progress);
    }

    private void addSlider(Context context, LinearLayout parent, String label, int max, int current,
                           IntFormatter formatter, IntConsumer onChanged) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(20), dp(8), dp(20), dp(8));

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView titleTv = new TextView(context);
        titleTv.setText(label);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        titleTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        header.addView(titleTv, new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f));

        TextView valueTv = new TextView(context);
        int clamped = Math.max(0, Math.min(max, current));
        valueTv.setText(formatter.format(clamped));
        valueTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        valueTv.setTypeface(AndroidUtilities.bold());
        valueTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteValueText));
        header.addView(valueTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        row.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 4));

        SeekBar sb = new SeekBar(context);
        sb.setMax(max);
        sb.setProgress(clamped);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    valueTv.setText(formatter.format(progress));
                    onChanged.accept(progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        row.addView(sb, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        parent.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void updateCustomFileRows() {
        updateSlotRow(CustomFontManager.SLOT_HEADER, customHeaderPickCell, customHeaderClearCell);
        updateSlotRow(CustomFontManager.SLOT_BODY, customBodyPickCell, customBodyClearCell);
        updateSlotRow(CustomFontManager.SLOT_MONO, customMonoPickCell, customMonoClearCell);
    }

    private void updateSlotRow(int slot, TextCell pickCell, TextCell clearCell) {
        boolean has = CustomFontManager.hasCustomFont(slot);
        String name = CustomFontManager.getCustomFontName(slot);
        String val = has && !TextUtils.isEmpty(name) ? name : getString(R.string.Default);
        pickCell.setTextAndValueAndIcon(getString(R.string.CustomFontsPickFile), val, R.drawable.msg_view_file, has);
        clearCell.setVisibility(has ? View.VISIBLE : View.GONE);
    }

    private void pickFontFile(int slot) {
        Activity activity = getParentActivity();
        if (activity == null) {
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= 23 && Build.VERSION.SDK_INT <= 28
                    && activity.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                activity.requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 4);
                return;
            }
        } catch (Throwable ignore) {}

        DocumentSelectActivity fragment = new DocumentSelectActivity(false);
        fragment.setMaxSelectedFiles(1);
        fragment.setAllowPhoto(false);
        fragment.setDelegate(new DocumentSelectActivity.DocumentSelectActivityDelegate() {
            @Override
            public void didSelectFiles(DocumentSelectActivity act, ArrayList<String> files, String caption, boolean notify, int scheduleDate) {
                act.finishFragment();
                if (files == null || files.isEmpty() || getParentActivity() == null) {
                    return;
                }
                String err = CustomFontManager.importFontFile(getParentActivity(), new File(files.get(0)), slot);
                if (err != null) {
                    BulletinFactory.of(FontSettingsActivity.this).createErrorBulletin(err).show();
                } else {
                    updateCustomFileRows();
                    onFontChanged();
                    BulletinFactory.of(FontSettingsActivity.this)
                            .createSimpleBulletin(R.raw.done, getString(R.string.CustomFontsApplied))
                            .show();
                }
            }

            @Override
            public void didSelectPhotos(ArrayList<SendMessagesHelper.SendingMediaInfo> photos, boolean notify, int scheduleDate) {}

            @Override
            public void startDocumentSelectActivity() {}
        });
        presentFragment(fragment);
    }

    private void onFontChanged() {
        changed = true;
        AndroidUtilities.clearTypefaceCache();
        updatePreview();
    }

    private void updatePreview() {
        if (previewHeaderView != null) {
            Typeface h = AndroidUtilities.headerTypeface();
            previewHeaderView.setTypeface(h != null ? h : Typeface.DEFAULT_BOLD);
        }
        if (previewBodyView != null) {
            Typeface b = AndroidUtilities.regular();
            previewBodyView.setTypeface(b != null ? b : Typeface.DEFAULT);
        }
        if (previewMonoView != null) {
            Typeface m = AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MONO);
            previewMonoView.setTypeface(m != null ? m : Typeface.MONOSPACE);
        }
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        if (changed) {
            AndroidUtilities.clearTypefaceCache();
            if (getParentActivity() != null) {
                Theme.reloadAllResources(getParentActivity());
            }
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.reloadInterface);
        }
    }
}
