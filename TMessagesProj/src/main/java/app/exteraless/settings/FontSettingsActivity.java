package app.exteraless.settings;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.DocumentSelectActivity;

import java.io.File;
import java.util.ArrayList;

import app.exteraless.appearance.AvatarCornersSeekBar;
import app.exteraless.appearance.CustomFontManager;
import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;

/**
 * MD3 Typography settings screen using BaseNekoSettingsActivity + AvatarCornersSeekBar:
 * - Separate custom .ttf/.otf file pickers for Headers, Body text, and Monospace.
 * - Independent Google Sans Flex toggles with full variable axes (wght, ROND, GRAD, wdth, opsz, slnt).
 */
public class FontSettingsActivity extends BaseNekoSettingsActivity {

    private static final int TYPE_PREVIEW = 100;
    private static final int TYPE_SLIDER_H_WGHT = 101;
    private static final int TYPE_SLIDER_H_ROND = 102;
    private static final int TYPE_SLIDER_H_GRAD = 103;
    private static final int TYPE_SLIDER_H_WDTH = 104;
    private static final int TYPE_SLIDER_H_OPSZ = 105;
    private static final int TYPE_SLIDER_H_SLNT = 106;
    private static final int TYPE_SLIDER_B_WGHT = 107;
    private static final int TYPE_SLIDER_B_ROND = 108;
    private static final int TYPE_SLIDER_B_GRAD = 109;
    private static final int TYPE_SLIDER_B_WDTH = 110;
    private static final int TYPE_SLIDER_B_OPSZ = 111;
    private static final int TYPE_SLIDER_B_SLNT = 112;

    private int previewRow;
    private int previewDividerRow;

    private int headerSectionRow;
    private int gsfHeaderToggleRow;
    private int hWghtRow, hRondRow, hGradRow, hWdthRow, hOpszRow, hSlntRow;
    private int customHeaderPickRow;
    private int customHeaderResetRow;
    private int headerDividerRow;

    private int bodySectionRow;
    private int gsfBodyToggleRow;
    private int bWghtRow, bRondRow, bGradRow, bWdthRow, bOpszRow, bSlntRow;
    private int customBodyPickRow;
    private int customBodyResetRow;
    private int bodyDividerRow;

    private int monoSectionRow;
    private int customMonoPickRow;
    private int customMonoResetRow;
    private int monoDividerRow;

    private int resetAllRow;
    private int resetDividerRow;

    private FontPreviewCell previewCell;
    private boolean changed;

    @Override
    protected void updateRows() {
        super.updateRows();

        previewRow = addRow("fontPreview");
        previewDividerRow = addRow();

        // Headers
        headerSectionRow = addRow("fontHeaderSec");
        gsfHeaderToggleRow = addRow("gsfHeaderToggle");
        if (CustomFontManager.isGsfHeaderEnabled()) {
            hWghtRow = addRow("gsfHWght");
            hRondRow = addRow("gsfHRond");
            hGradRow = addRow("gsfHGrad");
            hWdthRow = addRow("gsfHWdth");
            hOpszRow = addRow("gsfHOpsz");
            hSlntRow = addRow("gsfHSlnt");
        } else {
            hWghtRow = hRondRow = hGradRow = hWdthRow = hOpszRow = hSlntRow = -1;
        }
        customHeaderPickRow = addRow("customHeaderPick");
        customHeaderResetRow = CustomFontManager.hasCustomFont(CustomFontManager.SLOT_HEADER) ? addRow("customHeaderReset") : -1;
        headerDividerRow = addRow();

        // Body
        bodySectionRow = addRow("fontBodySec");
        gsfBodyToggleRow = addRow("gsfBodyToggle");
        if (CustomFontManager.isGsfBodyEnabled()) {
            bWghtRow = addRow("gsfBWght");
            bRondRow = addRow("gsfBRond");
            bGradRow = addRow("gsfBGrad");
            bWdthRow = addRow("gsfBWdth");
            bOpszRow = addRow("gsfBOpsz");
            bSlntRow = addRow("gsfBSlnt");
        } else {
            bWghtRow = bRondRow = bGradRow = bWdthRow = bOpszRow = bSlntRow = -1;
        }
        customBodyPickRow = addRow("customBodyPick");
        customBodyResetRow = CustomFontManager.hasCustomFont(CustomFontManager.SLOT_BODY) ? addRow("customBodyReset") : -1;
        bodyDividerRow = addRow();

        // Monospace
        monoSectionRow = addRow("fontMonoSec");
        customMonoPickRow = addRow("customMonoPick");
        customMonoResetRow = CustomFontManager.hasCustomFont(CustomFontManager.SLOT_MONO) ? addRow("customMonoReset") : -1;
        monoDividerRow = addRow();

        // Reset all
        resetAllRow = addRow("fontResetAll");
        resetDividerRow = addRow();
    }

    @Override
    protected String getActionBarTitle() {
        return getString(R.string.CustomFontsTitle);
    }

    @Override
    protected String getKey() {
        return "custom_fonts";
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new ListAdapter(context);
    }

    @Override
    protected void onItemClick(View view, int position, float x, float y) {
        if (position == gsfHeaderToggleRow) {
            boolean next = !CustomFontManager.isGsfHeaderEnabled();
            CustomFontManager.setGsfHeaderEnabled(next);
            onFontChanged(true);
        } else if (position == gsfBodyToggleRow) {
            boolean next = !CustomFontManager.isGsfBodyEnabled();
            CustomFontManager.setGsfBodyEnabled(next);
            onFontChanged(true);
        } else if (position == customHeaderPickRow) {
            pickFontFile(CustomFontManager.SLOT_HEADER);
        } else if (position == customBodyPickRow) {
            pickFontFile(CustomFontManager.SLOT_BODY);
        } else if (position == customMonoPickRow) {
            pickFontFile(CustomFontManager.SLOT_MONO);
        } else if (position == customHeaderResetRow) {
            CustomFontManager.clearCustomFont(CustomFontManager.SLOT_HEADER);
            onFontChanged(true);
        } else if (position == customBodyResetRow) {
            CustomFontManager.clearCustomFont(CustomFontManager.SLOT_BODY);
            onFontChanged(true);
        } else if (position == customMonoResetRow) {
            CustomFontManager.clearCustomFont(CustomFontManager.SLOT_MONO);
            onFontChanged(true);
        } else if (position == resetAllRow) {
            CustomFontManager.resetAll();
            onFontChanged(true);
        }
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
                    onFontChanged(true);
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

    private void onFontChanged(boolean rebuildRows) {
        changed = true;
        AndroidUtilities.clearTypefaceCache();
        if (rebuildRows) {
            updateRows();
            if (listAdapter != null) {
                listAdapter.notifyDataSetChanged();
            }
        }
        if (previewCell != null) {
            previewCell.updatePreview();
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

    private static class FontPreviewCell extends LinearLayout {
        private final TextView headerView;
        private final TextView bodyView;
        private final TextView monoView;

        FontPreviewCell(Context context) {
            super(context);
            setOrientation(VERTICAL);
            setPadding(dp(20), dp(16), dp(20), dp(16));
            setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));

            headerView = new TextView(context);
            headerView.setText("MoltenGram · Header 123");
            headerView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
            headerView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            addView(headerView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));

            bodyView = new TextView(context);
            bodyView.setText("The quick brown fox jumps over the lazy dog. Съешь ещё этих мягких французских булок, 0123456789.");
            bodyView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            bodyView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            addView(bodyView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));

            monoView = new TextView(context);
            monoView.setText("const font = \"MoltenGram\"; // 0xFF");
            monoView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            monoView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
            addView(monoView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            updatePreview();
        }

        void updatePreview() {
            Typeface h = AndroidUtilities.headerTypeface();
            headerView.setTypeface(h != null ? h : Typeface.DEFAULT_BOLD);
            Typeface b = AndroidUtilities.regular();
            bodyView.setTypeface(b != null ? b : Typeface.DEFAULT);
            Typeface m = AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MONO);
            monoView.setTypeface(m != null ? m : Typeface.MONOSPACE);
        }
    }

    private class ListAdapter extends BaseListAdapter {

        ListAdapter(Context context) {
            super(context);
        }

        private AvatarCornersSeekBar makeSlider(int min, int max, String title, String left, String right, AvatarCornersSeekBar.OnDrag onDrag) {
            AvatarCornersSeekBar slider = new AvatarCornersSeekBar(mContext, onDrag, min, max, title, left, right);
            slider.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            slider.setLayoutParams(new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return slider;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            switch (viewType) {
                case TYPE_PREVIEW:
                    previewCell = new FontPreviewCell(mContext);
                    previewCell.setLayoutParams(new RecyclerView.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                    return new RecyclerListView.Holder(previewCell);
                case TYPE_SLIDER_H_WGHT:
                    return new RecyclerListView.Holder(makeSlider(100, 900, getString(R.string.CustomFontsAxisWeight), "100", "900",
                            v -> { CustomFontManager.setGsfHeaderWeight(v); onFontChanged(false); }));
                case TYPE_SLIDER_H_ROND:
                    return new RecyclerListView.Holder(makeSlider(0, 100, getString(R.string.CustomFontsAxisRoundness), "0", "100",
                            v -> { CustomFontManager.setGsfHeaderRoundness(v); onFontChanged(false); }));
                case TYPE_SLIDER_H_GRAD:
                    return new RecyclerListView.Holder(makeSlider(0, 100, getString(R.string.CustomFontsAxisGrade), "0", "100",
                            v -> { CustomFontManager.setGsfHeaderGrade(v); onFontChanged(false); }));
                case TYPE_SLIDER_H_WDTH:
                    return new RecyclerListView.Holder(makeSlider(50, 150, getString(R.string.CustomFontsAxisWidth), "50%", "150%",
                            v -> { CustomFontManager.setGsfHeaderWidth(v); onFontChanged(false); }));
                case TYPE_SLIDER_H_OPSZ:
                    return new RecyclerListView.Holder(makeSlider(8, 72, getString(R.string.CustomFontsAxisOpticalSize), "8", "72",
                            v -> { CustomFontManager.setGsfHeaderOpticalSize(v); onFontChanged(false); }));
                case TYPE_SLIDER_H_SLNT:
                    return new RecyclerListView.Holder(makeSlider(-10, 0, getString(R.string.CustomFontsAxisSlant), "-10", "0",
                            v -> { CustomFontManager.setGsfHeaderSlant(v); onFontChanged(false); }));
                case TYPE_SLIDER_B_WGHT:
                    return new RecyclerListView.Holder(makeSlider(100, 900, getString(R.string.CustomFontsAxisWeight), "100", "900",
                            v -> { CustomFontManager.setGsfBodyWeight(v); onFontChanged(false); }));
                case TYPE_SLIDER_B_ROND:
                    return new RecyclerListView.Holder(makeSlider(0, 100, getString(R.string.CustomFontsAxisRoundness), "0", "100",
                            v -> { CustomFontManager.setGsfBodyRoundness(v); onFontChanged(false); }));
                case TYPE_SLIDER_B_GRAD:
                    return new RecyclerListView.Holder(makeSlider(0, 100, getString(R.string.CustomFontsAxisGrade), "0", "100",
                            v -> { CustomFontManager.setGsfBodyGrade(v); onFontChanged(false); }));
                case TYPE_SLIDER_B_WDTH:
                    return new RecyclerListView.Holder(makeSlider(50, 150, getString(R.string.CustomFontsAxisWidth), "50%", "150%",
                            v -> { CustomFontManager.setGsfBodyWidth(v); onFontChanged(false); }));
                case TYPE_SLIDER_B_OPSZ:
                    return new RecyclerListView.Holder(makeSlider(8, 72, getString(R.string.CustomFontsAxisOpticalSize), "8", "72",
                            v -> { CustomFontManager.setGsfBodyOpticalSize(v); onFontChanged(false); }));
                case TYPE_SLIDER_B_SLNT:
                    return new RecyclerListView.Holder(makeSlider(-10, 0, getString(R.string.CustomFontsAxisSlant), "-10", "0",
                            v -> { CustomFontManager.setGsfBodySlant(v); onFontChanged(false); }));
            }
            return super.onCreateViewHolder(parent, viewType);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position, boolean partial) {
            switch (holder.getItemViewType()) {
                case TYPE_PREVIEW:
                    ((FontPreviewCell) holder.itemView).updatePreview();
                    break;
                case TYPE_HEADER: {
                    HeaderCell cell = (HeaderCell) holder.itemView;
                    if (position == headerSectionRow) cell.setText(getString(R.string.CustomFontsHeadersSection));
                    else if (position == bodySectionRow) cell.setText(getString(R.string.CustomFontsBodySection));
                    else if (position == monoSectionRow) cell.setText(getString(R.string.CustomFontsMonoSection));
                    break;
                }
                case TYPE_CHECK: {
                    TextCheckCell cell = (TextCheckCell) holder.itemView;
                    if (position == gsfHeaderToggleRow) {
                        cell.setTextAndCheck("Google Sans Flex", CustomFontManager.isGsfHeaderEnabled(), true);
                    } else if (position == gsfBodyToggleRow) {
                        cell.setTextAndCheck("Google Sans Flex", CustomFontManager.isGsfBodyEnabled(), true);
                    }
                    break;
                }
                case TYPE_TEXT: {
                    TextCell cell = (TextCell) holder.itemView;
                    if (position == customHeaderPickRow) {
                        bindPickRow(cell, CustomFontManager.SLOT_HEADER, customHeaderResetRow != -1);
                    } else if (position == customBodyPickRow) {
                        bindPickRow(cell, CustomFontManager.SLOT_BODY, customBodyResetRow != -1);
                    } else if (position == customMonoPickRow) {
                        bindPickRow(cell, CustomFontManager.SLOT_MONO, customMonoResetRow != -1);
                    } else if (position == customHeaderResetRow || position == customBodyResetRow || position == customMonoResetRow) {
                        cell.setTextAndIcon(getString(R.string.CustomFontsResetSlot), R.drawable.msg_delete, false);
                        cell.setColors(Theme.key_text_RedRegular, Theme.key_text_RedRegular);
                    } else if (position == resetAllRow) {
                        cell.setTextAndIcon(getString(R.string.ResetSettings), R.drawable.msg_reset, false);
                        cell.setColors(Theme.key_text_RedRegular, Theme.key_text_RedRegular);
                    }
                    break;
                }
                case TYPE_SLIDER_H_WGHT: ((AvatarCornersSeekBar) holder.itemView).setValue(CustomFontManager.getGsfHeaderWeight()); break;
                case TYPE_SLIDER_H_ROND: ((AvatarCornersSeekBar) holder.itemView).setValue(CustomFontManager.getGsfHeaderRoundness()); break;
                case TYPE_SLIDER_H_GRAD: ((AvatarCornersSeekBar) holder.itemView).setValue(CustomFontManager.getGsfHeaderGrade()); break;
                case TYPE_SLIDER_H_WDTH: ((AvatarCornersSeekBar) holder.itemView).setValue(CustomFontManager.getGsfHeaderWidth()); break;
                case TYPE_SLIDER_H_OPSZ: ((AvatarCornersSeekBar) holder.itemView).setValue(CustomFontManager.getGsfHeaderOpticalSize()); break;
                case TYPE_SLIDER_H_SLNT: ((AvatarCornersSeekBar) holder.itemView).setValue(CustomFontManager.getGsfHeaderSlant()); break;
                case TYPE_SLIDER_B_WGHT: ((AvatarCornersSeekBar) holder.itemView).setValue(CustomFontManager.getGsfBodyWeight()); break;
                case TYPE_SLIDER_B_ROND: ((AvatarCornersSeekBar) holder.itemView).setValue(CustomFontManager.getGsfBodyRoundness()); break;
                case TYPE_SLIDER_B_GRAD: ((AvatarCornersSeekBar) holder.itemView).setValue(CustomFontManager.getGsfBodyGrade()); break;
                case TYPE_SLIDER_B_WDTH: ((AvatarCornersSeekBar) holder.itemView).setValue(CustomFontManager.getGsfBodyWidth()); break;
                case TYPE_SLIDER_B_OPSZ: ((AvatarCornersSeekBar) holder.itemView).setValue(CustomFontManager.getGsfBodyOpticalSize()); break;
                case TYPE_SLIDER_B_SLNT: ((AvatarCornersSeekBar) holder.itemView).setValue(CustomFontManager.getGsfBodySlant()); break;
            }
        }

        private void bindPickRow(TextCell cell, int slot, boolean divider) {
            boolean has = CustomFontManager.hasCustomFont(slot);
            String name = CustomFontManager.getCustomFontName(slot);
            String val = has && !TextUtils.isEmpty(name) ? name : getString(R.string.Default);
            cell.setTextAndValueAndIcon(getString(R.string.CustomFontsPickFile), val, R.drawable.msg_view_file, divider);
            cell.setColors(Theme.key_windowBackgroundWhiteBlueIcon, Theme.key_windowBackgroundWhiteBlackText);
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int type = holder.getItemViewType();
            return type == TYPE_CHECK || type == TYPE_TEXT;
        }

        @Override
        public int getItemViewType(int position) {
            if (position == previewRow) return TYPE_PREVIEW;
            if (position == headerSectionRow || position == bodySectionRow || position == monoSectionRow) return TYPE_HEADER;
            if (position == gsfHeaderToggleRow || position == gsfBodyToggleRow) return TYPE_CHECK;
            if (position == customHeaderPickRow || position == customHeaderResetRow
                    || position == customBodyPickRow || position == customBodyResetRow
                    || position == customMonoPickRow || position == customMonoResetRow
                    || position == resetAllRow) return TYPE_TEXT;
            if (position == hWghtRow) return TYPE_SLIDER_H_WGHT;
            if (position == hRondRow) return TYPE_SLIDER_H_ROND;
            if (position == hGradRow) return TYPE_SLIDER_H_GRAD;
            if (position == hWdthRow) return TYPE_SLIDER_H_WDTH;
            if (position == hOpszRow) return TYPE_SLIDER_H_OPSZ;
            if (position == hSlntRow) return TYPE_SLIDER_H_SLNT;
            if (position == bWghtRow) return TYPE_SLIDER_B_WGHT;
            if (position == bRondRow) return TYPE_SLIDER_B_ROND;
            if (position == bGradRow) return TYPE_SLIDER_B_GRAD;
            if (position == bWdthRow) return TYPE_SLIDER_B_WDTH;
            if (position == bOpszRow) return TYPE_SLIDER_B_OPSZ;
            if (position == bSlntRow) return TYPE_SLIDER_B_SLNT;
            return TYPE_SHADOW;
        }
    }
}
