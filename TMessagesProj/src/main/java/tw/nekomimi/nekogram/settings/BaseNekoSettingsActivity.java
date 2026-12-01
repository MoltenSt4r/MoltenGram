package tw.nekomimi.nekogram.settings;

import static android.view.View.OVER_SCROLL_NEVER;
import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarLayout;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Cells.CreationTextCell;
import org.telegram.ui.Cells.NotificationsCheckCell;
import org.telegram.ui.Cells.SettingsSearchCell;
import org.telegram.ui.Cells.ShadowSectionCell;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextCheckCell2;
import org.telegram.ui.Cells.TextCheckbox2Cell;
import org.telegram.ui.Cells.TextDetailSettingsCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextRadioCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.BlurredRecyclerView;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.FlickerLoadingView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.SizeNotifierFrameLayout;
import org.telegram.ui.Components.URLSpanNoUnderline;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import tw.nekomimi.nekogram.helpers.SettingsHelper;
import tw.nekomimi.nekogram.helpers.SettingsSearchResult;
import tw.nekomimi.nekogram.ui.cells.AccountCell;
import tw.nekomimi.nekogram.ui.cells.EmojiSetCell;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;

public abstract class BaseNekoSettingsActivity extends BaseFragment {

    public static final Object PARTIAL = new Object();

    public static final int TYPE_SHADOW = 1;
    public static final int TYPE_SETTINGS = 2;
    public static final int TYPE_CHECK = 3;
    public static final int TYPE_HEADER = 4;
    public static final int TYPE_NOTIFICATION_CHECK = 5;
    public static final int TYPE_DETAIL_SETTINGS = 6;
    public static final int TYPE_INFO_PRIVACY = 7;
    public static final int TYPE_TEXT = 8;
    public static final int TYPE_CHECKBOX = 9;
    public static final int TYPE_RADIO = 10;
    public static final int TYPE_ACCOUNT = 11;
    public static final int TYPE_EMOJI = 12;
    public static final int TYPE_EMOJI_SELECTION = 13;
    public static final int TYPE_CREATION = 14;
    public static final int TYPE_FLICKER = 15;
    public static final int TYPE_CHECK2 = 16;
    public static final int TYPE_CHECKBOX2 = 17;
    public static final int TYPE_COLLAPSIBLE_HEADER = 18;

    protected BlurredRecyclerView listView;
    protected BaseListAdapter listAdapter;
    protected LinearLayoutManager layoutManager;
    protected Theme.ResourcesProvider resourcesProvider;

    protected int rowCount;
    protected HashMap<String, Integer> rowMap = new HashMap<>(20);
    protected HashMap<Integer, String> rowMapReverse = new HashMap<>(20);


    @Override
    public boolean onFragmentCreate() {
        super.onFragmentCreate();

        updateRows();

        return true;
    }

    @Override
    public View createView(Context context) {
        fragmentView = new BlurContentView(context);
        fragmentView.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundGray));
        SizeNotifierFrameLayout frameLayout = (SizeNotifierFrameLayout) fragmentView;

        listView = new app.exteraless.appearance.SectionCardRecyclerView(context);
        listView.ignoreBlurTopPadding = needActionBarBlur();
        listView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                frameLayout.invalidateBlur();
            }
        });
        listView.additionalClipBottom = dp(200);
        listView.setLayoutManager(layoutManager = new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setVerticalScrollBarEnabled(false);

        DefaultItemAnimator itemAnimator = new DefaultItemAnimator();
        itemAnimator.setChangeDuration(350);
        itemAnimator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
        itemAnimator.setDelayAnimations(false);
        itemAnimator.setSupportsChangeAnimations(false);
        listView.setItemAnimator(itemAnimator);
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        listAdapter = createAdapter(context);

        listView.setAdapter(listAdapter);
        listView.setOnItemClickListener(this::onItemClick);
        listView.setClipToPadding(false);
        listView.setOnItemLongClickListener((view, position, x, y) -> {
            if (onItemLongClick(view, position, x, y)) {
                return true;
            }
            var holder = listView.findViewHolderForAdapterPosition(position);
            var key = getKey();
            if (key != null && holder != null && listAdapter.isEnabled(holder) && rowMapReverse.containsKey(position)) {
                showDialog(new AlertDialog.Builder(context).setItems(new CharSequence[]{getString(R.string.CopyLink)}, (dialogInterface, i) -> {
                    AndroidUtilities.addToClipboard(String.format(Locale.getDefault(), "https://%s/%s?r=%s", getMessagesController().linkPrefix, tw.nekomimi.nekogram.helpers.SettingsHelper.linkPathFor(getKey()), rowMapReverse.get(position)));
                    BulletinFactory.of(BaseNekoSettingsActivity.this).createCopyLinkBulletin().show();
                }).create());
                return true;
            }
            return false;
        });

        // Карточки-секции: штатная геометрия декоратора + радиус из AppearanceConfig.
        // Тень-elevation форсируется в SectionCardRecyclerView.drawBackgroundRect.
        // При sectionRadius == 0 — стоковый плоский вид (карточки визуально отсутствуют).
        listView.setSections(dp(12), dp(app.exteraless.appearance.AppearanceConfig.sectionRadius()), true);
        setupAdaptiveBackground();
        return fragmentView;
    }

    // @Override
    protected void setParentLayout(ActionBarLayout layout) {
        if (layout != null && !hasWhiteActionBar()) {
            resourcesProvider = layout.getLastFragment().getResourceProvider();
        }
        super.setParentLayout(layout);
    }

    @Override
    public ActionBar createActionBar(Context context) {
        ActionBar actionBar = super.createActionBar(context);
        if (hasWhiteActionBar()) {
            actionBar.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
            actionBar.setItemsColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText), false);
            actionBar.setTitleColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
            actionBar.setCastShadows(false);
        }
        actionBar.setTitle(getActionBarTitle());
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        if (AndroidUtilities.isTablet()) {
            actionBar.setOccupyStatusBar(false);
        }
        return actionBar;
    }

    /**
     * Фон actionBar, зависящий от прокрутки. Вынесено в метод, чтобы экран мог
     * сделать шапку прозрачной наверху (topColorKey = -1) — как корневой экран exteraless.
     * Повторный вызов setAdaptiveBackground после первого не перекрашивает шапку,
     * поэтому настраивать нужно именно здесь, а не после createView.
     */
    /**
     * Рисовать ли блюр-подложку под actionBar. Экраны с прозрачной шапкой
     * (корневой экран exteraless) её отключают: подложка закрывает контент под шапкой.
     * Снять её после вызова нельзя — {@code setDrawBlurBackground(null)} падает.
     */
    protected boolean needActionBarBlur() {
        return true;
    }

    protected void setupAdaptiveBackground() {
        if (!needActionBarBlur()) {
            actionBar.setAdaptiveBackground(listView);
        }
    }

    @Override
    protected org.telegram.ui.Components.RecyclerListView getListViewForSimpleGlass() {
        return needActionBarBlur() ? listView : null;
    }

    protected String getKey() {
        return null;
    }

    protected abstract void onItemClick(View view, int position, float x, float y);

    protected boolean onItemLongClick(View view, int position, float x, float y) {
        return false;
    }

    protected abstract BaseListAdapter createAdapter(Context context);

    protected abstract String getActionBarTitle();

    @SuppressLint("NotifyDataSetChanged")
    @Override
    public void onResume() {
        super.onResume();
        if (listView != null) {
            AndroidUtilities.notifyDataSetChanged(listView);
        } else if (listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }
    }

    protected boolean hasWhiteActionBar() {
        return true;
    }

    protected CharSequence getSpannedString(int id) {
        var text = getString(id);
        var builder = new SpannableStringBuilder(text);
        int index1 = text.indexOf("**");
        int index2 = text.lastIndexOf("**");
        if (index1 >= 0 && index2 >= 0 && index1 != index2) {
            builder.replace(index2, index2 + 2, "");
            builder.replace(index1, index1 + 2, "");
            builder.setSpan(new URLSpanNoUnderline("https://core.telegram.org/api/datacenter"), index1, index2 - 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return builder;
    }

    @Override
    public boolean isLightStatusBar() {
        if (!hasWhiteActionBar()) return super.isLightStatusBar();
        int color = getThemedColor(Theme.key_windowBackgroundWhite);
        return ColorUtils.calculateLuminance(color) > 0.7f;
    }

    protected int addRow() {
        return rowCount++;
    }

    // TODO: refactor the whole settings
    protected int addRow(String... keys) {
        var row = rowCount++;
        for (var key : keys) {
            rowMap.put(key, row);
        }
        rowMapReverse.put(row, keys[0]);
        return row;
    }

    public void scrollToRow(String key, Runnable unknown) {
        if (!rowMap.containsKey(key) && expandGroupFor(key) && listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }
        if (rowMap.containsKey(key)) {
            if (listView != null) {
                listView.highlightRow(() -> {
                    // noinspection ConstantConditions
                    int position = rowMap.get(key);
                    layoutManager.scrollToPositionWithOffset(position, dp(60));
                    return position;
                });
            }
        } else if (unknown != null) {
            unknown.run();
        }
    }

    protected void updateRows() {
        rowCount = 0;
        rowMap.clear();
        rowMapReverse.clear();
    }

    protected static final class CollapsibleGroup {
        private final BooleanSupplier expanded;
        private final Consumer<Boolean> setExpanded;

        public CollapsibleGroup(BooleanSupplier expanded, Consumer<Boolean> setExpanded) {
            this.expanded = expanded;
            this.setExpanded = setExpanded;
        }
    }

    protected List<CollapsibleGroup> collapsibleGroups() {
        return Collections.emptyList();
    }

    private boolean expandGroupFor(String key) {
        for (CollapsibleGroup group : collapsibleGroups()) {
            if (group.expanded.getAsBoolean()) {
                continue;
            }
            group.setExpanded.accept(true);
            updateRows();
            if (rowMap.containsKey(key)) {
                return true;
            }
            group.setExpanded.accept(false);
        }
        updateRows();
        return false;
    }

    private final HashMap<Integer, String> searchRows = new HashMap<>();

    public HashMap<Integer, String> getSearchRows() {
        return searchRows;
    }

    public HashMap<Integer, String> getRowMapReverse() {
        return rowMapReverse;
    }

    public void buildRowsForSearch() {
        List<CollapsibleGroup> groups = collapsibleGroups();
        boolean[] was = new boolean[groups.size()];
        for (int i = 0; i < groups.size(); i++) {
            was[i] = groups.get(i).expanded.getAsBoolean();
            groups.get(i).setExpanded.accept(true);
        }
        updateRows();
        searchRows.clear();
        searchRows.putAll(rowMapReverse);
        for (int i = 0; i < groups.size(); i++) {
            groups.get(i).setExpanded.accept(was[i]);
        }
        updateRows();
    }

    public int getSearchGuid() {
        return 0;
    }

    public int getSearchIcon() {
        return 0;
    }

    public String getSearchPrefix() {
        return null;
    }

    public String getSearchTitle() {
        return getActionBarTitle();
    }

    @Override
    public Theme.ResourcesProvider getResourceProvider() {
        return resourcesProvider;
    }

    @Override
    public ArrayList<org.telegram.ui.ActionBar.ThemeDescription> getThemeDescriptions() {
        ArrayList<org.telegram.ui.ActionBar.ThemeDescription> themeDescriptions = new ArrayList<>();
        org.telegram.ui.ActionBar.ThemeDescription.ThemeDescriptionDelegate delegate = () -> {
            if (fragmentView != null) {
                fragmentView.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundGray));
            }
            if (actionBar != null) {
                if (hasWhiteActionBar()) {
                    actionBar.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    actionBar.setItemsColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText), false);
                    actionBar.setTitleColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
                } else {
                    actionBar.setBackgroundColor(getThemedColor(Theme.key_actionBarDefault));
                    actionBar.setItemsColor(getThemedColor(Theme.key_actionBarDefaultIcon), false);
                    actionBar.setTitleColor(getThemedColor(Theme.key_actionBarDefaultTitle));
                }
                getBaseSimpleGlass().updateActionBarFadeDrawable(actionBar);
            }
            if (listView != null) {
                listView.getRecycledViewPool().clear();
                listView.invalidateItemDecorations();
                listView.invalidate();
            }
            if (listAdapter != null) {
                listAdapter.notifyDataSetChanged();
            }
        };

        themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(fragmentView, org.telegram.ui.ActionBar.ThemeDescription.FLAG_BACKGROUND, null, null, null, delegate, Theme.key_windowBackgroundGray));
        if (hasWhiteActionBar()) {
            themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(actionBar, org.telegram.ui.ActionBar.ThemeDescription.FLAG_BACKGROUND, null, null, null, null, Theme.key_windowBackgroundWhite));
            themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(actionBar, org.telegram.ui.ActionBar.ThemeDescription.FLAG_AB_ITEMSCOLOR, null, null, null, null, Theme.key_windowBackgroundWhiteBlackText));
            themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(actionBar, org.telegram.ui.ActionBar.ThemeDescription.FLAG_AB_TITLECOLOR, null, null, null, null, Theme.key_windowBackgroundWhiteBlackText));
        } else {
            themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(actionBar, org.telegram.ui.ActionBar.ThemeDescription.FLAG_BACKGROUND, null, null, null, null, Theme.key_actionBarDefault));
            themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(actionBar, org.telegram.ui.ActionBar.ThemeDescription.FLAG_AB_ITEMSCOLOR, null, null, null, null, Theme.key_actionBarDefaultIcon));
            themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(actionBar, org.telegram.ui.ActionBar.ThemeDescription.FLAG_AB_TITLECOLOR, null, null, null, null, Theme.key_actionBarDefaultTitle));
        }
        themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, org.telegram.ui.ActionBar.ThemeDescription.FLAG_LISTGLOWCOLOR, null, null, null, null, Theme.key_actionBarDefault));
        themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, org.telegram.ui.ActionBar.ThemeDescription.FLAG_SELECTOR, null, null, null, null, Theme.key_listSelector));
        themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, 0, new Class[]{View.class}, Theme.dividerPaint, null, null, Theme.key_divider));
        themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, 0, new Class[]{HeaderCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteBlueHeader));
        themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, 0, new Class[]{TextSettingsCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteBlackText));
        themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, 0, new Class[]{TextSettingsCell.class}, new String[]{"valueTextView"}, null, null, null, Theme.key_windowBackgroundWhiteValueText));
        themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, 0, new Class[]{TextCheckCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteBlackText));
        themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, 0, new Class[]{TextCheckCell.class}, new String[]{"valueTextView"}, null, null, null, Theme.key_windowBackgroundWhiteGrayText2));
        themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, 0, new Class[]{TextCheckCell.class}, new String[]{"checkBox"}, null, null, null, Theme.key_switchTrack));
        themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, 0, new Class[]{TextCheckCell.class}, new String[]{"checkBox"}, null, null, null, Theme.key_switchTrackChecked));
        themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, 0, new Class[]{TextDetailSettingsCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteBlackText));
        themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, 0, new Class[]{TextDetailSettingsCell.class}, new String[]{"valueTextView"}, null, null, null, Theme.key_windowBackgroundWhiteGrayText2));
        themeDescriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, 0, new Class[]{TextInfoPrivacyCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteGrayText4));
        return themeDescriptions;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    public void onInsets(int left, int top, int right, int bottom) {
        if (listView != null) {
            if (needActionBarBlur()) {
                org.telegram.utils.glass.BaseFragmentSimpleGlass.setListViewParams(listView, top, bottom, ActionBar.getCurrentActionBarHeight(), 0);
            } else {
                listView.setPadding(0, 0, 0, bottom);
            }
            listView.setClipToPadding(false);
        }
    }

    private class BlurContentView extends SizeNotifierFrameLayout {

        public Paint blurScrimPaint = new Paint();
        Rect rectTmp = new Rect();

        public BlurContentView(Context context) {
            super(context);
            needBlur = false;
            blurBehindViews.add(this);
        }

        @Override
        protected void drawList(Canvas blurCanvas, boolean top, ArrayList<IViewWithInvalidateCallback> views) {
            for (int j = 0; j < listView.getChildCount(); j++) {
                View child = listView.getChildAt(j);
                if (child.getY() < listView.blurTopPadding + dp(100)) {
                    int restore = blurCanvas.save();
                    blurCanvas.translate(getX() + child.getX(), getY() + listView.getY() + child.getY());
                    child.draw(blurCanvas);
                    blurCanvas.restoreToCount(restore);
                }
            }
        }

        @Override
        protected void dispatchDraw(Canvas canvas) {
            super.dispatchDraw(canvas);
            if (hasWhiteActionBar() && listView.canScrollVertically(-1)) {
                rectTmp.set(0, 0, getMeasuredWidth(), 1);
                blurScrimPaint.setColor(getThemedColor(Theme.key_divider));
                drawBlurRect(canvas, getY(), rectTmp, blurScrimPaint, true);
            }
        }
    }

    protected abstract class BaseListAdapter extends RecyclerListView.SelectionAdapter {

        protected final Context mContext;

        public BaseListAdapter(Context context) {
            mContext = context;
        }

        @Override
        public int getItemCount() {
            return rowCount;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int type = holder.getItemViewType();
            return type == TYPE_SETTINGS || type == TYPE_CHECK || type == TYPE_NOTIFICATION_CHECK || type == TYPE_DETAIL_SETTINGS || type == TYPE_TEXT | type == TYPE_CHECKBOX || type == TYPE_RADIO || type == TYPE_ACCOUNT || type == TYPE_EMOJI || type == TYPE_EMOJI_SELECTION || type == TYPE_CREATION || type == TYPE_CHECK2 || type == TYPE_CHECKBOX2 || type == TYPE_COLLAPSIBLE_HEADER;
        }

        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position, boolean partial) {

        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            var payload = holder.getPayload();
            onBindViewHolder(holder, position, PARTIAL.equals(payload));
            applySectionBackground(holder, position);
        }

        /**
         * openExtera: готовит фон ячейки под механизм карточек-секций.
         * Единый скруглённый фон группы с тенью-elevation рисует сам список
         * ({@link app.exteraless.appearance.SectionCardRecyclerView}) в {@code dispatchDraw}
         * позади контента. Здесь остаётся только выставить прозрачность ячейки:
         * при sectionRadius > 0 фон ячейки прозрачный (просвечивает карточка), селектор
         * нажатия рисует сам список отдельно — кликаемость не страдает. При sectionRadius == 0
         * поведение полностью стоковое: сплошной фон, как задавалось при создании ячейки.
         */
        protected void applySectionBackground(@NonNull RecyclerView.ViewHolder holder, int position) {
            int viewType = holder.getItemViewType();
            if (!isSectionContent(viewType) || viewType == TYPE_COLLAPSIBLE_HEADER) {
                return;
            }
            int radiusDp = app.exteraless.appearance.AppearanceConfig.sectionRadius();
            if (radiusDp <= 0) {
                // Дефолт-safe (0) = сток: сплошной фон, ровно как задавалось при создании ячейки.
                holder.itemView.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                return;
            }
            // Карточка-фон рисуется списком; ячейка должна быть прозрачной, чтобы просвечивала.
            holder.itemView.setBackground(null);
        }

        /**
         * true, если ячейки [posA] и [posB] (соседние) принадлежат одной карточке.
         * Обе должны быть контентными; при separateHeaders заголовок обособляется в свою карточку.
         */
        protected boolean cardConnected(int posA, int posB) {
            int typeA = getItemViewType(posA);
            int typeB = getItemViewType(posB);
            if (!isSectionContent(typeA) || !isSectionContent(typeB)) {
                return false;
            }
            if (app.exteraless.appearance.AppearanceConfig.separateHeaders()
                    && (typeA == TYPE_HEADER || typeB == TYPE_HEADER)) {
                return false;
            }
            return true;
        }

        /** Типы ячеек со сплошным белым фоном — из них собираются карточки-секции. */
        protected boolean isSectionContent(int viewType) {
            // exteraGram: при вынесенных заголовках заголовок лежит на фоне окна,
            // а не в своей карточке — поэтому он вообще не участвует в секциях.
            if (viewType == TYPE_HEADER && app.exteraless.appearance.AppearanceConfig.separateHeaders()) {
                return false;
            }
            switch (viewType) {
                case TYPE_SETTINGS:
                case TYPE_CHECK:
                case TYPE_HEADER:
                case TYPE_NOTIFICATION_CHECK:
                case TYPE_DETAIL_SETTINGS:
                case TYPE_TEXT:
                case TYPE_CHECKBOX:
                case TYPE_RADIO:
                case TYPE_ACCOUNT:
                case TYPE_EMOJI:
                case TYPE_EMOJI_SELECTION:
                case TYPE_CREATION:
                case TYPE_FLICKER:
                case TYPE_CHECK2:
                case TYPE_CHECKBOX2:
                    return true;
                default:
                    // TYPE_SHADOW, TYPE_INFO_PRIVACY и кастомные типы подклассов (>= 100)
                    // считаем границами секций.
                    return false;
            }
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = null;
            switch (viewType) {
                case TYPE_SHADOW:
                    view = new ShadowSectionCell(mContext, resourcesProvider);
                    break;
                case TYPE_SETTINGS:
                    view = new TextSettingsCell(mContext, resourcesProvider);
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_CHECK:
                    view = new TextCheckCell(mContext, resourcesProvider);
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_HEADER: {
                    HeaderCell headerCell = new HeaderCell(mContext, resourcesProvider);
                    // exteraGram: вынесенный заголовок лежит на фоне окна — без белой подложки
                    // и вне карточки. Группировку карточек делает RecyclerListView.setSections
                    // по предикату вью, поэтому исключаем заголовок именно тегом.
                    if (app.exteraless.appearance.AppearanceConfig.separateHeaders()) {
                        headerCell.setTag(RecyclerListView.TAG_NOT_SECTION);
                        // Метрики сняты с 12.9.0 на устройстве (420 dpi): контейнер 114px,
                        // сверху 16, текст 90, снизу 8 до карточки; левый отступ 63px.
                        headerCell.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(6),
                                AndroidUtilities.dp(24), AndroidUtilities.dp(3));
                        headerCell.setHeight(34);
                    } else {
                        headerCell.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    }
                    view = headerCell;
                    break;
                }
                case TYPE_NOTIFICATION_CHECK:
                    view = new NotificationsCheckCell(mContext, resourcesProvider);
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_DETAIL_SETTINGS:
                    view = new TextDetailSettingsCell(mContext);
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_INFO_PRIVACY:
                    view = new TextInfoPrivacyCell(mContext, resourcesProvider);
                    view.setBackground(Theme.getThemedDrawable(mContext, R.drawable.greydivider, getThemedColor(Theme.key_windowBackgroundGrayShadow)));
                    break;
                case TYPE_TEXT:
                    view = new TextCell(mContext, resourcesProvider);
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_CHECKBOX:
                    view = new TextCheckbox2Cell(mContext);
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_RADIO:
                    view = new TextRadioCell(mContext);
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_ACCOUNT:
                    view = new AccountCell(mContext);
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_EMOJI:
                case TYPE_EMOJI_SELECTION:
                    view = new EmojiSetCell(mContext, viewType == TYPE_EMOJI_SELECTION);
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_CREATION:
                    CreationTextCell creationTextCell = new CreationTextCell(mContext, 70, resourcesProvider);
                    creationTextCell.startPadding = 61;
                    view = creationTextCell;
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_FLICKER:
                    view = new FlickerLoadingView(mContext, resourcesProvider);
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_CHECK2:
                    view = new TextCheckCell2(mContext);
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_CHECKBOX2:
                    CheckBoxCell checkBoxCell = new CheckBoxCell(mContext, CheckBoxCell.TYPE_CHECK_BOX_ROUND, 21, getResourceProvider());
                    checkBoxCell.getCheckBoxRound().setDrawBackgroundAsArc(14);
                    checkBoxCell.getCheckBoxRound().setColor(Theme.key_switch2TrackChecked, Theme.key_radioBackground, Theme.key_checkboxCheck);
                    checkBoxCell.setEnabled(true);
                    view = checkBoxCell;
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_COLLAPSIBLE_HEADER:
                    view = new tw.nekomimi.nekogram.ui.cells.CollapsibleHeaderCell(mContext, resourcesProvider);
                    break;
            }
            // noinspection ConstantConditions
            view.setLayoutParams(new RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT));
            return new RecyclerListView.Holder(view);
        }
    }

    /**
     * @noinspection SizeReplaceableByIsEmpty
     */
    protected void showSettingsSearchDialog() {
        try {
            Activity parent = getParentActivity();
            if (parent == null) return;

            ArrayList<SettingsSearchResult> results = SettingsHelper.onCreateSearchArray(fragment -> AndroidUtilities.runOnUIThread(() -> {
                try {
                    presentFragment(fragment);
                } catch (Exception ignore) {
                }
            }));

            final ArrayList<SettingsSearchResult> filtered = new ArrayList<>(results);
            final String[] currentQuery = new String[]{""};
            final int searchHeight = dp(36);
            final int clearSize = dp(36);
            final int pad = dp(12);

            LinearLayout containerLayout = new LinearLayout(parent);
            containerLayout.setOrientation(LinearLayout.VERTICAL);
            containerLayout.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));

            FrameLayout searchFrame = new FrameLayout(parent);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, searchHeight + dp(12));
            layoutParams.leftMargin = dp(10);
            layoutParams.rightMargin = dp(10);
            layoutParams.topMargin = dp(6);
            layoutParams.bottomMargin = dp(2);
            searchFrame.setLayoutParams(layoutParams);
            searchFrame.setClipToPadding(true);
            searchFrame.setClipChildren(true);

            ImageView searchIcon = new ImageView(parent);
            searchIcon.setScaleType(ImageView.ScaleType.CENTER);
            searchIcon.setImageResource(R.drawable.ic_ab_search_solar);
            searchIcon.setColorFilter(new PorterDuffColorFilter(getThemedColor(Theme.key_windowBackgroundWhiteGrayIcon), PorterDuff.Mode.MULTIPLY));
            searchFrame.addView(searchIcon, LayoutHelper.createFrame(48, 48, Gravity.LEFT | Gravity.CENTER_VERTICAL));

            EditTextBoldCursor searchField = new EditTextBoldCursor(parent);
            searchField.setHint(getString(R.string.Search));
            searchField.setTextColor(getThemedColor(Theme.key_dialogTextBlack));
            searchField.setHintTextColor(getThemedColor(Theme.key_windowBackgroundWhiteHintText));
            searchField.setSingleLine(true);
            searchField.setBackground(null);
            searchField.setInputType(InputType.TYPE_CLASS_TEXT);
            searchField.setLineColors(getThemedColor(Theme.key_windowBackgroundWhiteInputField), getThemedColor(Theme.key_windowBackgroundWhiteInputFieldActivated), getThemedColor(Theme.key_text_RedRegular));
            searchField.setPadding(dp(61), pad / 2, dp(48), pad / 2);
            searchField.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.CENTER_VERTICAL));
            searchFrame.addView(searchField);

            ImageView clearButton = new ImageView(parent);
            clearButton.setScaleType(ImageView.ScaleType.CENTER);
            clearButton.setImageResource(R.drawable.ic_close_white);
            clearButton.setBackground(Theme.createSelectorDrawable(getThemedColor(Theme.key_listSelector), Theme.RIPPLE_MASK_CIRCLE_20DP));
            clearButton.setColorFilter(new PorterDuffColorFilter(getThemedColor(Theme.key_windowBackgroundWhiteGrayIcon), PorterDuff.Mode.MULTIPLY));
            clearButton.setLayoutParams(new FrameLayout.LayoutParams(clearSize, clearSize, Gravity.END | Gravity.CENTER_VERTICAL));
            searchFrame.addView(clearButton);
            containerLayout.addView(searchFrame);

            // MD3 search algorithm selector chips (Hybrid / Exact / Fuzzy), synced with SettingsHelper
            final android.widget.HorizontalScrollView algoScroll = new android.widget.HorizontalScrollView(parent);
            algoScroll.setHorizontalScrollBarEnabled(false);
            algoScroll.setClipToPadding(false);
            algoScroll.setPadding(dp(12), dp(2), dp(12), dp(6));
            final LinearLayout algoRow = new LinearLayout(parent);
            algoRow.setOrientation(LinearLayout.HORIZONTAL);
            algoRow.setGravity(Gravity.CENTER_VERTICAL);
            algoScroll.addView(algoRow, new android.widget.HorizontalScrollView.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            final int[] searchAlgos = {
                    SettingsHelper.SEARCH_ALGO_HYBRID,
                    SettingsHelper.SEARCH_ALGO_EXACT,
                    SettingsHelper.SEARCH_ALGO_FUZZY
            };
            final int[] searchAlgoLabels = {
                    R.string.OESearchAlgoHybrid,
                    R.string.OESearchAlgoExact,
                    R.string.OESearchAlgoFuzzy
            };
            final android.widget.TextView[] algoChips = new android.widget.TextView[searchAlgos.length];
            final Runnable[] runSearchRef = new Runnable[1];
            final Runnable updateAlgoChips = () -> {
                int activeAlgo = SettingsHelper.getSearchAlgorithm();
                int activeBg = getThemedColor(Theme.key_featuredStickers_addButton);
                int activeText = getThemedColor(Theme.key_featuredStickers_buttonText);
                int inactiveBg = Theme.multAlpha(getThemedColor(Theme.key_windowBackgroundWhiteBlackText), 0.08f);
                int inactiveText = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);
                for (int i = 0; i < searchAlgos.length; i++) {
                    boolean active = searchAlgos[i] == activeAlgo;
                    algoChips[i].setTextColor(active ? activeText : inactiveText);
                    algoChips[i].setBackground(Theme.createRoundRectDrawable(dp(16), active ? activeBg : inactiveBg));
                }
            };
            for (int i = 0; i < searchAlgos.length; i++) {
                final int algo = searchAlgos[i];
                android.widget.TextView chip = new android.widget.TextView(parent);
                chip.setText(getString(searchAlgoLabels[i]));
                chip.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 13);
                chip.setTypeface(AndroidUtilities.bold());
                chip.setPadding(dp(14), dp(7), dp(14), dp(7));
                chip.setGravity(Gravity.CENTER);
                chip.setSingleLine(true);
                chip.setOnClickListener(v -> {
                    if (SettingsHelper.getSearchAlgorithm() != algo) {
                        SettingsHelper.setSearchAlgorithm(algo);
                        updateAlgoChips.run();
                        if (runSearchRef[0] != null) {
                            runSearchRef[0].run();
                        }
                    }
                });
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                if (i > 0) {
                    clp.leftMargin = dp(8);
                }
                algoRow.addView(chip, clp);
                algoChips[i] = chip;
            }
            updateAlgoChips.run();
            containerLayout.addView(algoScroll, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            AlertDialog.Builder builder = new AlertDialog.Builder(parent, resourceProvider);
            builder.setView(containerLayout);
            builder.setNegativeButton(getString(R.string.Close), null);
            final AlertDialog dialog = builder.create();
            dialog.setOnShowListener(d -> {
                try {
                    searchField.requestFocus();
                    AndroidUtilities.showKeyboard(searchField);
                } catch (Exception ignore) {
                }
            });

            RecyclerListView searchListView = new RecyclerListView(parent);
            searchListView.setOverScrollMode(OVER_SCROLL_NEVER);
            searchListView.setLayoutManager(new LinearLayoutManager(parent, LinearLayoutManager.VERTICAL, false));

            var adapter = new RecyclerListView.SelectionAdapter() {
                @Override
                public boolean isEnabled(RecyclerView.ViewHolder holder) {
                    return true;
                }

                @NonNull
                @Override
                public RecyclerListView.Holder onCreateViewHolder(@NonNull ViewGroup parent1, int viewType) {
                    View view = new SettingsSearchCell(parent);
                    view.setLayoutParams(new RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT));
                    return new RecyclerListView.Holder(view);
                }

                @Override
                public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                    SettingsSearchCell cell = (SettingsSearchCell) holder.itemView;
                    SettingsSearchResult r = filtered.get(position);
                    String[] path = r.path2 != null ? new String[]{r.path1, r.path2} : new String[]{r.path1};
                    CharSequence titleToSet = r.searchTitle == null ? "" : r.searchTitle;
                    String q = currentQuery[0];
                    if (q != null && !q.isEmpty() && titleToSet.length() > 0) {
                        SpannableStringBuilder ss = new SpannableStringBuilder(titleToSet);
                        String lower = titleToSet.toString().toLowerCase();
                        String[] parts = q.split("\\s+");
                        int highlightColor = getThemedColor(Theme.key_windowBackgroundWhiteBlueText4);
                        for (String p : parts) {
                            if (p.isEmpty()) continue;
                            int idx = 0;
                            while (true) {
                                int found = lower.indexOf(p, idx);
                                if (found == -1) break;
                                try {
                                    ss.setSpan(new ForegroundColorSpan(highlightColor), found, found + p.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                                } catch (Exception ignore) {
                                }
                                idx = found + p.length();
                            }
                        }
                        titleToSet = ss;
                    }
                    cell.setTextAndValueAndIcon(titleToSet, path, r.iconResId, position < filtered.size() - 1);
                }

                @Override
                public int getItemCount() {
                    return filtered.size();
                }
            };

            searchListView.setAdapter(adapter);
            searchListView.setOnItemClickListener((v, position) -> {
                if (position < 0 || position >= filtered.size()) return;
                SettingsSearchResult r = filtered.get(position);
                try {
                    if (r.openRunnable != null) r.openRunnable.run();
                } catch (Exception ignore) {
                }
                dialog.dismiss();
            });

            containerLayout.addView(searchListView, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));

            runSearchRef[0] = () -> {
                String q = searchField.getText() == null ? "" : searchField.getText().toString().trim();
                currentQuery[0] = q.toLowerCase();
                filtered.clear();
                if (q.isEmpty()) {
                    filtered.addAll(results);
                } else {
                    int algo = SettingsHelper.getSearchAlgorithm();
                    int highlightColor = getThemedColor(Theme.key_windowBackgroundWhiteBlueText4);
                    ArrayList<android.util.Pair<Double, SettingsSearchResult>> scored = new ArrayList<>();
                    for (SettingsSearchResult item : results) {
                        String[] pathParts = item.path2 != null ? new String[]{item.path1, item.path2} : new String[]{item.path1};
                        SettingsHelper.SearchMatchResult match = SettingsHelper.matchSearchItem(
                                item.searchTitle == null ? "" : item.searchTitle,
                                pathParts, q, algo, highlightColor);
                        if (match != null && match.score > 0) {
                            scored.add(new android.util.Pair<>(match.score, item));
                        }
                    }
                    java.util.Collections.sort(scored, (a, b) -> Double.compare(b.first, a.first));
                    for (android.util.Pair<Double, SettingsSearchResult> pair : scored) {
                        filtered.add(pair.second);
                    }
                }
                adapter.notifyDataSetChanged();
                searchIcon.setVisibility(q.length() > 20 ? View.GONE : View.VISIBLE);
                clearButton.setVisibility(q.isEmpty() ? View.GONE : View.VISIBLE);
            };

            searchField.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @SuppressLint("NotifyDataSetChanged")
                @Override
                public void afterTextChanged(Editable s) {
                    runSearchRef[0].run();
                }
            });

            clearButton.setOnClickListener(v -> {
                searchField.setText("");
                searchField.requestFocus();
                AndroidUtilities.showKeyboard(searchField);
            });
            clearButton.setVisibility(View.GONE);

            showDialog(dialog);
        } catch (Exception ignore) {
        }
    }
}
