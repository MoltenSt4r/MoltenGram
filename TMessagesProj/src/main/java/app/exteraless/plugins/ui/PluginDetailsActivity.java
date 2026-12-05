package app.exteraless.plugins.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.Pair;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.LinkSpanDrawable;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import app.exteraless.plugins.Plugin;
import app.exteraless.plugins.PluginsConstants;
import app.exteraless.utils.UIUtil;

/**
 * Full-screen Aurora / Google Play style plugin details screen.
 */
public class PluginDetailsActivity extends BaseFragment {

    private static final int MENU_VERSIONS = 1;
    private static final int MENU_OPEN_POST = 2;

    private final PluginStoreActivity.StorePlugin plugin;
    private final PluginStoreActivity parentActivity;
    private final List<PluginStoreActivity.StorePlugin> allPlugins;

    private LinearLayout actionsContainer;

    public PluginDetailsActivity(PluginStoreActivity.StorePlugin plugin,
                                 PluginStoreActivity parentActivity,
                                 List<PluginStoreActivity.StorePlugin> allPlugins) {
        this.plugin = plugin;
        this.parentActivity = parentActivity;
        this.allPlugins = allPlugins;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle("");
        actionBar.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        actionBar.setTitleColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        actionBar.setItemsColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText), false);
        actionBar.setItemsBackgroundColor(Theme.getColor(Theme.key_actionBarWhiteSelector), false);
        actionBar.setCastShadows(false);

        ActionBarMenu menu = actionBar.createMenu();
        menu.addItem(MENU_VERSIONS, R.drawable.msg_download);
        menu.addItem(MENU_OPEN_POST, R.drawable.msg_link);

        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == MENU_VERSIONS) {
                    openManualDownload();
                } else if (id == MENU_OPEN_POST) {
                    openAuthorLink();
                }
            }
        });

        ScrollView scrollView = new ScrollView(context);
        scrollView.setVerticalScrollBarEnabled(false);
        scrollView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        scrollView.setFillViewport(true);

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(8), dp(18), dp(36));

        if (plugin != null) {
            buildHeroHeader(context, content);
            buildActionButtons(context, content);
            buildStatChips(context, content);
            buildAboutCard(context, content);
            buildSourceSection(context, content);
            buildSimilarSection(context, content);
        }

        scrollView.addView(content, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        fragmentView = scrollView;
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (plugin != null && actionsContainer != null) {
            PluginStoreActivity.invalidateInstalledPluginsCache();
            refreshActionButtons(getContext());
        }
    }

    private int getAccentColor() {
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        return accent != 0 ? accent : 0xff00d2b4;
    }

    private void buildHeroHeader(Context context, LinearLayout content) {
        LinearLayout headerRow = new LinearLayout(context);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        content.addView(headerRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 20));

        // 76dp squircle icon
        FrameLayout iconContainer = new FrameLayout(context);
        GradientDrawable iconBg = new GradientDrawable();
        iconBg.setCornerRadius(dp(20));
        iconBg.setColor(Theme.getColor(Theme.key_windowBackgroundGray));
        iconContainer.setBackground(iconBg);

        ImageView defaultIconView = new ImageView(context);
        defaultIconView.setImageResource(R.drawable.baseline_extension_24);
        defaultIconView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        defaultIconView.setColorFilter(new PorterDuffColorFilter(getAccentColor(), PorterDuff.Mode.SRC_IN));
        iconContainer.addView(defaultIconView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        BackupImageView iconView = new BackupImageView(context);
        iconView.setRoundRadius(dp(20));
        iconView.setVisibility(View.GONE);
        iconContainer.addView(iconView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        headerRow.addView(iconContainer, LayoutHelper.createLinear(76, 76));

        bindIcon(context, iconView, defaultIconView, plugin);

        LinearLayout titleCol = new LinearLayout(context);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        headerRow.addView(titleCol, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 16, 0, 0, 0));

        TextView nameView = new TextView(context);
        nameView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22);
        nameView.setTypeface(AndroidUtilities.bold());
        nameView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        nameView.setMaxLines(2);
        nameView.setEllipsize(TextUtils.TruncateAt.END);
        nameView.setText(plugin.name != null ? plugin.name : plugin.id);
        titleCol.addView(nameView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextView authorView = new TextView(context);
        authorView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        authorView.setTypeface(AndroidUtilities.bold());
        authorView.setTextColor(getAccentColor());
        String authorText = !TextUtils.isEmpty(plugin.author) ? plugin.author :
                (!TextUtils.isEmpty(plugin.sourceChannel) ? plugin.sourceChannel : "Community");
        authorView.setText(authorText);
        authorView.setSingleLine(true);
        authorView.setEllipsize(TextUtils.TruncateAt.END);
        authorView.setOnClickListener(v -> openAuthorLink());
        titleCol.addView(authorView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 3, 0, 0));

        StringBuilder verLine = new StringBuilder();
        verLine.append(!TextUtils.isEmpty(plugin.version) ? "v" + plugin.version : "v1.0");
        if (!TextUtils.isEmpty(plugin.size)) {
            verLine.append(" (").append(plugin.size).append(")");
        }
        TextView verView = new TextView(context);
        verView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        verView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        verView.setText(verLine.toString());
        titleCol.addView(verView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));
    }

    private void buildActionButtons(Context context, LinearLayout content) {
        actionsContainer = new LinearLayout(context);
        actionsContainer.setOrientation(LinearLayout.HORIZONTAL);
        actionsContainer.setGravity(Gravity.CENTER_VERTICAL);
        content.addView(actionsContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 16));
        refreshActionButtons(context);
    }

    private void refreshActionButtons(Context context) {
        if (context == null || actionsContainer == null || plugin == null) return;
        actionsContainer.removeAllViews();

        int accent = getAccentColor();
        int onAccent = UIUtil.getOnAccentColor(accent);
        int tonalBg = Theme.multAlpha(accent, 0.22f);
        int tonalRipple = Theme.multAlpha(accent, 0.34f);

        boolean installed = plugin.isInstalled();
        boolean hasUpdate = installed && plugin.hasUpdate();

        // Left pill: "Ручная загрузка" (or "Удалить" when installed)
        TextView leftBtn = new TextView(context);
        leftBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        leftBtn.setTypeface(AndroidUtilities.bold());
        leftBtn.setGravity(Gravity.CENTER);
        leftBtn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        leftBtn.setBackground(Theme.createSimpleSelectorRoundRectDrawable(dp(22), tonalBg, tonalRipple));
        if (installed) {
            leftBtn.setText(getString(R.string.Delete));
            leftBtn.setOnClickListener(v -> {
                if (parentActivity != null) {
                    parentActivity.showInstalledOptions(plugin);
                }
            });
        } else {
            leftBtn.setText("Ручная загрузка");
            leftBtn.setOnClickListener(v -> openManualDownload());
        }
        actionsContainer.addView(leftBtn, LayoutHelper.createLinear(0, 44, 1f, 0, 0, 6, 0));

        // Right pill: primary action ("Установить" / "Обновить" / "Установлено")
        TextView rightBtn = new TextView(context);
        rightBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        rightBtn.setTypeface(AndroidUtilities.bold());
        rightBtn.setGravity(Gravity.CENTER);

        if (plugin.downloading) {
            rightBtn.setText(getString(R.string.PluginsStoreDownloading));
            rightBtn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            rightBtn.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
                    dp(22), Theme.getColor(Theme.key_windowBackgroundGray), tonalRipple));
            rightBtn.setEnabled(false);
        } else if (installed && !hasUpdate) {
            rightBtn.setText(getString(R.string.PluginsStoreInstalled));
            rightBtn.setTextColor(accent);
            rightBtn.setBackground(Theme.createSimpleSelectorRoundRectDrawable(dp(22), tonalBg, tonalRipple));
            rightBtn.setOnClickListener(v -> {
                if (parentActivity != null) {
                    parentActivity.showInstalledOptions(plugin);
                }
            });
        } else {
            rightBtn.setText(hasUpdate ? getString(R.string.PluginsStoreUpdate) : getString(R.string.PluginsStoreInstall));
            rightBtn.setTextColor(onAccent);
            rightBtn.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
                    dp(22), accent, Theme.multAlpha(onAccent, 0.18f)));
            rightBtn.setOnClickListener(v -> {
                if (parentActivity != null) {
                    parentActivity.downloadAndInstall(plugin);
                    refreshActionButtons(context);
                }
            });
        }
        actionsContainer.addView(rightBtn, LayoutHelper.createLinear(0, 44, 1f, 6, 0, 0, 0));
    }

    private void buildStatChips(Context context, LinearLayout content) {
        HorizontalScrollView scroll = new HorizontalScrollView(context);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);

        LinearLayout chipsRow = new LinearLayout(context);
        chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        chipsRow.setGravity(Gravity.CENTER_VERTICAL);
        scroll.addView(chipsRow, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
        content.addView(scroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 20));

        // 1. Open Source / format
        int licIcon = plugin.isOpenSource ? R.drawable.msg_check : R.drawable.baseline_extension_24;
        String licText = plugin.isOpenSource
                ? getString(R.string.PluginsStoreOpenSource)
                : (plugin.format != null ? plugin.format : ".eaf");
        chipsRow.addView(createTonalChip(context, licIcon, licText, null),
                LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 0, 8, 0));

        // 2. Source channel
        String srcText = !TextUtils.isEmpty(plugin.sourceChannel) ? plugin.sourceChannel :
                (!TextUtils.isEmpty(plugin.author) ? plugin.author : "Community");
        chipsRow.addView(createTonalChip(context, R.drawable.msg_channel, srcText, v -> {
            if (parentActivity != null) {
                parentActivity.openPluginMessage(plugin);
            }
        }), LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 0, 8, 0));

        // 3. Size
        if (!TextUtils.isEmpty(plugin.size)) {
            chipsRow.addView(createTonalChip(context, R.drawable.msg_media, plugin.size, null),
                    LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 0, 8, 0));
        }

        // 4. Date
        String dateText = !TextUtils.isEmpty(plugin.updateDate) ? plugin.updateDate : null;
        if (dateText == null && plugin.message != null && plugin.message.date > 0) {
            dateText = LocaleController.formatDateChat(plugin.message.date);
        }
        if (!TextUtils.isEmpty(dateText)) {
            chipsRow.addView(createTonalChip(context, R.drawable.contacts_sort_time, dateText, null),
                    LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
        }
    }

    private View createTonalChip(Context context, int iconResId, String text, View.OnClickListener onClick) {
        int accent = getAccentColor();
        LinearLayout chip = new LinearLayout(context);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setPadding(dp(12), dp(8), dp(12), dp(8));
        chip.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
                dp(10),
                Theme.multAlpha(accent, 0.18f),
                Theme.multAlpha(accent, 0.30f)
        ));

        if (iconResId != 0) {
            ImageView icon = new ImageView(context);
            icon.setImageResource(iconResId);
            icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            icon.setColorFilter(new PorterDuffColorFilter(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText), PorterDuff.Mode.SRC_IN));
            chip.addView(icon, LayoutHelper.createLinear(16, 16, Gravity.CENTER_VERTICAL, 0, 0, 7, 0));
        }

        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        tv.setSingleLine(true);
        chip.addView(tv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        if (onClick != null) {
            chip.setOnClickListener(onClick);
        }
        return chip;
    }

    private void buildAboutCard(Context context, LinearLayout content) {
        TextView title = createSectionTitle(context, "Описание");
        content.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setCornerRadius(dp(14));
        cardBg.setColor(Theme.multAlpha(getAccentColor(), 0.16f));
        card.setBackground(cardBg);

        LinkSpanDrawable.LinksTextView descText = new LinkSpanDrawable.LinksTextView(context);
        descText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        descText.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        descText.setLinkTextColor(getAccentColor());
        descText.setLineSpacing(0, 1.3f);
        descText.setText(!TextUtils.isEmpty(plugin.description) ? plugin.description :
                (plugin.name != null ? plugin.name : "Плагин") + " — расширение для клиента Telegram.");
        card.addView(descText, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        if (plugin.tags != null && !plugin.tags.isEmpty()) {
            TextView tagsView = new TextView(context);
            tagsView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            tagsView.setTextColor(getAccentColor());
            StringBuilder tb = new StringBuilder();
            for (String t : plugin.tags) {
                if (TextUtils.isEmpty(t)) continue;
                if (tb.length() > 0) tb.append("  ");
                tb.append("#").append(t);
            }
            tagsView.setText(tb.toString());
            card.addView(tagsView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 10, 0, 0));
        }

        content.addView(card, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 22));
    }

    private void buildSourceSection(Context context, LinearLayout content) {
        String target = !TextUtils.isEmpty(plugin.channelPost) ? plugin.channelPost :
                (!TextUtils.isEmpty(plugin.sourceChannel) ? plugin.sourceChannel : plugin.author);
        if (TextUtils.isEmpty(target)) return;

        TextView title = createSectionTitle(context, "Источник");
        content.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        int accent = getAccentColor();
        card.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
                dp(14),
                Theme.multAlpha(accent, 0.14f),
                Theme.multAlpha(accent, 0.24f)
        ));

        ImageView linkIcon = new ImageView(context);
        linkIcon.setImageResource(R.drawable.msg_link);
        linkIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        linkIcon.setColorFilter(new PorterDuffColorFilter(accent, PorterDuff.Mode.SRC_IN));
        card.addView(linkIcon, LayoutHelper.createLinear(18, 18, Gravity.CENTER_VERTICAL, 0, 0, 10, 0));

        TextView linkRow = new TextView(context);
        linkRow.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        linkRow.setTextColor(accent);
        linkRow.setText(target);
        linkRow.setSingleLine(true);
        linkRow.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(linkRow, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        card.setOnClickListener(v -> openAuthorLink());
        content.addView(card, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 24));
    }

    private void buildSimilarSection(Context context, LinearLayout content) {
        if (allPlugins == null || allPlugins.size() <= 1) return;

        List<PluginStoreActivity.StorePlugin> similarList = findSimilarPlugins(plugin, allPlugins);
        if (similarList.isEmpty()) return;

        TextView title = createSectionTitle(context, "Похожие плагины");
        content.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        HorizontalScrollView scroll = new HorizontalScrollView(context);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        scroll.addView(row, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        int accent = getAccentColor();

        for (PluginStoreActivity.StorePlugin other : similarList) {
            LinearLayout item = new LinearLayout(context);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(dp(4), dp(4), dp(4), dp(4));
            item.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
                    dp(16),
                    Color.TRANSPARENT,
                    Theme.multAlpha(accent, 0.12f)
            ));

            FrameLayout ic = new FrameLayout(context);
            GradientDrawable ibg = new GradientDrawable();
            ibg.setCornerRadius(dp(18));
            ibg.setColor(Theme.getColor(Theme.key_windowBackgroundGray));
            ic.setBackground(ibg);

            ImageView dIc = new ImageView(context);
            dIc.setImageResource(R.drawable.baseline_extension_24);
            dIc.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            dIc.setColorFilter(new PorterDuffColorFilter(accent, PorterDuff.Mode.SRC_IN));
            ic.addView(dIc, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

            BackupImageView oIconView = new BackupImageView(context);
            oIconView.setRoundRadius(dp(18));
            oIconView.setVisibility(View.GONE);
            ic.addView(oIconView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
            bindIcon(context, oIconView, dIc, other);

            item.addView(ic, LayoutHelper.createLinear(68, 68, Gravity.LEFT));

            TextView nView = new TextView(context);
            nView.setText(other.name != null ? other.name : other.id);
            nView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            nView.setMaxLines(2);
            nView.setEllipsize(TextUtils.TruncateAt.END);
            nView.setGravity(Gravity.LEFT);
            nView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            item.addView(nView, LayoutHelper.createLinear(72, LayoutHelper.WRAP_CONTENT, Gravity.LEFT, 0, 6, 0, 0));

            item.setOnClickListener(v -> presentFragment(new PluginDetailsActivity(other, parentActivity, allPlugins)));

            row.addView(item, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 0, 8, 0));
        }

        content.addView(scroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));
    }

    private List<PluginStoreActivity.StorePlugin> findSimilarPlugins(PluginStoreActivity.StorePlugin target, List<PluginStoreActivity.StorePlugin> pool) {
        if (pool == null || target == null) return Collections.emptyList();
        boolean showClosed = PluginStoreConfig.getInstance().isShowClosedSourceEnabled();

        List<Pair<PluginStoreActivity.StorePlugin, Integer>> scored = new ArrayList<>();
        Set<String> targetTags = new HashSet<>();
        if (target.tags != null) {
            for (String t : target.tags) {
                if (!TextUtils.isEmpty(t)) targetTags.add(t.toLowerCase(Locale.ROOT));
            }
        }
        Set<String> targetTokens = extractTokens(target.name, target.description);

        for (PluginStoreActivity.StorePlugin other : pool) {
            if (other == null || other == target) continue;
            if (!showClosed && !other.isOpenSource) continue;
            if (other.id != null && target.id != null && other.id.equalsIgnoreCase(target.id)) continue;

            int score = 0;
            if (other.tags != null) {
                for (String t : other.tags) {
                    if (t != null && targetTags.contains(t.toLowerCase(Locale.ROOT))) {
                        score += 20;
                    }
                }
            }
            if (!TextUtils.isEmpty(other.author) && !TextUtils.isEmpty(target.author)
                    && other.author.equalsIgnoreCase(target.author)) {
                score += 15;
            } else if (!TextUtils.isEmpty(other.sourceChannel) && !TextUtils.isEmpty(target.sourceChannel)
                    && other.sourceChannel.equalsIgnoreCase(target.sourceChannel)) {
                score += 12;
            }
            if (!TextUtils.isEmpty(other.format) && other.format.equalsIgnoreCase(target.format)) {
                score += 3;
            }
            Set<String> otherTokens = extractTokens(other.name, other.description);
            for (String tok : otherTokens) {
                if (targetTokens.contains(tok)) {
                    score += 6;
                }
            }
            if (score > 0) {
                scored.add(new Pair<>(other, score));
            }
        }

        Collections.sort(scored, (a, b) -> Integer.compare(b.second, a.second));
        List<PluginStoreActivity.StorePlugin> result = new ArrayList<>();
        for (int i = 0; i < Math.min(10, scored.size()); i++) {
            result.add(scored.get(i).first);
        }

        if (result.size() < 6 && pool.size() > 1) {
            for (PluginStoreActivity.StorePlugin other : pool) {
                if (other == null || other == target) continue;
                if (!showClosed && !other.isOpenSource) continue;
                if (other.id != null && target.id != null && other.id.equalsIgnoreCase(target.id)) continue;
                if (!result.contains(other)) {
                    result.add(other);
                    if (result.size() >= 8) break;
                }
            }
        }
        return result;
    }

    private static Set<String> extractTokens(String... texts) {
        Set<String> tokens = new HashSet<>();
        if (texts == null) return tokens;
        for (String text : texts) {
            if (TextUtils.isEmpty(text)) continue;
            String[] words = text.toLowerCase(Locale.ROOT).split("[^a-zA-Zа-яА-Я0-9_]+");
            for (String w : words) {
                if (w.length() <= 2) continue;
                if ("the".equals(w) || "and".equals(w) || "for".equals(w) || "with".equals(w)
                        || "plugin".equals(w) || "плагин".equals(w) || "для".equals(w) || "или".equals(w)
                        || "telegram".equals(w) || "extera".equals(w) || "from".equals(w) || "this".equals(w)) {
                    continue;
                }
                tokens.add(w);
            }
        }
        return tokens;
    }

    private TextView createSectionTitle(Context context, String title) {
        TextView tv = new TextView(context);
        tv.setText(title);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        return tv;
    }

    private void bindIcon(Context context, BackupImageView iconView, ImageView defaultIconView, PluginStoreActivity.StorePlugin target) {
        if (target == null) return;
        iconView.setTag(null);
        iconView.setColorFilter(null);
        iconView.setEmojiColorFilter(null);
        iconView.setAnimatedEmojiDrawable(null);
        iconView.setImageDrawable(null);

        boolean iconApplied = false;
        Context ctx = context != null ? context : ApplicationLoader.applicationContext;
        Drawable categoryFallback = PluginIcons.createCategoryFallbackDrawable(ctx, target.category, getAccentColor(), 18);
        defaultIconView.setImageDrawable(categoryFallback);

        if (!TextUtils.isEmpty(target.icon)) {
            iconApplied = PluginIcons.apply(iconView, target.icon, categoryFallback, () -> {
                iconView.setVisibility(View.VISIBLE);
                defaultIconView.setVisibility(View.GONE);
            });
            if (iconApplied) {
                iconView.setVisibility(View.VISIBLE);
                defaultIconView.setVisibility(View.GONE);
            }
        }

        if (!iconApplied && target.document != null && target.document.thumbs != null && !target.document.thumbs.isEmpty()) {
            TLRPC.PhotoSize thumbSize = FileLoader.getClosestPhotoSizeWithSize(target.document.thumbs, 120);
            if (thumbSize != null) {
                iconView.setImage(ImageLocation.getForDocument(thumbSize, target.document), "76_76", categoryFallback, target.document);
                iconView.setVisibility(View.VISIBLE);
                defaultIconView.setVisibility(View.GONE);
                iconApplied = true;
            }
        }

        if (!iconApplied && ctx != null) {
            String savedIcon = ctx.getSharedPreferences(PluginsConstants.PREFS_NAME, Context.MODE_PRIVATE)
                    .getString("plugin_icon_" + target.id, null);
            if (TextUtils.isEmpty(savedIcon)) {
                savedIcon = ctx.getSharedPreferences(PluginsConstants.PREFS_NAME, Context.MODE_PRIVATE)
                        .getString("plugin_icon_" + target.getNormalizedId(), null);
            }
            if (!TextUtils.isEmpty(savedIcon)) {
                target.icon = savedIcon;
                iconApplied = PluginIcons.apply(iconView, savedIcon, categoryFallback, () -> {
                    iconView.setVisibility(View.VISIBLE);
                    defaultIconView.setVisibility(View.GONE);
                });
                if (iconApplied) {
                    iconView.setVisibility(View.VISIBLE);
                    defaultIconView.setVisibility(View.GONE);
                }
            }
        }

        if (!iconApplied) {
            Plugin installed = target.findInstalledPlugin();
            if (installed != null) {
                if (!TextUtils.isEmpty(installed.icon)) {
                    target.icon = installed.icon;
                } else if (!TextUtils.isEmpty(installed.path)) {
                    File instFile = new File(installed.path);
                    if (instFile.exists()) {
                        String extracted = PluginIcons.extractIconFromFile(instFile);
                        if (!TextUtils.isEmpty(extracted)) {
                            target.icon = extracted;
                            installed.icon = extracted;
                        }
                    }
                }
                if (!TextUtils.isEmpty(target.icon)) {
                    iconApplied = PluginIcons.apply(iconView, target.icon, categoryFallback, () -> {
                        iconView.setVisibility(View.VISIBLE);
                        defaultIconView.setVisibility(View.GONE);
                    });
                    if (iconApplied) {
                        iconView.setVisibility(View.VISIBLE);
                        defaultIconView.setVisibility(View.GONE);
                    }
                }
            }
        }

        if (!iconApplied) {
            PluginStoreActivity.prefetchPluginIcon(UserConfig.selectedAccount, target, () -> {
                if (getContext() != null) {
                    bindIcon(getContext(), iconView, defaultIconView, target);
                }
            });
        }

        if (!iconApplied) {
            iconView.setVisibility(View.GONE);
            defaultIconView.setVisibility(View.VISIBLE);
        }
    }

    private void openAuthorLink() {
        if (plugin == null) return;
        String target = !TextUtils.isEmpty(plugin.channelPost) ? plugin.channelPost :
                (!TextUtils.isEmpty(plugin.sourceChannel) ? plugin.sourceChannel : plugin.author);
        if (!TextUtils.isEmpty(target)) {
            if (parentActivity != null) {
                parentActivity.openTelegramLinkSafely(target.trim(), plugin, false);
                return;
            }
            String clean = target.trim();
            Activity act = getParentActivity();
            if (act != null) {
                if (clean.startsWith("http://") || clean.startsWith("https://")) {
                    Browser.openUrl(act, clean);
                } else if (clean.startsWith("@")) {
                    Browser.openUrl(act, "https://t.me/" + clean.substring(1));
                } else {
                    Browser.openUrl(act, "https://t.me/" + clean);
                }
            }
        }
    }

    private void openManualDownload() {
        Context context = getParentActivity();
        if (context == null || plugin == null) return;
        List<PluginStoreActivity.StorePlugin> versions = parentActivity != null ?
                parentActivity.getPluginVersions(plugin) : new ArrayList<>();
        if (versions.isEmpty()) {
            versions.add(plugin);
        }
        new PluginDetailsBottomSheet.VersionPickerBottomSheet(context, plugin, versions, parentActivity, null).show();
    }
}
