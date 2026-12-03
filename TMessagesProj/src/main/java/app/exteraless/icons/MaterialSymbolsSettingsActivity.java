package app.exteraless.icons;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextRadioCell;
import org.telegram.ui.Components.LayoutHelper;

import tw.nekomimi.nekogram.ui.cells.HeaderCell;

/**
 * Settings screen for the local Material Symbols variable icon pack.
 * Allows tuning style (Outlined / Rounded / Sharp), FILL, wght, GRAD, and opsz with live preview.
 */
public class MaterialSymbolsSettingsActivity extends BaseFragment {

    private static final int[] PREVIEW_RES_IDS = new int[]{
            R.drawable.msg_message,
            R.drawable.msg_settings,
            R.drawable.msg_search,
            R.drawable.msg_folders,
            R.drawable.msg_calls,
            R.drawable.msg_fave,
            R.drawable.msg_send,
            R.drawable.msg_edit
    };

    private ImageView[] previewViews;
    private TextRadioCell outlinedCell;
    private TextRadioCell roundedCell;
    private TextRadioCell sharpCell;
    private TextCheckCell fillCell;
    private TextView weightValueView;
    private SeekBar weightSeekBar;
    private TextView gradeValueView;
    private SeekBar gradeSeekBar;
    private TextView opszValueView;
    private SeekBar opszSeekBar;

    private boolean changed;

    @Override
    public View createView(Context context) {
        IconPacksConfig.init();

        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getString(R.string.MaterialSymbolsTitle));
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

        // ---- Live preview card ----
        LinearLayout previewCard = new LinearLayout(context);
        previewCard.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        cardBg.setCornerRadius(dp(16));
        previewCard.setBackground(cardBg);
        previewCard.setPadding(dp(16), dp(16), dp(16), dp(16));

        TextView previewTitle = new TextView(context);
        previewTitle.setText(getString(R.string.MaterialSymbolsPreview));
        previewTitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        previewTitle.setTypeface(AndroidUtilities.bold());
        previewTitle.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
        previewCard.addView(previewTitle, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        LinearLayout iconsRow = new LinearLayout(context);
        iconsRow.setOrientation(LinearLayout.HORIZONTAL);
        iconsRow.setGravity(Gravity.CENTER);
        previewViews = new ImageView[PREVIEW_RES_IDS.length];
        for (int i = 0; i < PREVIEW_RES_IDS.length; i++) {
            ImageView iv = new ImageView(context);
            iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            previewViews[i] = iv;
            iconsRow.addView(iv, new LinearLayout.LayoutParams(0, dp(32), 1f));
        }
        previewCard.addView(iconsRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        root.addView(previewCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 16, 12, 16, 12));

        // ---- Style section ----
        LinearLayout styleSection = createSectionContainer(context);
        HeaderCell styleHeader = new HeaderCell(context);
        styleHeader.setText(getString(R.string.MaterialSymbolsStyle));
        styleSection.addView(styleHeader, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        outlinedCell = new TextRadioCell(context);
        outlinedCell.setTextAndCheck("Outlined", IconPacksConfig.materialSymbolsStyle() == MaterialSymbolsRenderer.STYLE_OUTLINED, true);
        outlinedCell.setOnClickListener(v -> selectStyle(MaterialSymbolsRenderer.STYLE_OUTLINED));
        styleSection.addView(outlinedCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        roundedCell = new TextRadioCell(context);
        roundedCell.setTextAndCheck("Rounded", IconPacksConfig.materialSymbolsStyle() == MaterialSymbolsRenderer.STYLE_ROUNDED, true);
        roundedCell.setOnClickListener(v -> selectStyle(MaterialSymbolsRenderer.STYLE_ROUNDED));
        styleSection.addView(roundedCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        sharpCell = new TextRadioCell(context);
        sharpCell.setTextAndCheck("Sharp", IconPacksConfig.materialSymbolsStyle() == MaterialSymbolsRenderer.STYLE_SHARP, false);
        sharpCell.setOnClickListener(v -> selectStyle(MaterialSymbolsRenderer.STYLE_SHARP));
        styleSection.addView(sharpCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        root.addView(styleSection, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        // ---- Variable axes section ----
        LinearLayout axesSection = createSectionContainer(context);
        HeaderCell axesHeader = new HeaderCell(context);
        axesHeader.setText(getString(R.string.MaterialSymbolsAxes));
        axesSection.addView(axesHeader, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        fillCell = new TextCheckCell(context);
        fillCell.setTextAndCheck(getString(R.string.MaterialSymbolsFill), IconPacksConfig.materialSymbolsFill(), true);
        fillCell.setOnClickListener(v -> {
            boolean next = !IconPacksConfig.materialSymbolsFill();
            IconPacksConfig.materialSymbolsFill.setConfigBool(next);
            fillCell.setChecked(next);
            onAxisChanged();
        });
        axesSection.addView(fillCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        // Weight: 100..700 (step 100 -> 0..6)
        weightValueView = addAxisSlider(
                context,
                axesSection,
                getString(R.string.MaterialSymbolsWeight),
                6,
                (IconPacksConfig.materialSymbolsWeight() - 100) / 100,
                progress -> {
                    int val = 100 + progress * 100;
                    IconPacksConfig.materialSymbolsWeight.setConfigInt(val);
                    weightValueView.setText(String.valueOf(val));
                    onAxisChanged();
                },
                bar -> weightSeekBar = bar
        );
        weightValueView.setText(String.valueOf(IconPacksConfig.materialSymbolsWeight()));

        // Grade: -50..200 (step 25 -> 0..10)
        gradeValueView = addAxisSlider(
                context,
                axesSection,
                getString(R.string.MaterialSymbolsGrade),
                10,
                (IconPacksConfig.materialSymbolsGrade() + 50) / 25,
                progress -> {
                    int val = -50 + progress * 25;
                    IconPacksConfig.materialSymbolsGrade.setConfigInt(val);
                    gradeValueView.setText(String.valueOf(val));
                    onAxisChanged();
                },
                bar -> gradeSeekBar = bar
        );
        gradeValueView.setText(String.valueOf(IconPacksConfig.materialSymbolsGrade()));

        // Optical size: 20..48 (step 4 -> 0..7)
        opszValueView = addAxisSlider(
                context,
                axesSection,
                getString(R.string.MaterialSymbolsOpticalSize),
                7,
                (IconPacksConfig.materialSymbolsOpticalSize() - 20) / 4,
                progress -> {
                    int val = 20 + progress * 4;
                    IconPacksConfig.materialSymbolsOpticalSize.setConfigInt(val);
                    opszValueView.setText(val + "dp");
                    onAxisChanged();
                },
                bar -> opszSeekBar = bar
        );
        opszValueView.setText(IconPacksConfig.materialSymbolsOpticalSize() + "dp");

        root.addView(axesSection, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        // ---- Reset button ----
        LinearLayout actionsSection = createSectionContainer(context);
        TextCell resetCell = new TextCell(context);
        resetCell.setTextAndIcon(getString(R.string.ResetSettings), R.drawable.msg_reset, false);
        resetCell.setColors(Theme.key_text_RedRegular, Theme.key_text_RedRegular);
        resetCell.setOnClickListener(v -> resetDefaults());
        actionsSection.addView(resetCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        root.addView(actionsSection, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 24));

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

    private interface IntConsumer {
        void accept(int value);
    }

    private interface SeekBarConsumer {
        void accept(SeekBar bar);
    }

    private TextView addAxisSlider(
            Context context,
            LinearLayout parent,
            String label,
            int maxSteps,
            int currentStep,
            IntConsumer onChanged,
            SeekBarConsumer barOut
    ) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(20), dp(10), dp(20), dp(10));

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView titleTv = new TextView(context);
        titleTv.setText(label);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        titleTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        header.addView(titleTv, new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f));

        TextView valueTv = new TextView(context);
        valueTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        valueTv.setTypeface(AndroidUtilities.bold());
        valueTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteValueText));
        header.addView(valueTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        row.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));

        SeekBar seekBar = new SeekBar(context);
        seekBar.setMax(maxSteps);
        seekBar.setProgress(Math.max(0, Math.min(maxSteps, currentStep)));
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser) {
                    onChanged.accept(progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {}

            @Override
            public void onStopTrackingTouch(SeekBar sb) {}
        });
        barOut.accept(seekBar);
        row.addView(seekBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        parent.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return valueTv;
    }

    private void selectStyle(int style) {
        IconPacksConfig.materialSymbolsStyle.setConfigInt(style);
        outlinedCell.setChecked(style == MaterialSymbolsRenderer.STYLE_OUTLINED, true);
        roundedCell.setChecked(style == MaterialSymbolsRenderer.STYLE_ROUNDED, true);
        sharpCell.setChecked(style == MaterialSymbolsRenderer.STYLE_SHARP, true);
        onAxisChanged();
    }

    private void resetDefaults() {
        IconPacksConfig.materialSymbolsStyle.setConfigInt(MaterialSymbolsRenderer.STYLE_ROUNDED);
        IconPacksConfig.materialSymbolsFill.setConfigBool(false);
        IconPacksConfig.materialSymbolsWeight.setConfigInt(400);
        IconPacksConfig.materialSymbolsGrade.setConfigInt(0);
        IconPacksConfig.materialSymbolsOpticalSize.setConfigInt(24);

        outlinedCell.setChecked(false, true);
        roundedCell.setChecked(true, true);
        sharpCell.setChecked(false, true);
        fillCell.setChecked(false);
        weightSeekBar.setProgress(3);
        weightValueView.setText("400");
        gradeSeekBar.setProgress(2);
        gradeValueView.setText("0");
        opszSeekBar.setProgress(1);
        opszValueView.setText("24dp");
        onAxisChanged();
    }

    private void onAxisChanged() {
        changed = true;
        MaterialSymbolsRenderer.getInstance().clearCache();
        IconPackManager.getInstance().clearCachesSync();
        updatePreview();
    }

    private void updatePreview() {
        if (previewViews == null) {
            return;
        }
        int color = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int sizePx = dp(28);
        MaterialSymbolsRenderer renderer = MaterialSymbolsRenderer.getInstance();
        for (int i = 0; i < PREVIEW_RES_IDS.length; i++) {
            int cp = MaterialSymbolsMap.getCodepoint(PREVIEW_RES_IDS[i]);
            if (cp != 0) {
                Bitmap bmp = renderer.renderPreviewBitmap(cp, sizePx, color);
                previewViews[i].setImageBitmap(bmp);
            }
        }
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        if (changed) {
            IconPackManager.getInstance().clearCachesSync();
            IconPackManager.getInstance().reload();
            if (getParentActivity() != null) {
                Theme.reloadAllResources(getParentActivity());
            }
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.reloadInterface);
        }
    }
}
