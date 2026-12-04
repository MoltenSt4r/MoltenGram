package app.exteraless.icons;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextRadioCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import app.exteraless.appearance.AvatarCornersSeekBar;
import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;

/**
 * MD3 settings screen for the local Material Symbols variable icon pack.
 * Uses BaseNekoSettingsActivity + AvatarCornersSeekBar to match MoltenGram's native MD3 design.
 */
public class MaterialSymbolsSettingsActivity extends BaseNekoSettingsActivity {

    private static final int TYPE_PREVIEW = 100;
    private static final int TYPE_SLIDER_WEIGHT = 101;
    private static final int TYPE_SLIDER_GRADE = 102;
    private static final int TYPE_SLIDER_OPSZ = 103;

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

    private int previewRow;
    private int previewDividerRow;

    private int styleHeaderRow;
    private int styleOutlinedRow;
    private int styleRoundedRow;
    private int styleSharpRow;
    private int styleDividerRow;

    private int axesHeaderRow;
    private int fillRow;
    private int weightRow;
    private int gradeRow;
    private int opszRow;
    private int axesDividerRow;

    private int resetRow;
    private int resetDividerRow;

    private PreviewCell previewCell;
    private boolean changed;

    @Override
    public boolean onFragmentCreate() {
        IconPacksConfig.init();
        return super.onFragmentCreate();
    }

    @Override
    protected void updateRows() {
        super.updateRows();

        previewRow = addRow("msPreview");
        previewDividerRow = addRow();

        styleHeaderRow = addRow("msStyleHeader");
        styleOutlinedRow = addRow("msStyleOutlined");
        styleRoundedRow = addRow("msStyleRounded");
        styleSharpRow = addRow("msStyleSharp");
        styleDividerRow = addRow();

        axesHeaderRow = addRow("msAxesHeader");
        fillRow = addRow("msFill");
        weightRow = addRow("msWeight");
        gradeRow = addRow("msGrade");
        opszRow = addRow("msOpsz");
        axesDividerRow = addRow();

        resetRow = addRow("msReset");
        resetDividerRow = addRow();
    }

    @Override
    protected String getActionBarTitle() {
        return getString(R.string.MaterialSymbolsTitle);
    }

    @Override
    protected String getKey() {
        return "material_symbols";
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new ListAdapter(context);
    }

    @Override
    protected void onItemClick(View view, int position, float x, float y) {
        if (position == styleOutlinedRow || position == styleRoundedRow || position == styleSharpRow) {
            int style = position == styleOutlinedRow ? MaterialSymbolsRenderer.STYLE_OUTLINED
                    : position == styleSharpRow ? MaterialSymbolsRenderer.STYLE_SHARP
                    : MaterialSymbolsRenderer.STYLE_ROUNDED;
            if (style == IconPacksConfig.materialSymbolsStyle()) {
                return;
            }
            IconPacksConfig.materialSymbolsStyle.setConfigInt(style);
            if (listAdapter != null) {
                listAdapter.notifyItemRangeChanged(styleOutlinedRow, 3);
            }
            onAxisChanged();
        } else if (position == fillRow) {
            boolean next = !IconPacksConfig.materialSymbolsFill();
            IconPacksConfig.materialSymbolsFill.setConfigBool(next);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(next);
            }
            onAxisChanged();
        } else if (position == resetRow) {
            IconPacksConfig.materialSymbolsStyle.setConfigInt(MaterialSymbolsRenderer.STYLE_ROUNDED);
            IconPacksConfig.materialSymbolsFill.setConfigBool(false);
            IconPacksConfig.materialSymbolsWeight.setConfigInt(400);
            IconPacksConfig.materialSymbolsGrade.setConfigInt(0);
            IconPacksConfig.materialSymbolsOpticalSize.setConfigInt(24);
            onAxisChanged();
            if (listAdapter != null) {
                listAdapter.notifyDataSetChanged();
            }
        }
    }

    private void onAxisChanged() {
        changed = true;
        MaterialSymbolsRenderer.getInstance().clearCache();
        IconPackManager.getInstance().clearCachesSync();
        if (previewCell != null) {
            previewCell.updatePreview();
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

    private static class PreviewCell extends LinearLayout {
        private final ImageView[] views = new ImageView[PREVIEW_RES_IDS.length];

        PreviewCell(Context context) {
            super(context);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER);
            setPadding(dp(16), dp(20), dp(16), dp(20));
            setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            for (int i = 0; i < PREVIEW_RES_IDS.length; i++) {
                ImageView iv = new ImageView(context);
                iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                views[i] = iv;
                addView(iv, new LayoutParams(0, dp(32), 1f));
            }
            updatePreview();
        }

        void updatePreview() {
            int color = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
            int sizePx = dp(28);
            MaterialSymbolsRenderer renderer = MaterialSymbolsRenderer.getInstance();
            for (int i = 0; i < PREVIEW_RES_IDS.length; i++) {
                int cp = MaterialSymbolsMap.getCodepoint(PREVIEW_RES_IDS[i]);
                if (cp != 0) {
                    Bitmap bmp = renderer.renderPreviewBitmap(cp, sizePx, color);
                    views[i].setImageBitmap(bmp);
                }
            }
        }
    }

    private class ListAdapter extends BaseListAdapter {

        ListAdapter(Context context) {
            super(context);
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == TYPE_PREVIEW) {
                previewCell = new PreviewCell(mContext);
                previewCell.setLayoutParams(new RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                return new RecyclerListView.Holder(previewCell);
            } else if (viewType == TYPE_SLIDER_WEIGHT) {
                AvatarCornersSeekBar slider = new AvatarCornersSeekBar(mContext, val -> {
                    int snapped = Math.max(100, Math.min(700, Math.round(val / 100f) * 100));
                    IconPacksConfig.materialSymbolsWeight.setConfigInt(snapped);
                    onAxisChanged();
                }, 100, 700, getString(R.string.MaterialSymbolsWeight), "100", "700");
                slider.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                slider.setLayoutParams(new RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                return new RecyclerListView.Holder(slider);
            } else if (viewType == TYPE_SLIDER_GRADE) {
                AvatarCornersSeekBar slider = new AvatarCornersSeekBar(mContext, val -> {
                    int snapped = Math.max(-50, Math.min(200, Math.round(val / 25f) * 25));
                    IconPacksConfig.materialSymbolsGrade.setConfigInt(snapped);
                    onAxisChanged();
                }, -50, 200, getString(R.string.MaterialSymbolsGrade), "-50", "200");
                slider.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                slider.setLayoutParams(new RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                return new RecyclerListView.Holder(slider);
            } else if (viewType == TYPE_SLIDER_OPSZ) {
                AvatarCornersSeekBar slider = new AvatarCornersSeekBar(mContext, val -> {
                    int snapped = Math.max(20, Math.min(48, Math.round(val / 4f) * 4));
                    IconPacksConfig.materialSymbolsOpticalSize.setConfigInt(snapped);
                    onAxisChanged();
                }, 20, 48, getString(R.string.MaterialSymbolsOpticalSize), "20dp", "48dp");
                slider.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                slider.setLayoutParams(new RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                return new RecyclerListView.Holder(slider);
            }
            return super.onCreateViewHolder(parent, viewType);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position, boolean partial) {
            switch (holder.getItemViewType()) {
                case TYPE_PREVIEW: {
                    ((PreviewCell) holder.itemView).updatePreview();
                    break;
                }
                case TYPE_HEADER: {
                    HeaderCell cell = (HeaderCell) holder.itemView;
                    if (position == styleHeaderRow) {
                        cell.setText(getString(R.string.MaterialSymbolsStyle));
                    } else if (position == axesHeaderRow) {
                        cell.setText(getString(R.string.MaterialSymbolsAxes));
                    }
                    break;
                }
                case TYPE_RADIO: {
                    TextRadioCell cell = (TextRadioCell) holder.itemView;
                    int cur = IconPacksConfig.materialSymbolsStyle();
                    if (position == styleOutlinedRow) {
                        cell.setTextAndCheck("Outlined", cur == MaterialSymbolsRenderer.STYLE_OUTLINED, true);
                    } else if (position == styleRoundedRow) {
                        cell.setTextAndCheck("Rounded", cur == MaterialSymbolsRenderer.STYLE_ROUNDED, true);
                    } else if (position == styleSharpRow) {
                        cell.setTextAndCheck("Sharp", cur == MaterialSymbolsRenderer.STYLE_SHARP, false);
                    }
                    break;
                }
                case TYPE_CHECK: {
                    TextCheckCell cell = (TextCheckCell) holder.itemView;
                    if (position == fillRow) {
                        cell.setTextAndCheck(getString(R.string.MaterialSymbolsFill), IconPacksConfig.materialSymbolsFill(), true);
                    }
                    break;
                }
                case TYPE_SLIDER_WEIGHT: {
                    AvatarCornersSeekBar slider = (AvatarCornersSeekBar) holder.itemView;
                    slider.setValue(IconPacksConfig.materialSymbolsWeight());
                    break;
                }
                case TYPE_SLIDER_GRADE: {
                    AvatarCornersSeekBar slider = (AvatarCornersSeekBar) holder.itemView;
                    slider.setValue(IconPacksConfig.materialSymbolsGrade());
                    break;
                }
                case TYPE_SLIDER_OPSZ: {
                    AvatarCornersSeekBar slider = (AvatarCornersSeekBar) holder.itemView;
                    slider.setValue(IconPacksConfig.materialSymbolsOpticalSize());
                    break;
                }
                case TYPE_TEXT: {
                    TextCell cell = (TextCell) holder.itemView;
                    if (position == resetRow) {
                        cell.setTextAndIcon(getString(R.string.ResetSettings), R.drawable.msg_reset, false);
                        cell.setColors(Theme.key_text_RedRegular, Theme.key_text_RedRegular);
                    }
                    break;
                }
            }
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int type = holder.getItemViewType();
            return type == TYPE_RADIO || type == TYPE_CHECK || type == TYPE_TEXT;
        }

        @Override
        public int getItemViewType(int position) {
            if (position == previewRow) {
                return TYPE_PREVIEW;
            } else if (position == styleHeaderRow || position == axesHeaderRow) {
                return TYPE_HEADER;
            } else if (position == styleOutlinedRow || position == styleRoundedRow || position == styleSharpRow) {
                return TYPE_RADIO;
            } else if (position == fillRow) {
                return TYPE_CHECK;
            } else if (position == weightRow) {
                return TYPE_SLIDER_WEIGHT;
            } else if (position == gradeRow) {
                return TYPE_SLIDER_GRADE;
            } else if (position == opszRow) {
                return TYPE_SLIDER_OPSZ;
            } else if (position == resetRow) {
                return TYPE_TEXT;
            }
            return TYPE_SHADOW;
        }
    }
}
