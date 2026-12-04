package app.exteraless.settings;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextCheckCell2;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.RecyclerListView;

import app.exteraless.appearance.AppearanceConfig;
import app.exteraless.chats.ChatsConfig;
import tw.nekomimi.nekogram.NekoConfig;
import tw.nekomimi.nekogram.config.ConfigItem;
import tw.nekomimi.nekogram.helpers.AppRestartHelper;
import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;
import xyz.nextalone.nagram.NaConfig;

/**
 * Dedicated "Hide Elements" settings screen matching exteraless IA:
 * Chat List, In Chats, and AI & Premium hiding controls.
 */
public class OpenExteraHideElementsActivity extends BaseNekoSettingsActivity {

    private static final int TYPE_EXPANDABLE_SWITCH = 200;
    private static final int TYPE_ROUND_CHECK = 201;

    private static final int HIDE_AI_COUNT = 3;
    private static final int HIDE_SETTINGS_COUNT = 3;

    // Chat List
    private int chatListHeaderRow;
    private int hideActionBarStatusRow;
    private int hideStoriesRow;
    private int hideFloatingButtonRow;
    private int hideSearchBarRow;
    private int hideAllChatsRow;
    private int hideMuteIconRow;
    private int chatListDividerRow;

    // In Chats
    private int inChatsHeaderRow;
    private int hideSendAsPeerRow;
    private int hideShareButtonRow;
    private int hideGiftButtonRow;
    private int hideSearchButtonRow;
    private int hideCallButtonRow;
    private int hideMoneyButtonRow;
    private int hideReactionsGroupRow;
    private int hideReactionsChannelsRow;
    private int hideReactionsGroupsRow;
    private int hideReactionsPrivateRow;
    private boolean hideReactionsExpanded;
    private int hideCameraTileRow;
    private int disableTrendingRow;
    private int disableGreetingRow;
    private int hideFloatingDateRow;
    private int hidePinnedByDefaultRow;
    private int inChatsDividerRow;

    // AI & Premium
    private int aiPremiumHeaderRow;
    private int hideAiGroupRow;
    private int hideAiEditorRow;
    private int hideAiSummaryRow;
    private int hideAiIvRow;
    private boolean hideAiExpanded;

    private int premiumElementsGroupRow;
    private int premiumEmojiStatusRow;
    private int premiumEmojiInRepliesRow;
    private int premiumColorsInRepliesRow;
    private int premiumWallpapersRow;
    private int premiumVideoAvatarsRow;
    private int premiumStarReactionsRow;
    private int premiumStickerEffectsRow;
    private int premiumBoostsRow;
    private boolean premiumElementsExpanded;

    private int hideSettingsGroupRow;
    private int hideAccountsSectionRow;
    private int hidePremiumSectionRow;
    private int hideHelpSectionRow;
    private boolean hideSettingsExpanded;
    private int aiPremiumDividerRow;

    @Override
    public boolean onFragmentCreate() {
        AppearanceConfig.init();
        ChatsConfig.init();
        return super.onFragmentCreate();
    }

    @Override
    protected java.util.List<CollapsibleGroup> collapsibleGroups() {
        return java.util.Arrays.asList(
                new CollapsibleGroup(() -> hideReactionsExpanded, expanded -> hideReactionsExpanded = expanded),
                new CollapsibleGroup(() -> hideAiExpanded, expanded -> hideAiExpanded = expanded),
                new CollapsibleGroup(() -> premiumElementsExpanded, expanded -> premiumElementsExpanded = expanded),
                new CollapsibleGroup(() -> hideSettingsExpanded, expanded -> hideSettingsExpanded = expanded));
    }

    @Override
    protected void updateRows() {
        super.updateRows();

        // 1. Chat List
        chatListHeaderRow = addRow("chatListHeader");
        hideActionBarStatusRow = getUserConfig().isPremium() ? addRow("hideActionBarStatus") : -1;
        hideStoriesRow = addRow("hideStories", "HideStoriesFromHeader", "DisableStories");
        hideFloatingButtonRow = addRow("hideFloatingButton");
        hideSearchBarRow = addRow("hideSearchBar");
        hideAllChatsRow = addRow("hideAllChats");
        hideMuteIconRow = addRow("hideMuteIcon");
        chatListDividerRow = addRow();

        // 2. In Chats
        inChatsHeaderRow = addRow("inChatsHeader");
        hideSendAsPeerRow = addRow("hideSendAsPeer");
        hideShareButtonRow = addRow("hideShareButton");
        hideGiftButtonRow = addRow("hideGiftButton");
        hideSearchButtonRow = addRow("hideSearchButton");
        hideCallButtonRow = addRow("hideCallButton");
        hideMoneyButtonRow = addRow("hideMoneyButton");
        hideReactionsGroupRow = addRow("hideReactions");
        if (hideReactionsExpanded) {
            hideReactionsChannelsRow = addRow();
            hideReactionsGroupsRow = addRow();
            hideReactionsPrivateRow = addRow();
        } else {
            hideReactionsChannelsRow = hideReactionsGroupsRow = hideReactionsPrivateRow = -1;
        }
        hideCameraTileRow = addRow("hideCameraTile");
        disableTrendingRow = addRow("disableTrending", "DisableTrending");
        disableGreetingRow = addRow("disableGreeting");
        hideFloatingDateRow = addRow("hideFloatingDate");
        hidePinnedByDefaultRow = addRow("hidePinnedByDefault");
        inChatsDividerRow = addRow();

        // 3. AI and Premium
        aiPremiumHeaderRow = addRow("aiPremiumHeader");
        hideAiGroupRow = addRow("hideAi");
        if (hideAiExpanded) {
            hideAiEditorRow = addRow("hideAiEditor");
            hideAiSummaryRow = addRow("hideAiSummary");
            hideAiIvRow = addRow("hideAiIv");
        } else {
            hideAiEditorRow = hideAiSummaryRow = hideAiIvRow = -1;
        }
        premiumElementsGroupRow = addRow("premiumElements", "PremiumElements");
        if (premiumElementsExpanded) {
            premiumEmojiStatusRow = addRow();
            premiumEmojiInRepliesRow = addRow();
            premiumColorsInRepliesRow = addRow();
            premiumWallpapersRow = addRow();
            premiumVideoAvatarsRow = addRow();
            premiumStarReactionsRow = addRow();
            premiumStickerEffectsRow = addRow();
            premiumBoostsRow = addRow();
        } else {
            premiumEmojiStatusRow = premiumEmojiInRepliesRow = premiumColorsInRepliesRow
                    = premiumWallpapersRow = premiumVideoAvatarsRow = premiumStarReactionsRow
                    = premiumStickerEffectsRow = premiumBoostsRow = -1;
        }
        hideSettingsGroupRow = addRow("hideSettingsSections", "HidePremiumSection", "HideHelpSection", "hideAccountsSection");
        if (hideSettingsExpanded) {
            hideAccountsSectionRow = addRow("hideAccountsSection", "OEAppearanceHideSettingsAccounts");
            hidePremiumSectionRow = addRow("hidePremiumSection", "HidePremiumSection");
            hideHelpSectionRow = addRow("hideHelpSection", "HideHelpSection");
        } else {
            hideAccountsSectionRow = hidePremiumSectionRow = hideHelpSectionRow = -1;
        }
        aiPremiumDividerRow = addRow();
    }

    @Override
    protected String getActionBarTitle() {
        return getString(R.string.OEAppearanceHiding);
    }

    @Override
    public int getSearchGuid() {
        return 24000;
    }

    @Override
    public int getSearchIcon() {
        return R.drawable.msg_archive_hide;
    }

    @Override
    public String getSearchPrefix() {
        return "OEHiding";
    }

    @Override
    protected String getKey() {
        return "exteraless_hiding";
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new ListAdapter(context);
    }

    @Override
    protected void onItemClick(View view, int position, float x, float y) {
        if (position == hideStoriesRow) {
            showStoriesSelector(position);
            return;
        } else if (position == hideReactionsGroupRow) {
            hideReactionsExpanded = !hideReactionsExpanded;
            rebuildRowsAndNotify();
            return;
        } else if (position == hideAiGroupRow) {
            hideAiExpanded = !hideAiExpanded;
            rebuildRowsAndNotify();
            return;
        } else if (position == premiumElementsGroupRow) {
            premiumElementsExpanded = !premiumElementsExpanded;
            rebuildRowsAndNotify();
            return;
        } else if (position == hideSettingsGroupRow) {
            hideSettingsExpanded = !hideSettingsExpanded;
            rebuildRowsAndNotify();
            return;
        } else if (position == hideAccountsSectionRow) {
            boolean next = !AppearanceConfig.hideSettingsAccounts();
            AppearanceConfig.hideSettingsAccounts.setConfigBool(next);
            if (view instanceof CheckBoxCell) {
                ((CheckBoxCell) view).setChecked(next, true);
            }
            if (listAdapter != null && hideSettingsGroupRow >= 0) {
                listAdapter.notifyItemChanged(hideSettingsGroupRow);
            }
            rebuildAll();
            return;
        } else if (position == hidePremiumSectionRow) {
            toggleHideSettingsSection(view, NaConfig.INSTANCE.getHidePremiumSection());
            return;
        } else if (position == hideHelpSectionRow) {
            toggleHideSettingsSection(view, NaConfig.INSTANCE.getHideHelpSection());
            return;
        } else if (position == hideAiEditorRow) {
            toggleHideAi(view, AppearanceConfig.hideAiEditor);
            return;
        } else if (position == hideAiSummaryRow) {
            toggleHideAi(view, AppearanceConfig.hideMessageSummary);
            return;
        } else if (position == hideAiIvRow) {
            toggleHideAi(view, AppearanceConfig.hideIvSummary);
            return;
        } else if (position == hideReactionsChannelsRow || position == hideReactionsGroupsRow
                || position == hideReactionsPrivateRow) {
            ConfigItem item = configForRow(position);
            if (item != null) {
                boolean next = item.toggleConfigBool();
                if (view instanceof CheckBoxCell) {
                    ((CheckBoxCell) view).setChecked(next, true);
                }
                if (listAdapter != null && hideReactionsGroupRow >= 0) {
                    listAdapter.notifyItemChanged(hideReactionsGroupRow);
                }
                rebuildAll();
            }
            return;
        } else if (isPremiumElementChild(position)) {
            ConfigItem item = configForRow(position);
            if (item != null) {
                boolean next = item.toggleConfigBool();
                if (view instanceof CheckBoxCell) {
                    ((CheckBoxCell) view).setChecked(next, true);
                }
                if (listAdapter != null && premiumElementsGroupRow >= 0) {
                    listAdapter.notifyItemChanged(premiumElementsGroupRow);
                }
                rebuildAll();
            }
            return;
        }

        ConfigItem item = configForRow(position);
        if (item == null) {
            return;
        }
        boolean value = item.toggleConfigBool();
        if (view instanceof TextCheckCell) {
            ((TextCheckCell) view).setChecked(value);
        }
        if (position == hideAllChatsRow) {
            getNotificationCenter().postNotificationName(NotificationCenter.dialogFiltersUpdated);
            getNotificationCenter().postNotificationName(NotificationCenter.mainUserInfoChanged);
            rebuildAll();
        } else if (position == hideActionBarStatusRow || position == hideFloatingButtonRow
                || position == hideSearchBarRow || position == hideMuteIconRow
                || position == hideShareButtonRow || position == hideGiftButtonRow
                || position == hideSearchButtonRow || position == hideCallButtonRow
                || position == hideMoneyButtonRow || position == hideFloatingDateRow
                || position == hidePinnedByDefaultRow) {
            rebuildAll();
        }
    }

    private boolean isPremiumElementChild(int position) {
        return position == premiumEmojiStatusRow || position == premiumEmojiInRepliesRow
                || position == premiumColorsInRepliesRow || position == premiumWallpapersRow
                || position == premiumVideoAvatarsRow || position == premiumStarReactionsRow
                || position == premiumStickerEffectsRow || position == premiumBoostsRow;
    }

    private ConfigItem configForRow(int position) {
        if (position == hideActionBarStatusRow) return AppearanceConfig.hideActionBarStatus;
        if (position == hideFloatingButtonRow) return NaConfig.INSTANCE.getDisableDialogsFloatingButton();
        if (position == hideSearchBarRow) return NaConfig.INSTANCE.getHideDialogsSearchField();
        if (position == hideAllChatsRow) return NekoConfig.hideAllTab;
        if (position == hideMuteIconRow) return AppearanceConfig.hideMuteIcon;
        if (position == hideSendAsPeerRow) return NekoConfig.hideSendAsChannel;
        if (position == hideShareButtonRow) return NaConfig.INSTANCE.getHideShareButtonInChannel();
        if (position == hideGiftButtonRow) return NaConfig.INSTANCE.getHideGiftButtonInChannel();
        if (position == hideSearchButtonRow) return ChatsConfig.hideChannelSearchButton;
        if (position == hideCallButtonRow) return ChatsConfig.hideCallButton;
        if (position == hideMoneyButtonRow) return ChatsConfig.hideMoneyButton;
        if (position == hideCameraTileRow) return ChatsConfig.hideCameraTile;
        if (position == disableTrendingRow) return NekoConfig.disableTrending;
        if (position == disableGreetingRow) return NekoConfig.dontSendGreetingSticker;
        if (position == hideFloatingDateRow) return AppearanceConfig.hideFloatingDate;
        if (position == hidePinnedByDefaultRow) return AppearanceConfig.hidePinnedByDefault;
        if (position == hideReactionsChannelsRow) return ChatsConfig.hideReactionsInChannels;
        if (position == hideReactionsGroupsRow) return ChatsConfig.hideReactionsInGroups;
        if (position == hideReactionsPrivateRow) return ChatsConfig.hideReactionsInPrivate;
        if (position == premiumEmojiStatusRow) return NaConfig.INSTANCE.getPremiumItemEmojiStatus();
        if (position == premiumEmojiInRepliesRow) return NaConfig.INSTANCE.getPremiumItemEmojiInReplies();
        if (position == premiumColorsInRepliesRow) return NaConfig.INSTANCE.getPremiumItemCustomColorInReplies();
        if (position == premiumWallpapersRow) return NaConfig.INSTANCE.getPremiumItemCustomWallpaper();
        if (position == premiumVideoAvatarsRow) return NaConfig.INSTANCE.getPremiumItemVideoAvatar();
        if (position == premiumStarReactionsRow) return NaConfig.INSTANCE.getPremiumItemStarInReactions();
        if (position == premiumStickerEffectsRow) return NaConfig.INSTANCE.getPremiumItemStickerEffects();
        if (position == premiumBoostsRow) return NaConfig.INSTANCE.getPremiumItemBoosts();
        return null;
    }

    private int hideReactionsSelectedCount() {
        int n = 0;
        if (ChatsConfig.hideReactionsInChannels.Bool()) n++;
        if (ChatsConfig.hideReactionsInGroups.Bool()) n++;
        if (ChatsConfig.hideReactionsInPrivate.Bool()) n++;
        return n;
    }

    private void toggleAllHideReactions() {
        boolean enable = hideReactionsSelectedCount() == 0;
        ChatsConfig.hideReactionsInChannels.setConfigBool(enable);
        ChatsConfig.hideReactionsInGroups.setConfigBool(enable);
        ChatsConfig.hideReactionsInPrivate.setConfigBool(enable);
        rebuildRowsAndNotify();
        rebuildAll();
    }

    private int hideAiSelectedCount() {
        int n = 0;
        if (AppearanceConfig.hideAiEditor.Bool()) n++;
        if (AppearanceConfig.hideMessageSummary.Bool()) n++;
        if (AppearanceConfig.hideIvSummary.Bool()) n++;
        return n;
    }

    private void toggleHideAi(View clicked, ConfigItem item) {
        item.setConfigBool(!item.Bool());
        if (clicked instanceof CheckBoxCell) {
            ((CheckBoxCell) clicked).setChecked(item.Bool(), true);
        }
        if (listAdapter != null && hideAiGroupRow >= 0) {
            listAdapter.notifyItemChanged(hideAiGroupRow);
        }
    }

    private void toggleAllHideAi() {
        boolean enable = hideAiSelectedCount() == 0;
        AppearanceConfig.hideAiEditor.setConfigBool(enable);
        AppearanceConfig.hideMessageSummary.setConfigBool(enable);
        AppearanceConfig.hideIvSummary.setConfigBool(enable);
        rebuildRowsAndNotify();
    }

    private int premiumElementsSelectedCount() {
        int n = 0;
        if (NaConfig.INSTANCE.getPremiumItemEmojiStatus().Bool()) n++;
        if (NaConfig.INSTANCE.getPremiumItemEmojiInReplies().Bool()) n++;
        if (NaConfig.INSTANCE.getPremiumItemCustomColorInReplies().Bool()) n++;
        if (NaConfig.INSTANCE.getPremiumItemCustomWallpaper().Bool()) n++;
        if (NaConfig.INSTANCE.getPremiumItemVideoAvatar().Bool()) n++;
        if (NaConfig.INSTANCE.getPremiumItemStarInReactions().Bool()) n++;
        if (NaConfig.INSTANCE.getPremiumItemStickerEffects().Bool()) n++;
        if (NaConfig.INSTANCE.getPremiumItemBoosts().Bool()) n++;
        return n;
    }

    private void toggleAllPremiumElements() {
        boolean enable = premiumElementsSelectedCount() == 0;
        NaConfig.INSTANCE.getPremiumItemEmojiStatus().setConfigBool(enable);
        NaConfig.INSTANCE.getPremiumItemEmojiInReplies().setConfigBool(enable);
        NaConfig.INSTANCE.getPremiumItemCustomColorInReplies().setConfigBool(enable);
        NaConfig.INSTANCE.getPremiumItemCustomWallpaper().setConfigBool(enable);
        NaConfig.INSTANCE.getPremiumItemVideoAvatar().setConfigBool(enable);
        NaConfig.INSTANCE.getPremiumItemStarInReactions().setConfigBool(enable);
        NaConfig.INSTANCE.getPremiumItemStickerEffects().setConfigBool(enable);
        NaConfig.INSTANCE.getPremiumItemBoosts().setConfigBool(enable);
        rebuildRowsAndNotify();
        rebuildAll();
    }

    private int hideSettingsSelectedCount() {
        int n = 0;
        if (AppearanceConfig.hideSettingsAccounts()) n++;
        if (NaConfig.INSTANCE.getHidePremiumSection().Bool()) n++;
        if (NaConfig.INSTANCE.getHideHelpSection().Bool()) n++;
        return n;
    }

    private void toggleHideSettingsSection(View clicked, ConfigItem item) {
        item.setConfigBool(!item.Bool());
        if (clicked instanceof CheckBoxCell) {
            ((CheckBoxCell) clicked).setChecked(item.Bool(), true);
        }
        if (listAdapter != null && hideSettingsGroupRow >= 0) {
            listAdapter.notifyItemChanged(hideSettingsGroupRow);
        }
        rebuildAll();
        showRestartHint();
    }

    private void toggleAllHideSettingsSections() {
        boolean enable = hideSettingsSelectedCount() == 0;
        AppearanceConfig.hideSettingsAccounts.setConfigBool(enable);
        NaConfig.INSTANCE.getHidePremiumSection().setConfigBool(enable);
        NaConfig.INSTANCE.getHideHelpSection().setConfigBool(enable);
        rebuildAll();
        rebuildRowsAndNotify();
        showRestartHint();
    }

    private CharSequence[] storiesOptions() {
        return new CharSequence[]{
                getString(R.string.OEAppearanceStoriesShow),
                getString(R.string.OEAppearanceStoriesHideHeader),
                getString(R.string.OEAppearanceStoriesDisable)
        };
    }

    private int storiesIndex() {
        if (NaConfig.INSTANCE.getDisableStories().Bool()) {
            return 2;
        }
        return NaConfig.INSTANCE.getHideStoriesFromHeader().Bool() ? 1 : 0;
    }

    private void showStoriesSelector(int position) {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.OEAppearanceStories));
        builder.setItems(storiesOptions(), (dialog, which) -> {
            boolean wasDisabled = NaConfig.INSTANCE.getDisableStories().Bool();
            NaConfig.INSTANCE.getHideStoriesFromHeader().setConfigBool(which != 0);
            NaConfig.INSTANCE.getDisableStories().setConfigBool(which == 2);
            if (listAdapter != null) {
                listAdapter.notifyItemChanged(position);
            }
            rebuildAll();
            if (wasDisabled != (which == 2)) {
                showRestartHint();
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void rebuildRowsAndNotify() {
        updateRows();
        if (listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }
    }

    private void rebuildAll() {
        if (parentLayout != null) {
            parentLayout.rebuildAllFragmentViews(false, false);
        }
    }

    private void showRestartHint() {
        if (getParentActivity() == null) {
            return;
        }
        BulletinFactory.of(this)
                .createSimpleBulletin(R.raw.info,
                        getString(R.string.RestartAppToTakeEffect),
                        getString(R.string.BotRestart),
                        () -> AppRestartHelper.triggerRebirth(getParentActivity(),
                                new android.content.Intent(getParentActivity(), org.telegram.ui.LaunchActivity.class)))
                .show();
    }

    private class ListAdapter extends BaseListAdapter {

        ListAdapter(Context context) {
            super(context);
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == TYPE_EXPANDABLE_SWITCH) {
                TextCheckCell2 cell = new TextCheckCell2(mContext);
                cell.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                return new RecyclerListView.Holder(cell);
            }
            if (viewType == TYPE_ROUND_CHECK) {
                CheckBoxCell cell = new CheckBoxCell(mContext, 4, 21, getResourceProvider());
                cell.getCheckBoxRound().setDrawBackgroundAsArc(14);
                cell.getCheckBoxRound().setColor(Theme.key_switch2TrackChecked, Theme.key_radioBackground, Theme.key_checkboxCheck);
                cell.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                return new RecyclerListView.Holder(cell);
            }
            return super.onCreateViewHolder(parent, viewType);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            int type = holder.getItemViewType();
            if (type == TYPE_HEADER) {
                HeaderCell cell = (HeaderCell) holder.itemView;
                if (position == chatListHeaderRow) {
                    cell.setText(getString(R.string.OEAppearanceChatList));
                } else if (position == inChatsHeaderRow) {
                    cell.setText(getString(R.string.OEAppearanceHidingInChats));
                } else if (position == aiPremiumHeaderRow) {
                    cell.setText(getString(R.string.OEAppearanceHidingAiPremium));
                }
            } else if (type == TYPE_SETTINGS) {
                TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                if (position == hideStoriesRow) {
                    cell.setTextAndValue(getString(R.string.OEAppearanceStories),
                            storiesOptions()[storiesIndex()], true);
                }
            } else if (type == TYPE_EXPANDABLE_SWITCH) {
                TextCheckCell2 cell = (TextCheckCell2) holder.itemView;
                cell.useStandardSwitchColors();
                if (position == hideReactionsGroupRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsHideReactions),
                            hideReactionsSelectedCount() > 0, true);
                    cell.setCollapseArrow(hideReactionsSelectedCount() + "/3", !hideReactionsExpanded,
                            OpenExteraHideElementsActivity.this::toggleAllHideReactions);
                } else if (position == hideAiGroupRow) {
                    cell.setTextAndCheck(getString(R.string.OEAppearanceHideAi),
                            hideAiSelectedCount() > 0, true);
                    cell.setCollapseArrow(hideAiSelectedCount() + "/" + HIDE_AI_COUNT, !hideAiExpanded,
                            OpenExteraHideElementsActivity.this::toggleAllHideAi);
                } else if (position == premiumElementsGroupRow) {
                    cell.setTextAndCheck(getString(R.string.PremiumElements),
                            premiumElementsSelectedCount() > 0, true);
                    cell.setCollapseArrow(premiumElementsSelectedCount() + "/8", !premiumElementsExpanded,
                            OpenExteraHideElementsActivity.this::toggleAllPremiumElements);
                } else if (position == hideSettingsGroupRow) {
                    cell.setTextAndCheck(getString(R.string.OEAppearanceHideSettingsSections),
                            hideSettingsSelectedCount() > 0, hideSettingsExpanded);
                    cell.setCollapseArrow(hideSettingsSelectedCount() + "/" + HIDE_SETTINGS_COUNT, !hideSettingsExpanded,
                            OpenExteraHideElementsActivity.this::toggleAllHideSettingsSections);
                }
            } else if (type == TYPE_ROUND_CHECK) {
                CheckBoxCell cell = (CheckBoxCell) holder.itemView;
                if (position == hideReactionsChannelsRow) {
                    cell.setText(getString(R.string.OEChatsHideReactionsChannels), "", ChatsConfig.hideReactionsInChannels.Bool(), true, true);
                } else if (position == hideReactionsGroupsRow) {
                    cell.setText(getString(R.string.OEChatsHideReactionsGroups), "", ChatsConfig.hideReactionsInGroups.Bool(), true, true);
                } else if (position == hideReactionsPrivateRow) {
                    cell.setText(getString(R.string.OEChatsHideReactionsPrivate), "", ChatsConfig.hideReactionsInPrivate.Bool(), true, true);
                } else if (position == hideAiEditorRow) {
                    cell.setText(getString(R.string.OEAppearanceHideAiEditor), "", AppearanceConfig.hideAiEditor.Bool(), true, true);
                } else if (position == hideAiSummaryRow) {
                    cell.setText(getString(R.string.OEAppearanceHideAiSummary), "", AppearanceConfig.hideMessageSummary.Bool(), true, true);
                } else if (position == hideAiIvRow) {
                    cell.setText(getString(R.string.OEAppearanceHideAiIv), "", AppearanceConfig.hideIvSummary.Bool(), true, true);
                } else if (position == premiumEmojiStatusRow) {
                    cell.setText(getString(R.string.PremiumItemEmojiStatus), "", NaConfig.INSTANCE.getPremiumItemEmojiStatus().Bool(), true, true);
                } else if (position == premiumEmojiInRepliesRow) {
                    cell.setText(getString(R.string.PremiumItemEmojiInReplies), "", NaConfig.INSTANCE.getPremiumItemEmojiInReplies().Bool(), true, true);
                } else if (position == premiumColorsInRepliesRow) {
                    cell.setText(getString(R.string.PremiumItemCustomColorInReplies), "", NaConfig.INSTANCE.getPremiumItemCustomColorInReplies().Bool(), true, true);
                } else if (position == premiumWallpapersRow) {
                    cell.setText(getString(R.string.PremiumItemCustomWallpaper), "", NaConfig.INSTANCE.getPremiumItemCustomWallpaper().Bool(), true, true);
                } else if (position == premiumVideoAvatarsRow) {
                    cell.setText(getString(R.string.PremiumItemVideoAvatar), "", NaConfig.INSTANCE.getPremiumItemVideoAvatar().Bool(), true, true);
                } else if (position == premiumStarReactionsRow) {
                    cell.setText(getString(R.string.PremiumItemStarInReactions), "", NaConfig.INSTANCE.getPremiumItemStarInReactions().Bool(), true, true);
                } else if (position == premiumStickerEffectsRow) {
                    cell.setText(getString(R.string.PremiumItemStickerEffects), "", NaConfig.INSTANCE.getPremiumItemStickerEffects().Bool(), true, true);
                } else if (position == premiumBoostsRow) {
                    cell.setText(getString(R.string.PremiumItemBoosts), "", NaConfig.INSTANCE.getPremiumItemBoosts().Bool(), true, true);
                } else if (position == hideAccountsSectionRow) {
                    cell.setText(getString(R.string.OEAppearanceHideSettingsAccounts), "", AppearanceConfig.hideSettingsAccounts(), true, true);
                } else if (position == hidePremiumSectionRow) {
                    cell.setText(getString(R.string.TelegramPremium), "", NaConfig.INSTANCE.getHidePremiumSection().Bool(), true, true);
                } else if (position == hideHelpSectionRow) {
                    cell.setText(getString(R.string.SettingsHelp), "", NaConfig.INSTANCE.getHideHelpSection().Bool(), false, true);
                }
                cell.setPad(1);
                cell.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
            } else if (type == TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                if (position == hideActionBarStatusRow) {
                    cell.setTextAndCheck(getString(R.string.OEAppearanceHideActionBarStatus), AppearanceConfig.hideActionBarStatus.Bool(), true);
                } else if (position == hideFloatingButtonRow) {
                    cell.setTextAndCheck(getString(R.string.OEAppearanceHideFloatingButton), NaConfig.INSTANCE.getDisableDialogsFloatingButton().Bool(), true);
                } else if (position == hideSearchBarRow) {
                    cell.setTextAndCheck(getString(R.string.OEAppearanceHideSearchBar), NaConfig.INSTANCE.getHideDialogsSearchField().Bool(), true);
                } else if (position == hideAllChatsRow) {
                    cell.setTextAndCheck(getString(R.string.OEAppearanceHideAllChats), NekoConfig.hideAllTab.Bool(), true);
                } else if (position == hideMuteIconRow) {
                    cell.setTextAndCheck(getString(R.string.OEAppearanceHideMuteIcon), AppearanceConfig.hideMuteIcon.Bool(), false);
                } else if (position == hideSendAsPeerRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsHideSendAsPeer), NekoConfig.hideSendAsChannel.Bool(), true);
                } else if (position == hideShareButtonRow) {
                    cell.setTextAndCheck(LocaleController.formatString(R.string.OEChatsHideShareButton, getString(R.string.ShareFile)),
                            NaConfig.INSTANCE.getHideShareButtonInChannel().Bool(), true);
                } else if (position == hideGiftButtonRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsHideGiftButton), NaConfig.INSTANCE.getHideGiftButtonInChannel().Bool(), true);
                } else if (position == hideSearchButtonRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsHideSearchButton), ChatsConfig.hideChannelSearchButton.Bool(), true);
                } else if (position == hideCallButtonRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsHideCallButton), ChatsConfig.hideCallButton.Bool(), true);
                } else if (position == hideMoneyButtonRow) {
                    cell.setTextAndCheck(LocaleController.formatString(R.string.OEChatsHideMoneyButton, getString(R.string.WalletAttachMoney)),
                            ChatsConfig.hideMoneyButton.Bool(), true);
                } else if (position == hideCameraTileRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsHideCameraTile), ChatsConfig.hideCameraTile.Bool(), true);
                } else if (position == disableTrendingRow) {
                    cell.setTextAndCheck(getString(R.string.DisableTrending), NekoConfig.disableTrending.Bool(), true);
                } else if (position == disableGreetingRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsDisableGreetingSticker), NekoConfig.dontSendGreetingSticker.Bool(), true);
                } else if (position == hideFloatingDateRow) {
                    cell.setTextAndCheck(getString(R.string.OEAppearanceHideFloatingDate), AppearanceConfig.hideFloatingDate.Bool(), true);
                } else if (position == hidePinnedByDefaultRow) {
                    cell.setTextAndCheck(getString(R.string.OEAppearanceHidePinnedByDefault), AppearanceConfig.hidePinnedByDefault.Bool(), false);
                }
            } else if (type == TYPE_INFO_PRIVACY) {
                TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                if (position == inChatsDividerRow) {
                    cell.setText(getString(R.string.OEChatsHideReactionsInfo));
                } else {
                    cell.setText(null);
                }
                boolean bottom = position == aiPremiumDividerRow;
                cell.setBackground(Theme.getThemedDrawable(mContext,
                        bottom ? R.drawable.greydivider_bottom : R.drawable.greydivider,
                        Theme.key_windowBackgroundGrayShadow));
            }
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int type = holder.getItemViewType();
            return type != TYPE_HEADER && type != TYPE_INFO_PRIVACY;
        }

        @Override
        public int getItemViewType(int position) {
            if (position == chatListHeaderRow || position == inChatsHeaderRow || position == aiPremiumHeaderRow) {
                return TYPE_HEADER;
            }
            if (position == chatListDividerRow || position == inChatsDividerRow || position == aiPremiumDividerRow) {
                return TYPE_INFO_PRIVACY;
            }
            if (position == hideStoriesRow) {
                return TYPE_SETTINGS;
            }
            if (position == hideReactionsGroupRow || position == hideAiGroupRow
                    || position == premiumElementsGroupRow || position == hideSettingsGroupRow) {
                return TYPE_EXPANDABLE_SWITCH;
            }
            if (position == hideReactionsChannelsRow || position == hideReactionsGroupsRow
                    || position == hideReactionsPrivateRow || position == hideAiEditorRow
                    || position == hideAiSummaryRow || position == hideAiIvRow
                    || isPremiumElementChild(position) || position == hideAccountsSectionRow
                    || position == hidePremiumSectionRow || position == hideHelpSectionRow) {
                return TYPE_ROUND_CHECK;
            }
            return TYPE_CHECK;
        }
    }
}
