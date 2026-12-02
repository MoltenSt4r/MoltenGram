package app.exteraless.plugins.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.CheckBox2;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.LinkSpanDrawable;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import app.exteraless.ai.AiController;
import app.exteraless.ai.ui.AiSettingsActivity;
import app.exteraless.plugins.Plugin;
import app.exteraless.plugins.PluginCapabilityScan;
import app.exteraless.plugins.PluginPermissions;
import app.exteraless.plugins.PluginsController;
import app.exteraless.plugins.ui.components.PluginAiReview;
import app.exteraless.plugins.ui.components.PluginFileViewer;
import app.exteraless.plugins.ui.components.RequiredPluginCell;
import app.exteraless.plugins.ui.components.RequiredPluginInfo;

/**
 * Лист установки плагина.
 *
 * Раньше здесь был системный AlertDialog со списком галочек: он не показывал ни
 * иконки, ни описания, а на длинном списке разрешений упирался в собственную
 * высоту. exteraGram ({@code plugins/ui/components/InstallPluginBottomSheet}) на
 * этом месте показывает карточку — иконка, имя, версия и автор, описание, — и
 * ставит рядом с кнопкой отдельную галочку «включить после установки».
 *
 * Наше отличие от exteraGram одно и намеренное: в списке под описанием стоят
 * разрешения, которые нашёл статический разбор, и у каждого своя раскрывашка с
 * именами из исходника. exteraGram вместо этого показывает бейдж «источник
 * неизвестен»; бейдж говорит о канале, а не о плагине, и ничего не решает.
 */
public class PluginInstallBottomSheet extends com.exteragram.messenger.plugins.ui.components.InstallPluginBottomSheet {

    public interface Delegate {
        /**
         * @param granted           отмеченные разрешения
         * @param enableAfterInstall включать ли плагин сразу после установки
         */
        void onInstall(List<String> granted, boolean enableAfterInstall);
    }

    private final List<PluginPermissionCell> cells = new ArrayList<>();
    private boolean enableAfterInstall = true;
    private final com.exteragram.messenger.plugins.ui.components.InstallPluginBottomSheet.PluginInstallParams params;
    private final Plugin plugin;
    private final ButtonWithCounterView button;
    private final LinearLayout headerView;
    private final LinearLayout bottomContainer;
    private final Delegate delegate;
    private ImageView openIn;

    public PluginInstallBottomSheet(Activity activity, File file,
                                    com.exteragram.messenger.plugins.ui.components.InstallPluginBottomSheet.PluginInstallParams params,
                                    Plugin plugin,
                                    Map<String, List<String>> capabilities, Delegate delegate) {
        super(activity, false);
        this.delegate = delegate;
        this.params = params;
        this.plugin = plugin;
        setApplyBottomPadding(false);
        setApplyTopPadding(false);

        final Context context = activity;
        final List<String> permissions = PluginCapabilityScan.ordered(capabilities);
        final boolean obfuscated = PluginCapabilityScan.isObfuscated(capabilities);

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);

        headerView = new LinearLayout(context);
        headerView.setOrientation(LinearLayout.VERTICAL);
        content.addView(headerView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        headerView.addView(createIcon(context, plugin, file),
                LayoutHelper.createLinear(72, 72, Gravity.CENTER_HORIZONTAL, 0, 22, 0, 0));

        TextView name = new TextView(context);
        name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        name.setTypeface(AndroidUtilities.bold());
        name.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        name.setGravity(Gravity.CENTER);
        name.setText(plugin != null ? plugin.getDisplayName() : file.getName());
        headerView.addView(name, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT, 40, 14, 40, 0));

        LinkSpanDrawable.LinksTextView subtitle = new LinkSpanDrawable.LinksTextView(context);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        subtitle.setTextColor(Theme.getColor(Theme.key_dialogTextGray2));
        subtitle.setLinkTextColor(Theme.getColor(Theme.key_dialogTextLink));
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setText(com.exteragram.messenger.utils.text.LocaleUtils.formatWithUsernames(buildSubtitle(plugin),
                org.telegram.ui.LaunchActivity.getSafeLastFragment(), this::dismiss));
        headerView.addView(subtitle, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT, 21, 4, 21, 0));

        if (params != null && params.getTrusted()) {
            headerView.addView(createTrustedBadge(context), LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT,
                    LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 12, 0, 0));
        }

        // Aurora Store style stats chips row
        LinearLayout chipsRow = new LinearLayout(context);
        chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        chipsRow.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView chip1 = new TextView(context);
        chip1.setText(getString(R.string.PluginsStoreOpenSource));
        chip1.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
        chip1.setTypeface(AndroidUtilities.bold());
        chip1.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        GradientDrawable cBg1 = new GradientDrawable();
        cBg1.setCornerRadius(AndroidUtilities.dp(12));
        cBg1.setColor(Theme.getColor(Theme.key_windowBackgroundGray));
        chip1.setBackground(cBg1);
        chip1.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(5), AndroidUtilities.dp(10), AndroidUtilities.dp(5));
        chipsRow.addView(chip1, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 0, 6, 0));

        if (file != null && file.exists()) {
            TextView chip2 = new TextView(context);
            chip2.setText(AndroidUtilities.formatFileSize(file.length()));
            chip2.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
            chip2.setTypeface(AndroidUtilities.bold());
            chip2.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
            GradientDrawable cBg2 = new GradientDrawable();
            cBg2.setCornerRadius(AndroidUtilities.dp(12));
            cBg2.setColor(Theme.getColor(Theme.key_windowBackgroundGray));
            chip2.setBackground(cBg2);
            chip2.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(5), AndroidUtilities.dp(10), AndroidUtilities.dp(5));
            chipsRow.addView(chip2, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 0, 6, 0));
        }

        TextView chip3 = new TextView(context);
        String ext = file != null && file.getName().endsWith(".py") ? ".py" : (file != null && file.getName().endsWith(".eaf") ? ".eaf" : ".plugin");
        chip3.setText(ext);
        chip3.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
        chip3.setTypeface(AndroidUtilities.bold());
        chip3.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        GradientDrawable cBg3 = new GradientDrawable();
        cBg3.setCornerRadius(AndroidUtilities.dp(12));
        cBg3.setColor(Theme.getColor(Theme.key_windowBackgroundGray));
        chip3.setBackground(cBg3);
        chip3.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(5), AndroidUtilities.dp(10), AndroidUtilities.dp(5));
        chipsRow.addView(chip3, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        headerView.addView(chipsRow, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 10, 0, 0));

        if (plugin != null && !TextUtils.isEmpty(plugin.description)) {
            LinkSpanDrawable.LinksTextView description =
                    new LinkSpanDrawable.LinksTextView(context);
            description.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            description.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
            description.setGravity(Gravity.CENTER);
            description.setText(com.exteragram.messenger.utils.text.LocaleUtils
                    .fullyFormatText(plugin.description));
            content.addView(description, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                    LayoutHelper.WRAP_CONTENT, 21, 18, 21, 0));
        }

        if (plugin != null && plugin.requires != null && !plugin.requires.isEmpty()) {
            TextView requiredSection = new TextView(context);
            requiredSection.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            requiredSection.setTypeface(AndroidUtilities.bold());
            requiredSection.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
            requiredSection.setText(getString(R.string.PluginRequired));
            content.addView(requiredSection, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                    LayoutHelper.WRAP_CONTENT, 21, 18, 21, 6));

            LinearLayout requiredGroup = new LinearLayout(context);
            requiredGroup.setOrientation(LinearLayout.VERTICAL);
            requiredGroup.setBackground(Theme.createRoundRectDrawable(AndroidUtilities.dp(16),
                    Theme.getColor(Theme.key_windowBackgroundGray)));
            requiredGroup.setClipToOutline(true);
            int index = 0;
            final int count = plugin.requires.size();
            for (Map.Entry<String, String[]> entry : plugin.requires.entrySet()) {
                final String[] meta = entry.getValue();
                final RequiredPluginInfo info = new RequiredPluginInfo(entry.getKey());
                info.requiredVersion = meta != null && meta.length > 0 ? meta[0] : null;
                info.downloadUrl = meta != null && meta.length > 1 ? meta[1] : null;
                final RequiredPluginCell cell = new RequiredPluginCell(context, resourcesProvider);
                cell.setNeedDivider(++index < count);
                refreshInfo(info, cell);
                requiredGroup.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            }
            content.addView(requiredGroup, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                    LayoutHelper.WRAP_CONTENT, 16, 0, 16, 0));
        }

        TextView note = new TextView(context);
        note.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        note.setTextColor(Theme.getColor(Theme.key_dialogTextGray2));
        note.setText(getString(plugin == null || TextUtils.isEmpty(plugin.id)
                ? R.string.PluginsInstallUnknownConfirm
                : obfuscated
                    ? R.string.PluginsInstallObfuscatedChoice
                    : permissions.isEmpty()
                        ? R.string.PluginsInstallNothingFound
                        : R.string.PluginsInstallScanned));
        content.addView(note, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT, 21, 20, 21, permissions.isEmpty() ? 0 : 6));

        if (obfuscated) {
            content.addView(createObfuscationWarning(context,
                            PluginCapabilityScan.obfuscationEvidence(capabilities)),
                    LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                            LayoutHelper.WRAP_CONTENT, 21, 12, 21, permissions.isEmpty() ? 0 : 6));
        }

        for (int i = 0; i < permissions.size(); i++) {
            final String permission = permissions.get(i);
            PluginPermissionCell cell = new PluginPermissionCell(context,
                    PluginPermissionCell.TYPE_CHECKBOX);
            cell.set(permission,
                    PluginPermissionsActivity.shortTitleOf(permission),
                    PluginPermissionsActivity.infoOf(permission),
                    PluginCapabilityScan.evidenceOf(capabilities, permission),
                    i < permissions.size() - 1);
            cell.setChecked(!obfuscated, false);
            cell.setOnToggle(() -> cell.setChecked(!cell.isChecked(), true));
            cells.add(cell);
            content.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                    LayoutHelper.WRAP_CONTENT));
        }

        button = new ButtonWithCounterView(context, true, null);
        final boolean update = plugin != null && !TextUtils.isEmpty(plugin.id)
                && app.exteraless.plugins.PluginsController.getInstance().getPlugin(plugin.id) != null;
        button.setText(getString(update ? R.string.PluginsUpdateAction : R.string.PluginsInstallAction), false);
        button.setOnClickListener(v -> performInstall());
        bottomContainer = new LinearLayout(context);
        bottomContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(bottomContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        bottomContainer.addView(button, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48,
                16, permissions.isEmpty() ? 20 : 14, 16, 10));

        bottomContainer.addView(createEnableAfterInstall(context),
                LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT,
                        Gravity.CENTER_HORIZONTAL, 0, 0, 0, 16));

        if (PluginAiReview.canReview(file)) {
            bottomContainer.addView(createAiReview(context, file, plugin, capabilities),
                    LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT,
                            LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 16));
        }

        ScrollView scroll = new ScrollView(context);
        scroll.addView(content);

        FrameLayout root = new FrameLayout(context);
        root.addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT));
        if (PluginFileViewer.canOpen(file)) {
            openIn = createSourceButton(context, file, plugin);
            root.addView(openIn, LayoutHelper.createFrame(40, 40, Gravity.RIGHT | Gravity.TOP, 0, 10, 10, 0));
        }
        setCustomView(root);
        applyButtonState();
    }

    private void refreshInfo(RequiredPluginInfo info, RequiredPluginCell cell) {
        final Plugin dep = PluginsController.getInstance().getPlugin(info.id);
        if (dep == null) {
            info.state = RequiredPluginInfo.STATE_MISSING;
            info.name = null;
            info.currentVersion = null;
        } else {
            info.name = dep.getDisplayName();
            info.currentVersion = dep.version;
            if (!dep.enabled) {
                info.state = RequiredPluginInfo.STATE_DISABLED;
            } else if (info.requiredVersion != null
                    && !PluginsController.checkVersionConstraint(">=" + info.requiredVersion, dep.version)) {
                info.state = RequiredPluginInfo.STATE_OUTDATED;
            } else {
                info.state = RequiredPluginInfo.STATE_SATISFIED;
            }
        }
        cell.set(info, i -> onRequiredAction(i, cell));
    }

    private void onRequiredAction(RequiredPluginInfo info, RequiredPluginCell cell) {
        if (info.state == RequiredPluginInfo.STATE_DISABLED) {
            cell.setLoading(true);
            PluginsController.getInstance().setPluginEnabled(info.id, true, err -> {
                cell.setLoading(false);
                refreshInfo(info, cell);
            });
        } else if ((info.state == RequiredPluginInfo.STATE_MISSING || info.state == RequiredPluginInfo.STATE_OUTDATED)
                && !TextUtils.isEmpty(info.downloadUrl)) {
            Browser.openUrl(getContext(), info.downloadUrl);
        }
    }

    private android.view.View createAiReview(Context context, File file, Plugin plugin,
                                             Map<String, List<String>> capabilities) {
        TextView view = new TextView(context);
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        view.setTypeface(AndroidUtilities.bold());
        view.setTextColor(Theme.getColor(Theme.key_dialogTextBlue));
        view.setGravity(Gravity.CENTER);
        view.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(7),
                AndroidUtilities.dp(14), AndroidUtilities.dp(7));
        view.setBackground(Theme.createRoundRectDrawable(AndroidUtilities.dp(14),
                Theme.multAlpha(Theme.getColor(Theme.key_dialogTextBlue), 0.10f)));
        view.setText("\u2726  " + getString(R.string.PluginsAiReview));
        view.setOnClickListener(v -> {
            if (!AiController.canUseAI() && !PluginAiReview.isCached(file)) {
                BulletinFactory.of(container, resourcesProvider).createSimpleBulletin(
                        R.raw.chats_infotip, getString(R.string.OEAiNotConfigured),
                        getString(R.string.Settings), this::openAiSettings).show();
                return;
            }
            PluginAiReview.review(context, resourcesProvider, file, plugin, capabilities);
        });
        return view;
    }

    private void openAiSettings() {
        dismiss();
        BaseFragment fragment = LaunchActivity.getLastFragment();
        if (fragment != null) {
            fragment.presentFragment(new AiSettingsActivity());
        }
    }

    private android.view.View createTrustedBadge(Context context) {
        final int color = Theme.getColor(Theme.key_windowBackgroundWhiteGreenText);
        LinearLayout badge = new LinearLayout(context);
        badge.setOrientation(LinearLayout.HORIZONTAL);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Theme.createRoundRectDrawable(AndroidUtilities.dp(20), AndroidUtilities.dp(20),
                androidx.core.graphics.ColorUtils.compositeColors(AndroidUtilities.multiplyAlphaComponent(color, 0.1f),
                        Theme.getColor(Theme.key_windowBackgroundWhite))));
        badge.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(6), AndroidUtilities.dp(16), AndroidUtilities.dp(6));
        ImageView icon = new ImageView(context);
        icon.setImageResource(R.drawable.trusted_mini);
        icon.setColorFilter(new android.graphics.PorterDuffColorFilter(color, android.graphics.PorterDuff.Mode.SRC_IN));
        badge.addView(icon, LayoutHelper.createLinear(14, 14, Gravity.CENTER_VERTICAL, 0, 0, 6, 0));
        TextView text = new TextView(context);
        text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        text.setTextColor(color);
        text.setText(getString(R.string.PluginsSourceTrusted));
        badge.addView(text);
        return badge;
    }

    private ImageView createSourceButton(Context context, File file, Plugin plugin) {
        ImageView button = new ImageView(context);
        button.setScaleType(ImageView.ScaleType.CENTER);
        button.setImageResource(R.drawable.msg_view_file);
        button.setColorFilter(new PorterDuffColorFilter(
                Theme.getColor(Theme.key_dialogTextGray2), PorterDuff.Mode.SRC_IN));
        button.setBackground(Theme.createSelectorDrawable(
                Theme.getColor(Theme.key_listSelector), 1));
        button.setContentDescription(getString(R.string.PluginsViewSource));
        button.setOnClickListener(v -> {
            BaseFragment fragment = LaunchActivity.getLastFragment();
            if (fragment != null) {
                PluginFileViewer.open(fragment, file, plugin == null ? null : plugin.name);
            }
        });
        return button;
    }

    /**
     * Предупреждение о нечитаемом коде.
     *
     * Стоит отдельным блоком, а не строкой в списке разрешений: разбор выше
     * перечисляет то, что нашлось, а здесь речь о том, что искать бесполезно.
     */
    public static android.view.View createObfuscationWarning(Context context, List<String> evidence) {
        return createWarningBox(context, getString(R.string.PluginsObfuscated),
                getString(R.string.PluginsObfuscatedInfo),
                evidence == null || evidence.isEmpty() ? null
                        : LocaleController.formatString(R.string.PluginsObfuscatedEvidence,
                                TextUtils.join(", ", evidence)));
    }

    public static android.view.View createWarningBox(Context context, CharSequence titleText,
                                                     CharSequence infoText, CharSequence footText) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10),
                AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        box.setBackground(Theme.createRoundRectDrawable(AndroidUtilities.dp(10),
                ColorUtils.setAlphaComponent(Theme.getColor(Theme.key_text_RedBold), 30)));

        TextView title = new TextView(context);
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        title.setTypeface(AndroidUtilities.bold());
        title.setTextColor(Theme.getColor(Theme.key_text_RedBold));
        title.setText(titleText);
        box.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT));

        TextView info = new TextView(context);
        info.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        info.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        info.setText(infoText);
        box.addView(info, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT, 0, 4, 0, 0));

        if (!TextUtils.isEmpty(footText)) {
            TextView signs = new TextView(context);
            signs.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            signs.setTextColor(Theme.getColor(Theme.key_dialogTextGray2));
            signs.setText(footText);
            box.addView(signs, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                    LayoutHelper.WRAP_CONTENT, 0, 4, 0, 0));
        }
        return box;
    }

    /**
     * Иконка: стикер из набора плагина, если он его указал, иначе наш значок.
     *
     * Загрузка идёт сетевым запросом за набором стикеров, поэтому картинка
     * появляется позже остального листа — это нормально и лучше, чем держать
     * лист закрытым до её приезда.
     */
    private static android.view.View createIcon(Context context, Plugin plugin, File file) {
        FrameLayout frame = new FrameLayout(context);
        org.telegram.ui.Components.BackupImageView image =
                new org.telegram.ui.Components.BackupImageView(context);
        image.setRoundRadius(AndroidUtilities.dp(16));
        ImageView fallback = new ImageView(context);
        fallback.setScaleType(ImageView.ScaleType.FIT_CENTER);
        fallback.setImageResource(R.drawable.msg_plugins);
        fallback.setColorFilter(new PorterDuffColorFilter(
                Theme.getColor(Theme.key_windowBackgroundWhiteBlueIcon), PorterDuff.Mode.SRC_IN));
        frame.addView(fallback, LayoutHelper.createFrame(56, 56, Gravity.CENTER));
        frame.addView(image, LayoutHelper.createFrame(72, 72, Gravity.CENTER));

        String iconToApply = plugin != null ? plugin.icon : null;
        if (file != null && file.exists()) {
            if (TextUtils.isEmpty(iconToApply) || (!iconToApply.startsWith("/") && !iconToApply.startsWith("http") && !iconToApply.startsWith("emoji/"))) {
                String extracted = PluginIcons.extractIconFromFile(file, iconToApply);
                if (!TextUtils.isEmpty(extracted)) {
                    iconToApply = extracted;
                    if (plugin != null) {
                        plugin.icon = extracted;
                    }
                }
            }
        }

        final boolean[] loaded = { false };
        boolean applied = PluginIcons.apply(image, iconToApply, () -> {
            loaded[0] = true;
            image.setVisibility(android.view.View.VISIBLE);
            fallback.setVisibility(android.view.View.GONE);
        });
        if (applied && loaded[0]) {
            image.setVisibility(android.view.View.VISIBLE);
            fallback.setVisibility(android.view.View.GONE);
        } else {
            image.setVisibility(android.view.View.GONE);
            fallback.setVisibility(android.view.View.VISIBLE);
        }
        return frame;
    }

    private static CharSequence buildSubtitle(Plugin plugin) {
        if (plugin == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(LocaleController.formatString(R.string.PluginsInstallVersion,
                plugin.version != null ? plugin.version : "1.0"));
        if (!TextUtils.isEmpty(plugin.author)) {
            sb.append(" • ").append(plugin.author);
        }
        return sb;
    }

    private android.view.View createEnableAfterInstall(Context context) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        CheckBox2 checkBox = new CheckBox2(context, 21);
        checkBox.setColor(Theme.key_checkbox, Theme.key_checkboxDisabled, Theme.key_checkboxCheck);
        checkBox.setDrawUnchecked(true);
        checkBox.setDrawBackgroundAsArc(10);
        checkBox.setChecked(enableAfterInstall, false);
        row.addView(checkBox, LayoutHelper.createLinear(21, 21, Gravity.CENTER_VERTICAL, 0, 0, 8, 0));

        TextView text = new TextView(context);
        text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        text.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        text.setText(getString(R.string.PluginsEnableAfterInstallation));
        row.addView(text, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT,
                LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));

        row.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(6),
                AndroidUtilities.dp(10), AndroidUtilities.dp(6));
        row.setBackground(Theme.createSelectorDrawable(Theme.getColor(Theme.key_listSelector), 2));
        row.setOnClickListener(v -> {
            enableAfterInstall = !enableAfterInstall;
            checkBox.setChecked(enableAfterInstall, true);
        });
        return row;
    }

    @Override
    protected void performInstall() {
        dismiss();
        if (delegate != null) {
            delegate.onInstall(checkedPermissions(), enableAfterInstall);
        }
    }

    private List<String> checkedPermissions() {
        List<String> granted = new ArrayList<>();
        for (PluginPermissionCell cell : cells) {
            if (cell.isChecked() && cell.getPermission() != null) {
                granted.add(cell.getPermission());
            }
        }
        return granted;
    }
}
