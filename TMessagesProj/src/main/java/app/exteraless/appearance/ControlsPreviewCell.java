package app.exteraless.appearance;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RadialProgressView;
import org.telegram.ui.Components.SeekBarView;
import org.telegram.ui.Components.Switch;

import java.util.Locale;

import xyz.nextalone.nagram.NaConfig;

/**
 * Compact live interactive preview for UI controls:
 * - Two tappable Switch widgets (ON & OFF) reflecting style, expressive colors, and switch size
 * - Tappable RadialProgressView switching between indeterminate M3 LoadingIndicator and determinate wavy M3 arc
 * - Draggable SeekBarView reflecting MD3/Default slider style and slider thickness
 */
@SuppressLint("ViewConstructor")
public class ControlsPreviewCell extends FrameLayout {

    private final Theme.ResourcesProvider resourcesProvider;
    private final LinearLayout card;
    private final PreviewBackgroundDrawable cardBackground;
    private final TextView titleView;
    private final TextView summaryView;
    private final Switch primarySwitch;
    private final Switch secondarySwitch;
    private final RadialProgressView loaderView;
    private final SeekBarView sliderView;
    private final TextView sliderValueView;
    private final TextView hintView;

    private boolean loaderDeterminate = false;
    private boolean needDivider = true;

    public ControlsPreviewCell(Context context) {
        this(context, null);
    }

    public ControlsPreviewCell(Context context, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.resourcesProvider = resourcesProvider;
        setWillNotDraw(false);

        card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClipChildren(false);
        card.setClipToPadding(false);
        card.setPadding(dp(16), dp(12), dp(16), dp(12));
        cardBackground = new PreviewBackgroundDrawable(12f);
        card.setBackground(cardBackground);

        // Header: title + live state summary
        LinearLayout headerRow = new LinearLayout(context);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        titleView = new TextView(context);
        titleView.setText(getString(R.string.OEAppearanceControlsPreview));
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        titleView.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
        titleView.setSingleLine(true);
        headerRow.addView(titleView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));

        summaryView = new TextView(context);
        summaryView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        summaryView.setSingleLine(true);
        summaryView.setEllipsize(TextUtils.TruncateAt.END);
        summaryView.setGravity(Gravity.END);
        headerRow.addView(summaryView, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL, 10, 0, 0, 0));

        card.addView(headerRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        // Middle row: interactive ON & OFF switches + interactive M3/stock loader
        LinearLayout topControlsRow = new LinearLayout(context);
        topControlsRow.setOrientation(LinearLayout.HORIZONTAL);
        topControlsRow.setGravity(Gravity.CENTER_VERTICAL);
        topControlsRow.setClipChildren(false);

        LinearLayout switchesGroup = new LinearLayout(context);
        switchesGroup.setOrientation(LinearLayout.HORIZONTAL);
        switchesGroup.setGravity(Gravity.CENTER_VERTICAL);
        switchesGroup.setClipChildren(false);

        primarySwitch = createPreviewSwitch(context, true);
        switchesGroup.addView(primarySwitch, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL, 0, 0, 14, 0));

        secondarySwitch = createPreviewSwitch(context, false);
        switchesGroup.addView(secondarySwitch, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));

        topControlsRow.addView(switchesGroup, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL));

        FrameLayout loaderContainer = new FrameLayout(context);
        loaderContainer.setClickable(true);
        loaderContainer.setFocusable(true);
        loaderContainer.setBackground(Theme.createRadSelectorDrawable(
                Theme.multAlpha(getThemedColor(Theme.key_featuredStickers_addButton), 0.14f), dp(22), dp(22)));

        loaderView = new RadialProgressView(context, resourcesProvider);
        loaderView.setSize(dp(30));
        loaderView.setProgressColorKey(Theme.key_featuredStickers_addButton);
        loaderView.setNoProgress(true);
        loaderContainer.addView(loaderView, LayoutHelper.createFrame(38, 38, Gravity.CENTER));

        loaderContainer.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            loaderDeterminate = !loaderDeterminate;
            applyLoaderState();
        });
        topControlsRow.addView(loaderContainer, LayoutHelper.createLinear(44, 44, Gravity.CENTER_VERTICAL, 8, 0, 0, 0));

        card.addView(topControlsRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        // Bottom row: interactive SeekBarView + live percentage readout
        LinearLayout sliderRow = new LinearLayout(context);
        sliderRow.setOrientation(LinearLayout.HORIZONTAL);
        sliderRow.setGravity(Gravity.CENTER_VERTICAL);
        sliderRow.setClipChildren(false);

        sliderView = new SeekBarView(context, true, resourcesProvider) {
            @Override
            public boolean onTouchEvent(MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN && getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                return super.onTouchEvent(event);
            }
        };
        sliderView.setReportChanges(true);
        sliderView.setProgress(0.62f);
        sliderView.setDelegate(new SeekBarView.SeekBarViewDelegate() {
            @Override
            public void onSeekBarDrag(boolean stop, float progress) {
                updateSliderBadge(progress);
            }

            @Override
            public void onSeekBarPressed(boolean pressed) {
            }
        });
        sliderRow.addView(sliderView, LayoutHelper.createLinear(0, 42, 1f, Gravity.CENTER_VERTICAL));

        sliderValueView = new TextView(context);
        sliderValueView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        sliderValueView.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
        sliderValueView.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        updateSliderBadge(0.62f);
        sliderRow.addView(sliderValueView, LayoutHelper.createLinear(38, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL, 6, 0, 0, 0));

        card.addView(sliderRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 4));

        // Subtle interactive hint
        hintView = new TextView(context);
        hintView.setText(getString(R.string.OEAppearanceControlsPreviewHint));
        hintView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
        hintView.setSingleLine(true);
        hintView.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(hintView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                Gravity.TOP | Gravity.FILL_HORIZONTAL, 21, 10, 21, 12));

        updateColors();
        refresh();
    }

    private Switch createPreviewSwitch(Context context, boolean initialChecked) {
        Switch sw = new Switch(context, resourcesProvider);
        sw.setColors(Theme.key_switchTrack, Theme.key_switchTrackChecked,
                Theme.key_windowBackgroundWhite, Theme.key_windowBackgroundWhite);
        sw.setChecked(initialChecked, false);
        sw.setClickable(true);
        sw.setFocusable(true);
        sw.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            sw.setChecked(!sw.isChecked(), true);
        });
        return sw;
    }

    private void applyLoaderState() {
        if (loaderDeterminate) {
            loaderView.setNoProgress(false);
            loaderView.setProgressImmediate(0.68f);
        } else {
            loaderView.setNoProgress(true);
        }
        loaderView.invalidate();
    }

    private void updateSliderBadge(float progress) {
        int pct = Math.max(0, Math.min(100, Math.round(progress * 100f)));
        sliderValueView.setText(String.format(Locale.US, "%d%%", pct));
    }

    public void setNeedDivider(boolean needDivider) {
        this.needDivider = needDivider;
        invalidate();
    }

    public void refresh() {
        int swStyle = NaConfig.INSTANCE.getSwitchStyle().Int();
        String swLabel = swStyle == Switch.SWITCH_STYLE_EXPRESSIVE
                ? "Expressive"
                : (swStyle == Switch.SWITCH_STYLE_MD3 ? "M3" : getString(R.string.Default));
        int swSize = AppearanceConfig.switchSize();
        boolean md3Slider = NaConfig.INSTANCE.getSliderStyle().Int() == SeekBarView.SLIDER_STYLE_MD3;
        int slThick = AppearanceConfig.sliderThickness();
        String sliderLabel = md3Slider ? (slThick + "dp") : getString(R.string.Default);
        String loaderLabel = AppearanceConfig.newLoadingStyle() ? "M3" : getString(R.string.Default);

        summaryView.setText(String.format(Locale.getDefault(), "%s %d%% · %s · %s",
                swLabel, swSize, sliderLabel, loaderLabel));

        primarySwitch.updateColors();
        primarySwitch.requestLayout();
        primarySwitch.invalidate();

        secondarySwitch.updateColors();
        secondarySwitch.requestLayout();
        secondarySwitch.invalidate();

        sliderView.updateColors();
        sliderView.requestLayout();
        sliderView.invalidate();

        loaderView.updateColors();
        applyLoaderState();

        card.invalidate();
        invalidate();
    }

    public void updateColors() {
        titleView.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlueHeader));
        summaryView.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText2));
        sliderValueView.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText));
        hintView.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText2));
        primarySwitch.updateColors();
        secondarySwitch.updateColors();
        sliderView.updateColors();
        loaderView.updateColors();
        cardBackground.invalidateSelf();
        invalidate();
    }

    private int getThemedColor(int key) {
        return Theme.getColor(key, resourcesProvider);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (needDivider) {
            canvas.drawLine(LocaleController.isRTL ? 0 : dp(21), getMeasuredHeight() - 1,
                    getMeasuredWidth() - (LocaleController.isRTL ? dp(21) : 0), getMeasuredHeight() - 1,
                    Theme.dividerPaint);
        }
    }
}
