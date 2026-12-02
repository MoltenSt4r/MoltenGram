package app.exteraless.settings;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextCheckCell2;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.RecyclerListView;

import app.exteraless.chats.ChatsConfig;
import tw.nekomimi.nekogram.NekoConfig;
import tw.nekomimi.nekogram.config.ConfigItem;
import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;
import tw.nekomimi.nekogram.ui.PopupBuilder;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;
import xyz.nextalone.nagram.NaConfig;

/**
 * Dedicated "Menus and Buttons" sub-screen for Chats settings:
 * bottom button, admin shortcuts, action bar buttons, chat menu,
 * message menu, grouped message menu, media viewer menu, and default delete menu.
 */
public class OpenExteraMenusButtonsActivity extends BaseNekoSettingsActivity {

    private static final int TYPE_EXPANDABLE_SWITCH = 200;
    private static final int TYPE_ROUND_CHECK = 201;

    private int buttonsHeaderRow;
    private int bottomButtonRow;
    private int adminShortcutsRow;
    private int actionBarButtonsGroupRow;
    private int actionBarReplyRow;
    private int actionBarEditRow;
    private int actionBarSelectBetweenRow;
    private int actionBarCopyRow;
    private int actionBarForwardRow;
    private int actionBarExportImageRow;
    private boolean actionBarButtonsExpanded;
    private int buttonsDividerRow;

    private int menusHeaderRow;
    private int chatMenuGroupRow;
    private int chatMenuAdminsRow;
    private int chatMenuRecentActionsRow;
    private int chatMenuStatisticsRow;
    private int chatMenuPermissionsRow;
    private int chatMenuMembersRow;
    private int chatMenuBoostRow;
    private int chatMenuLinkedChatRow;
    private int chatMenuToBeginningRow;
    private int chatMenuGoToMessageRow;
    private int chatMenuHideTitleRow;
    private int chatMenuViewDeletedRow;
    private int chatMenuClearDeletedRow;
    private int chatMenuDeleteOwnRow;
    private boolean chatMenuExpanded;

    private int messageMenuGroupRow;
    private int menuReactionsRow;
    private int menuReplyInPrivateRow;
    private int menuCopyLinkRow;
    private int menuCopyFrameRow;
    private int menuCopyPhotoRow;
    private int menuCopyAsStickerRow;
    private int menuAddToStickersRow;
    private int menuAddToFavoritesRow;
    private int menuNoQuoteForwardRow;
    private int menuSetReminderRow;
    private int menuSaveRow;
    private int menuBookmarkRow;
    private int menuRepeatRow;
    private int menuRepeatAsCopyRow;
    private int menuClearRow;
    private int menuHistoryRow;
    private int menuTranslateRow;
    private int menuTranslateLlmRow;
    private int menuShareRow;
    private int menuRepostStoryRow;
    private int menuHideRow;
    private int menuReportRow;
    private int menuAdminActionsRow;
    private int menuPermissionsRow;
    private int menuDetailsRow;
    private boolean messageMenuExpanded;

    private int groupedMessageMenuRow;

    private int mediaViewerMenuGroupRow;
    private int mediaMenuForwardRow;
    private int mediaMenuNoQuoteForwardRow;
    private int mediaMenuCopyFrameRow;
    private int mediaMenuCopyPhotoRow;
    private int mediaMenuProfilePhotoRow;
    private int mediaMenuQrRow;
    private boolean mediaViewerMenuExpanded;

    private int deleteMenuGroupRow;
    private int deleteMenuBanUsersRow;
    private int deleteMenuReportSpamRow;
    private int deleteMenuDeleteAllRow;
    private int deleteMenuCommonGroupsRow;
    private boolean deleteMenuExpanded;
    private int menusDividerRow;

    @Override
    public boolean onFragmentCreate() {
        ChatsConfig.init();
        return super.onFragmentCreate();
    }

    @Override
    protected java.util.List<CollapsibleGroup> collapsibleGroups() {
        return java.util.Arrays.asList(
                new CollapsibleGroup(() -> actionBarButtonsExpanded, expanded -> actionBarButtonsExpanded = expanded),
                new CollapsibleGroup(() -> chatMenuExpanded, expanded -> chatMenuExpanded = expanded),
                new CollapsibleGroup(() -> messageMenuExpanded, expanded -> messageMenuExpanded = expanded),
                new CollapsibleGroup(() -> mediaViewerMenuExpanded, expanded -> mediaViewerMenuExpanded = expanded),
                new CollapsibleGroup(() -> deleteMenuExpanded, expanded -> deleteMenuExpanded = expanded));
    }

    @Override
    protected void updateRows() {
        super.updateRows();

        // 1. Buttons
        buttonsHeaderRow = addRow("buttonsHeader");
        bottomButtonRow = addRow("bottomButton");
        adminShortcutsRow = addRow("adminShortcuts");
        actionBarButtonsGroupRow = addRow("actionBarButtons");
        if (actionBarButtonsExpanded) {
            actionBarReplyRow = addRow();
            actionBarEditRow = addRow();
            actionBarSelectBetweenRow = addRow();
            actionBarCopyRow = addRow();
            actionBarForwardRow = addRow();
            actionBarExportImageRow = addRow();
        } else {
            actionBarReplyRow = actionBarEditRow = actionBarSelectBetweenRow
                    = actionBarCopyRow = actionBarForwardRow = actionBarExportImageRow = -1;
        }
        buttonsDividerRow = addRow();

        // 2. Menus
        menusHeaderRow = addRow("menusHeader");
        chatMenuGroupRow = addRow("chatMenu");
        if (chatMenuExpanded) {
            chatMenuAdminsRow = addRow();
            chatMenuRecentActionsRow = addRow();
            chatMenuStatisticsRow = addRow();
            chatMenuPermissionsRow = addRow();
            chatMenuMembersRow = addRow();
            chatMenuBoostRow = addRow();
            chatMenuLinkedChatRow = addRow();
            chatMenuToBeginningRow = addRow();
            chatMenuGoToMessageRow = addRow();
            chatMenuHideTitleRow = addRow();
            chatMenuViewDeletedRow = addRow();
            chatMenuClearDeletedRow = addRow();
            chatMenuDeleteOwnRow = addRow();
        } else {
            chatMenuAdminsRow = chatMenuRecentActionsRow = chatMenuStatisticsRow
                    = chatMenuPermissionsRow = chatMenuMembersRow = chatMenuBoostRow
                    = chatMenuLinkedChatRow = chatMenuToBeginningRow = chatMenuGoToMessageRow
                    = chatMenuHideTitleRow = chatMenuViewDeletedRow = chatMenuClearDeletedRow
                    = chatMenuDeleteOwnRow = -1;
        }

        messageMenuGroupRow = addRow("messageMenu");
        if (messageMenuExpanded) {
            menuReactionsRow = addRow();
            menuReplyInPrivateRow = addRow();
            menuCopyLinkRow = addRow();
            menuCopyFrameRow = addRow();
            menuCopyPhotoRow = addRow();
            menuCopyAsStickerRow = addRow();
            menuAddToStickersRow = addRow();
            menuAddToFavoritesRow = addRow();
            menuNoQuoteForwardRow = addRow();
            menuSetReminderRow = addRow();
            menuSaveRow = addRow();
            menuBookmarkRow = addRow();
            menuRepeatRow = addRow();
            menuRepeatAsCopyRow = addRow();
            menuClearRow = addRow();
            menuHistoryRow = addRow();
            menuTranslateRow = addRow();
            menuTranslateLlmRow = addRow();
            menuShareRow = addRow();
            menuRepostStoryRow = addRow();
            menuHideRow = addRow();
            menuReportRow = addRow();
            menuAdminActionsRow = addRow();
            menuPermissionsRow = addRow();
            menuDetailsRow = addRow();
        } else {
            menuReactionsRow = menuReplyInPrivateRow = menuCopyLinkRow = menuCopyFrameRow
                    = menuCopyPhotoRow = menuCopyAsStickerRow = menuAddToStickersRow
                    = menuAddToFavoritesRow = menuNoQuoteForwardRow = menuSetReminderRow
                    = menuSaveRow = menuBookmarkRow = menuRepeatRow = menuRepeatAsCopyRow
                    = menuClearRow = menuHistoryRow = menuTranslateRow = menuTranslateLlmRow
                    = menuShareRow = menuRepostStoryRow = menuHideRow = menuReportRow
                    = menuAdminActionsRow = menuPermissionsRow = menuDetailsRow = -1;
        }

        groupedMessageMenuRow = addRow("groupedMessageMenu");

        mediaViewerMenuGroupRow = addRow("mediaViewerMenu");
        if (mediaViewerMenuExpanded) {
            mediaMenuForwardRow = addRow();
            mediaMenuNoQuoteForwardRow = addRow();
            mediaMenuCopyFrameRow = addRow();
            mediaMenuCopyPhotoRow = addRow();
            mediaMenuProfilePhotoRow = addRow();
            mediaMenuQrRow = addRow();
        } else {
            mediaMenuForwardRow = mediaMenuNoQuoteForwardRow = mediaMenuCopyFrameRow
                    = mediaMenuCopyPhotoRow = mediaMenuProfilePhotoRow = mediaMenuQrRow = -1;
        }

        deleteMenuGroupRow = addRow("defaultDeleteMenu", "DefaultDeleteMenu");
        if (deleteMenuExpanded) {
            deleteMenuBanUsersRow = addRow();
            deleteMenuReportSpamRow = addRow();
            deleteMenuDeleteAllRow = addRow();
            deleteMenuCommonGroupsRow = addRow();
        } else {
            deleteMenuBanUsersRow = deleteMenuReportSpamRow
                    = deleteMenuDeleteAllRow = deleteMenuCommonGroupsRow = -1;
        }
        menusDividerRow = addRow();
    }

    @Override
    protected String getActionBarTitle() {
        return getString(R.string.OEChatsMenus);
    }

    @Override
    public int getSearchGuid() {
        return 24100;
    }

    @Override
    public int getSearchIcon() {
        return R.drawable.msg_list;
    }

    @Override
    public String getSearchPrefix() {
        return "OEMenus";
    }

    @Override
    protected String getKey() {
        return "exteraless_menus";
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new ListAdapter(context);
    }

    @Override
    protected void onItemClick(View view, int position, float x, float y) {
        if (position == bottomButtonRow) {
            PopupBuilder builder = new PopupBuilder(view);
            builder.setItems(new java.util.ArrayList<>(java.util.Arrays.asList(bottomButtonOptions())), (index, text) -> {
                setBottomButton(index);
                if (listAdapter != null) {
                    listAdapter.notifyItemChanged(position);
                }
                rebuildAll();
                return kotlin.Unit.INSTANCE;
            });
            builder.show();
            return;
        } else if (position == adminShortcutsRow) {
            toggleQuickAdminShortcuts(view);
            return;
        } else if (position == actionBarButtonsGroupRow) {
            actionBarButtonsExpanded = !actionBarButtonsExpanded;
            reloadList();
            return;
        } else if (position == chatMenuGroupRow) {
            chatMenuExpanded = !chatMenuExpanded;
            reloadList();
            return;
        } else if (position == messageMenuGroupRow) {
            messageMenuExpanded = !messageMenuExpanded;
            reloadList();
            return;
        } else if (position == mediaViewerMenuGroupRow) {
            mediaViewerMenuExpanded = !mediaViewerMenuExpanded;
            reloadList();
            return;
        } else if (position == deleteMenuGroupRow) {
            deleteMenuExpanded = !deleteMenuExpanded;
            reloadList();
            return;
        } else if (position == groupedMessageMenuRow) {
            boolean next = NaConfig.INSTANCE.getGroupedMessageMenu().toggleConfigBool();
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(next);
            }
            return;
        }

        ConfigItem item = configForRow(position);
        if (item == null) {
            return;
        }
        boolean next = item.toggleConfigBool();
        if (view instanceof CheckBoxCell) {
            ((CheckBoxCell) view).setChecked(next, true);
        }
        int groupHeader = groupHeaderFor(position);
        if (groupHeader >= 0 && listAdapter != null) {
            listAdapter.notifyItemChanged(groupHeader);
        }
    }

    private void setBottomButton(int index) {
        ChatsConfig.bottomButton.setConfigInt(index);
        NaConfig.INSTANCE.getDisableChannelMuteButton()
                .setConfigBool(index == ChatsConfig.BOTTOM_BUTTON_HIDE);
    }

    private CharSequence[] bottomButtonOptions() {
        return new CharSequence[]{
                getString(R.string.Hide),
                getString(R.string.ChannelMuteNoCaps),
                getString(R.string.OEChatsBottomButtonDiscuss)
        };
    }

    private static ConfigItem[] adminShortcutItems() {
        return new ConfigItem[]{
                NaConfig.INSTANCE.getShortcutsAdministrators(),
                NaConfig.INSTANCE.getShortcutsRecentActions(),
                NaConfig.INSTANCE.getShortcutsStatistics(),
                NaConfig.INSTANCE.getShortcutsPermissions(),
                NaConfig.INSTANCE.getShortcutsMembers(),
                NekoConfig.showAdminActions
        };
    }

    private static boolean isQuickAdminShortcuts() {
        for (ConfigItem item : adminShortcutItems()) {
            if (item.Bool()) {
                return true;
            }
        }
        return false;
    }

    private void toggleQuickAdminShortcuts(View view) {
        boolean value = !isQuickAdminShortcuts();
        for (ConfigItem item : adminShortcutItems()) {
            item.setConfigBool(value);
        }
        if (view instanceof TextCheckCell) {
            ((TextCheckCell) view).setChecked(value);
        }
        if (listAdapter != null && chatMenuGroupRow >= 0) {
            listAdapter.notifyItemChanged(chatMenuGroupRow);
        }
    }

    private ConfigItem[] actionBarItems() {
        return new ConfigItem[]{
                NaConfig.INSTANCE.getActionBarButtonReply(),
                NaConfig.INSTANCE.getActionBarButtonEdit(),
                NaConfig.INSTANCE.getActionBarButtonSelectBetween(),
                NaConfig.INSTANCE.getActionBarButtonCopy(),
                NaConfig.INSTANCE.getActionBarButtonForward(),
                NaConfig.INSTANCE.getActionBarButtonExportImage()
        };
    }

    private ConfigItem[] chatMenuItems() {
        return new ConfigItem[]{
                NaConfig.INSTANCE.getShortcutsAdministrators(),
                NaConfig.INSTANCE.getShortcutsRecentActions(),
                NaConfig.INSTANCE.getShortcutsStatistics(),
                NaConfig.INSTANCE.getShortcutsPermissions(),
                NaConfig.INSTANCE.getShortcutsMembers(),
                NaConfig.INSTANCE.getChatMenuItemBoostGroup(),
                NaConfig.INSTANCE.getChatMenuItemLinkedChat(),
                NaConfig.INSTANCE.getChatMenuItemToBeginning(),
                NaConfig.INSTANCE.getChatMenuItemGoToMessage(),
                NaConfig.INSTANCE.getChatMenuItemHideTitle(),
                NaConfig.INSTANCE.getChatMenuItemViewDeleted(),
                NaConfig.INSTANCE.getChatMenuItemClearDeleted(),
                NaConfig.INSTANCE.getChatMenuItemDeleteOwnMessages()
        };
    }

    private ConfigItem[] messageMenuItems() {
        return new ConfigItem[]{
                NaConfig.INSTANCE.getShowReactions(),
                NaConfig.INSTANCE.getShowReplyInPrivate(),
                NaConfig.INSTANCE.getShowCopyLink(),
                NaConfig.INSTANCE.getShowCopyFrame(),
                NaConfig.INSTANCE.getShowCopyPhoto(),
                NaConfig.INSTANCE.getShowCopyAsSticker(),
                NaConfig.INSTANCE.getShowAddToStickers(),
                NaConfig.INSTANCE.getShowAddToFavorites(),
                NaConfig.INSTANCE.getShowNoQuoteForward(),
                NaConfig.INSTANCE.getShowSetReminder(),
                NekoConfig.showAddToSavedMessages,
                NaConfig.INSTANCE.getShowAddToBookmark(),
                NekoConfig.showRepeat,
                NaConfig.INSTANCE.getShowRepeatAsCopy(),
                NekoConfig.showDeleteDownloadedFile,
                NekoConfig.showViewHistory,
                NekoConfig.showTranslate,
                NaConfig.INSTANCE.getShowTranslateMessageLLM(),
                NekoConfig.showShareMessages,
                ChatsConfig.showRepostToStory,
                NekoConfig.showMessageHide,
                NekoConfig.showReport,
                NekoConfig.showAdminActions,
                NekoConfig.showChangePermissions,
                NekoConfig.showMessageDetails
        };
    }

    private ConfigItem[] mediaViewerMenuItems() {
        return new ConfigItem[]{
                NaConfig.INSTANCE.getMediaViewerMenuItemForward(),
                NaConfig.INSTANCE.getMediaViewerMenuItemNoQuoteForward(),
                NaConfig.INSTANCE.getMediaViewerMenuItemCopyFrame(),
                NaConfig.INSTANCE.getMediaViewerMenuItemCopyPhoto(),
                NaConfig.INSTANCE.getMediaViewerMenuItemSetProfilePhoto(),
                NaConfig.INSTANCE.getMediaViewerMenuItemScanQRCode()
        };
    }

    private ConfigItem[] deleteMenuItems() {
        return new ConfigItem[]{
                NaConfig.INSTANCE.getDefaultDeleteMenuBanUsers(),
                NaConfig.INSTANCE.getDefaultDeleteMenReportSpam(),
                NaConfig.INSTANCE.getDefaultDeleteMenuDeleteAll(),
                NaConfig.INSTANCE.getDefaultDeleteMenuDoActionsInCommonGroups()
        };
    }

    private static int countEnabled(ConfigItem[] items) {
        int n = 0;
        for (ConfigItem item : items) {
            if (item.Bool()) n++;
        }
        return n;
    }

    private void toggleGroup(ConfigItem[] items) {
        boolean enable = countEnabled(items) == 0;
        for (ConfigItem item : items) {
            item.setConfigBool(enable);
        }
        reloadList();
    }

    private int groupHeaderFor(int position) {
        if (position == actionBarReplyRow || position == actionBarEditRow
                || position == actionBarSelectBetweenRow || position == actionBarCopyRow
                || position == actionBarForwardRow || position == actionBarExportImageRow) {
            return actionBarButtonsGroupRow;
        }
        if (position == chatMenuAdminsRow || position == chatMenuRecentActionsRow
                || position == chatMenuStatisticsRow || position == chatMenuPermissionsRow
                || position == chatMenuMembersRow || position == chatMenuBoostRow
                || position == chatMenuLinkedChatRow || position == chatMenuToBeginningRow
                || position == chatMenuGoToMessageRow || position == chatMenuHideTitleRow
                || position == chatMenuViewDeletedRow || position == chatMenuClearDeletedRow
                || position == chatMenuDeleteOwnRow) {
            return chatMenuGroupRow;
        }
        if (position == menuReactionsRow || position == menuReplyInPrivateRow
                || position == menuCopyLinkRow || position == menuCopyFrameRow
                || position == menuCopyPhotoRow || position == menuCopyAsStickerRow
                || position == menuAddToStickersRow || position == menuAddToFavoritesRow
                || position == menuNoQuoteForwardRow || position == menuSetReminderRow
                || position == menuSaveRow || position == menuBookmarkRow
                || position == menuRepeatRow || position == menuRepeatAsCopyRow
                || position == menuClearRow || position == menuHistoryRow
                || position == menuTranslateRow || position == menuTranslateLlmRow
                || position == menuShareRow || position == menuRepostStoryRow
                || position == menuHideRow || position == menuReportRow
                || position == menuAdminActionsRow || position == menuPermissionsRow
                || position == menuDetailsRow) {
            return messageMenuGroupRow;
        }
        if (position == mediaMenuForwardRow || position == mediaMenuNoQuoteForwardRow
                || position == mediaMenuCopyFrameRow || position == mediaMenuCopyPhotoRow
                || position == mediaMenuProfilePhotoRow || position == mediaMenuQrRow) {
            return mediaViewerMenuGroupRow;
        }
        if (position == deleteMenuBanUsersRow || position == deleteMenuReportSpamRow
                || position == deleteMenuDeleteAllRow || position == deleteMenuCommonGroupsRow) {
            return deleteMenuGroupRow;
        }
        return -1;
    }

    private ConfigItem configForRow(int position) {
        if (position == actionBarReplyRow) return NaConfig.INSTANCE.getActionBarButtonReply();
        if (position == actionBarEditRow) return NaConfig.INSTANCE.getActionBarButtonEdit();
        if (position == actionBarSelectBetweenRow) return NaConfig.INSTANCE.getActionBarButtonSelectBetween();
        if (position == actionBarCopyRow) return NaConfig.INSTANCE.getActionBarButtonCopy();
        if (position == actionBarForwardRow) return NaConfig.INSTANCE.getActionBarButtonForward();
        if (position == actionBarExportImageRow) return NaConfig.INSTANCE.getActionBarButtonExportImage();

        if (position == chatMenuAdminsRow) return NaConfig.INSTANCE.getShortcutsAdministrators();
        if (position == chatMenuRecentActionsRow) return NaConfig.INSTANCE.getShortcutsRecentActions();
        if (position == chatMenuStatisticsRow) return NaConfig.INSTANCE.getShortcutsStatistics();
        if (position == chatMenuPermissionsRow) return NaConfig.INSTANCE.getShortcutsPermissions();
        if (position == chatMenuMembersRow) return NaConfig.INSTANCE.getShortcutsMembers();
        if (position == chatMenuBoostRow) return NaConfig.INSTANCE.getChatMenuItemBoostGroup();
        if (position == chatMenuLinkedChatRow) return NaConfig.INSTANCE.getChatMenuItemLinkedChat();
        if (position == chatMenuToBeginningRow) return NaConfig.INSTANCE.getChatMenuItemToBeginning();
        if (position == chatMenuGoToMessageRow) return NaConfig.INSTANCE.getChatMenuItemGoToMessage();
        if (position == chatMenuHideTitleRow) return NaConfig.INSTANCE.getChatMenuItemHideTitle();
        if (position == chatMenuViewDeletedRow) return NaConfig.INSTANCE.getChatMenuItemViewDeleted();
        if (position == chatMenuClearDeletedRow) return NaConfig.INSTANCE.getChatMenuItemClearDeleted();
        if (position == chatMenuDeleteOwnRow) return NaConfig.INSTANCE.getChatMenuItemDeleteOwnMessages();

        if (position == menuReactionsRow) return NaConfig.INSTANCE.getShowReactions();
        if (position == menuReplyInPrivateRow) return NaConfig.INSTANCE.getShowReplyInPrivate();
        if (position == menuCopyLinkRow) return NaConfig.INSTANCE.getShowCopyLink();
        if (position == menuCopyFrameRow) return NaConfig.INSTANCE.getShowCopyFrame();
        if (position == menuCopyPhotoRow) return NaConfig.INSTANCE.getShowCopyPhoto();
        if (position == menuCopyAsStickerRow) return NaConfig.INSTANCE.getShowCopyAsSticker();
        if (position == menuAddToStickersRow) return NaConfig.INSTANCE.getShowAddToStickers();
        if (position == menuAddToFavoritesRow) return NaConfig.INSTANCE.getShowAddToFavorites();
        if (position == menuNoQuoteForwardRow) return NaConfig.INSTANCE.getShowNoQuoteForward();
        if (position == menuSetReminderRow) return NaConfig.INSTANCE.getShowSetReminder();
        if (position == menuSaveRow) return NekoConfig.showAddToSavedMessages;
        if (position == menuBookmarkRow) return NaConfig.INSTANCE.getShowAddToBookmark();
        if (position == menuRepeatRow) return NekoConfig.showRepeat;
        if (position == menuRepeatAsCopyRow) return NaConfig.INSTANCE.getShowRepeatAsCopy();
        if (position == menuClearRow) return NekoConfig.showDeleteDownloadedFile;
        if (position == menuHistoryRow) return NekoConfig.showViewHistory;
        if (position == menuTranslateRow) return NekoConfig.showTranslate;
        if (position == menuTranslateLlmRow) return NaConfig.INSTANCE.getShowTranslateMessageLLM();
        if (position == menuShareRow) return NekoConfig.showShareMessages;
        if (position == menuRepostStoryRow) return ChatsConfig.showRepostToStory;
        if (position == menuHideRow) return NekoConfig.showMessageHide;
        if (position == menuReportRow) return NekoConfig.showReport;
        if (position == menuAdminActionsRow) return NekoConfig.showAdminActions;
        if (position == menuPermissionsRow) return NekoConfig.showChangePermissions;
        if (position == menuDetailsRow) return NekoConfig.showMessageDetails;

        if (position == mediaMenuForwardRow) return NaConfig.INSTANCE.getMediaViewerMenuItemForward();
        if (position == mediaMenuNoQuoteForwardRow) return NaConfig.INSTANCE.getMediaViewerMenuItemNoQuoteForward();
        if (position == mediaMenuCopyFrameRow) return NaConfig.INSTANCE.getMediaViewerMenuItemCopyFrame();
        if (position == mediaMenuCopyPhotoRow) return NaConfig.INSTANCE.getMediaViewerMenuItemCopyPhoto();
        if (position == mediaMenuProfilePhotoRow) return NaConfig.INSTANCE.getMediaViewerMenuItemSetProfilePhoto();
        if (position == mediaMenuQrRow) return NaConfig.INSTANCE.getMediaViewerMenuItemScanQRCode();

        if (position == deleteMenuBanUsersRow) return NaConfig.INSTANCE.getDefaultDeleteMenuBanUsers();
        if (position == deleteMenuReportSpamRow) return NaConfig.INSTANCE.getDefaultDeleteMenReportSpam();
        if (position == deleteMenuDeleteAllRow) return NaConfig.INSTANCE.getDefaultDeleteMenuDeleteAll();
        if (position == deleteMenuCommonGroupsRow) return NaConfig.INSTANCE.getDefaultDeleteMenuDoActionsInCommonGroups();
        return null;
    }

    private static int clampIndex(int value, int length) {
        if (length <= 0) return 0;
        return Math.max(0, Math.min(value, length - 1));
    }

    private void reloadList() {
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
                if (position == buttonsHeaderRow) {
                    cell.setText(getString(R.string.OEChatsButtonsHeader));
                } else if (position == menusHeaderRow) {
                    cell.setText(getString(R.string.OEChatsMenusHeader));
                }
            } else if (type == TYPE_SETTINGS) {
                TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                if (position == bottomButtonRow) {
                    CharSequence[] options = bottomButtonOptions();
                    cell.setTextAndValue(getString(R.string.OEChatsBottomButton),
                            options[clampIndex(ChatsConfig.bottomButton(), options.length)], true);
                }
            } else if (type == TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                if (position == adminShortcutsRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsAdminShortcuts), isQuickAdminShortcuts(), true);
                } else if (position == groupedMessageMenuRow) {
                    cell.setTextAndCheck(getString(R.string.GroupedMessageMenu), NaConfig.INSTANCE.getGroupedMessageMenu().Bool(), true);
                }
            } else if (type == TYPE_EXPANDABLE_SWITCH) {
                TextCheckCell2 cell = (TextCheckCell2) holder.itemView;
                cell.useStandardSwitchColors();
                if (position == actionBarButtonsGroupRow) {
                    ConfigItem[] items = actionBarItems();
                    int selected = countEnabled(items);
                    cell.setTextAndCheck(getString(R.string.ActionBarButtons), selected > 0, actionBarButtonsExpanded);
                    cell.setCollapseArrow(selected + "/" + items.length, !actionBarButtonsExpanded, () -> toggleGroup(items));
                } else if (position == chatMenuGroupRow) {
                    ConfigItem[] items = chatMenuItems();
                    int selected = countEnabled(items);
                    cell.setTextAndCheck(getString(R.string.ChatMenu), selected > 0, true);
                    cell.setCollapseArrow(selected + "/" + items.length, !chatMenuExpanded, () -> toggleGroup(items));
                } else if (position == messageMenuGroupRow) {
                    ConfigItem[] items = messageMenuItems();
                    int selected = countEnabled(items);
                    cell.setTextAndCheck(getString(R.string.MessageMenu), selected > 0, true);
                    cell.setCollapseArrow(selected + "/" + items.length, !messageMenuExpanded, () -> toggleGroup(items));
                } else if (position == mediaViewerMenuGroupRow) {
                    ConfigItem[] items = mediaViewerMenuItems();
                    int selected = countEnabled(items);
                    cell.setTextAndCheck(getString(R.string.MediaViewerMenu), selected > 0, true);
                    cell.setCollapseArrow(selected + "/" + items.length, !mediaViewerMenuExpanded, () -> toggleGroup(items));
                } else if (position == deleteMenuGroupRow) {
                    ConfigItem[] items = deleteMenuItems();
                    int selected = countEnabled(items);
                    cell.setTextAndCheck(getString(R.string.DefaultDeleteMenu), selected > 0, deleteMenuExpanded);
                    cell.setCollapseArrow(selected + "/" + items.length, !deleteMenuExpanded, () -> toggleGroup(items));
                }
            } else if (type == TYPE_ROUND_CHECK) {
                CheckBoxCell cell = (CheckBoxCell) holder.itemView;
                if (position == actionBarReplyRow) {
                    cell.setText(getString(R.string.Reply), "", NaConfig.INSTANCE.getActionBarButtonReply().Bool(), true, true);
                } else if (position == actionBarEditRow) {
                    cell.setText(getString(R.string.Edit), "", NaConfig.INSTANCE.getActionBarButtonEdit().Bool(), true, true);
                } else if (position == actionBarSelectBetweenRow) {
                    cell.setText(getString(R.string.SelectBetween), "", NaConfig.INSTANCE.getActionBarButtonSelectBetween().Bool(), true, true);
                } else if (position == actionBarCopyRow) {
                    cell.setText(getString(R.string.Copy), "", NaConfig.INSTANCE.getActionBarButtonCopy().Bool(), true, true);
                } else if (position == actionBarForwardRow) {
                    cell.setText(getString(R.string.Forward), "", NaConfig.INSTANCE.getActionBarButtonForward().Bool(), true, true);
                } else if (position == actionBarExportImageRow) {
                    cell.setText(getString(R.string.MessageExport), "", NaConfig.INSTANCE.getActionBarButtonExportImage().Bool(), false, true);
                } else if (position == chatMenuAdminsRow) {
                    cell.setText(getString(R.string.ChannelAdministrators), "", NaConfig.INSTANCE.getShortcutsAdministrators().Bool(), true, true);
                } else if (position == chatMenuRecentActionsRow) {
                    cell.setText(getString(R.string.EventLog), "", NaConfig.INSTANCE.getShortcutsRecentActions().Bool(), true, true);
                } else if (position == chatMenuStatisticsRow) {
                    cell.setText(getString(R.string.Statistics), "", NaConfig.INSTANCE.getShortcutsStatistics().Bool(), true, true);
                } else if (position == chatMenuPermissionsRow) {
                    cell.setText(getString(R.string.ChannelPermissions), "", NaConfig.INSTANCE.getShortcutsPermissions().Bool(), true, true);
                } else if (position == chatMenuMembersRow) {
                    cell.setText(getString(R.string.GroupMembers), "", NaConfig.INSTANCE.getShortcutsMembers().Bool(), true, true);
                } else if (position == chatMenuBoostRow) {
                    cell.setText(getString(R.string.BoostingBoostGroupMenu), "", NaConfig.INSTANCE.getChatMenuItemBoostGroup().Bool(), true, true);
                } else if (position == chatMenuLinkedChatRow) {
                    cell.setText(getString(R.string.LinkedGroupChat), "", NaConfig.INSTANCE.getChatMenuItemLinkedChat().Bool(), true, true);
                } else if (position == chatMenuToBeginningRow) {
                    cell.setText(getString(R.string.ToTheBeginning), "", NaConfig.INSTANCE.getChatMenuItemToBeginning().Bool(), true, true);
                } else if (position == chatMenuGoToMessageRow) {
                    cell.setText(getString(R.string.ToTheMessage), "", NaConfig.INSTANCE.getChatMenuItemGoToMessage().Bool(), true, true);
                } else if (position == chatMenuHideTitleRow) {
                    cell.setText(getString(R.string.HideTitle), "", NaConfig.INSTANCE.getChatMenuItemHideTitle().Bool(), true, true);
                } else if (position == chatMenuViewDeletedRow) {
                    cell.setText(getString(R.string.ViewDeleted), "", NaConfig.INSTANCE.getChatMenuItemViewDeleted().Bool(), true, true);
                } else if (position == chatMenuClearDeletedRow) {
                    cell.setText(getString(R.string.ClearDeleted), "", NaConfig.INSTANCE.getChatMenuItemClearDeleted().Bool(), true, true);
                } else if (position == chatMenuDeleteOwnRow) {
                    cell.setText(getString(R.string.DeleteAllFromSelf), "", NaConfig.INSTANCE.getChatMenuItemDeleteOwnMessages().Bool(), true, true);
                } else if (position == menuReactionsRow) {
                    cell.setText(getString(R.string.Reactions), "", NaConfig.INSTANCE.getShowReactions().Bool(), true, true);
                } else if (position == menuReplyInPrivateRow) {
                    cell.setText(getString(R.string.ReplyInPrivate), "", NaConfig.INSTANCE.getShowReplyInPrivate().Bool(), true, true);
                } else if (position == menuCopyLinkRow) {
                    cell.setText(getString(R.string.CopyLink), "", NaConfig.INSTANCE.getShowCopyLink().Bool(), true, true);
                } else if (position == menuCopyFrameRow) {
                    cell.setText(getString(R.string.CopyVideoFrame), "", NaConfig.INSTANCE.getShowCopyFrame().Bool(), true, true);
                } else if (position == menuCopyPhotoRow) {
                    cell.setText(getString(R.string.OEChatsMenuCopyPhoto), "", NaConfig.INSTANCE.getShowCopyPhoto().Bool(), true, true);
                } else if (position == menuCopyAsStickerRow) {
                    cell.setText(getString(R.string.CopyPhotoAsSticker), "", NaConfig.INSTANCE.getShowCopyAsSticker().Bool(), true, true);
                } else if (position == menuAddToStickersRow) {
                    cell.setText(getString(R.string.AddToStickers), "", NaConfig.INSTANCE.getShowAddToStickers().Bool(), true, true);
                } else if (position == menuAddToFavoritesRow) {
                    cell.setText(getString(R.string.AddToFavorites), "", NaConfig.INSTANCE.getShowAddToFavorites().Bool(), true, true);
                } else if (position == menuNoQuoteForwardRow) {
                    cell.setText(getString(R.string.NoQuoteForward), "", NaConfig.INSTANCE.getShowNoQuoteForward().Bool(), true, true);
                } else if (position == menuSetReminderRow) {
                    cell.setText(getString(R.string.SetReminder), "", NaConfig.INSTANCE.getShowSetReminder().Bool(), true, true);
                } else if (position == menuSaveRow) {
                    cell.setText(getString(R.string.OEChatsMenuSave), "", NekoConfig.showAddToSavedMessages.Bool(), true, true);
                } else if (position == menuBookmarkRow) {
                    cell.setText(getString(R.string.AddBookmark), "", NaConfig.INSTANCE.getShowAddToBookmark().Bool(), true, true);
                } else if (position == menuRepeatRow) {
                    cell.setText(getString(R.string.OEChatsMenuRepeat), "", NekoConfig.showRepeat.Bool(), true, true);
                } else if (position == menuRepeatAsCopyRow) {
                    cell.setText(getString(R.string.RepeatAsCopy), "", NaConfig.INSTANCE.getShowRepeatAsCopy().Bool(), true, true);
                } else if (position == menuClearRow) {
                    cell.setText(getString(R.string.OEChatsMenuClear), "", NekoConfig.showDeleteDownloadedFile.Bool(), true, true);
                } else if (position == menuHistoryRow) {
                    cell.setText(getString(R.string.OEChatsMenuHistory), "", NekoConfig.showViewHistory.Bool(), true, true);
                } else if (position == menuTranslateRow) {
                    cell.setText(getString(R.string.Translate), "", NekoConfig.showTranslate.Bool(), true, true);
                } else if (position == menuTranslateLlmRow) {
                    cell.setText(getString(R.string.TranslateMessageLLM), "", NaConfig.INSTANCE.getShowTranslateMessageLLM().Bool(), true, true);
                } else if (position == menuShareRow) {
                    cell.setText(getString(R.string.ShareMessages), "", NekoConfig.showShareMessages.Bool(), true, true);
                } else if (position == menuRepostStoryRow) {
                    cell.setText(getString(R.string.OEChatsMenuRepostStory), "", ChatsConfig.showRepostToStory.Bool(), true, true);
                } else if (position == menuHideRow) {
                    cell.setText(getString(R.string.Hide), "", NekoConfig.showMessageHide.Bool(), true, true);
                } else if (position == menuReportRow) {
                    cell.setText(getString(R.string.OEChatsMenuReport), "", NekoConfig.showReport.Bool(), true, true);
                } else if (position == menuAdminActionsRow) {
                    cell.setText(getString(R.string.EditAdminRights), "", NekoConfig.showAdminActions.Bool(), true, true);
                } else if (position == menuPermissionsRow) {
                    cell.setText(getString(R.string.ChangePermissions), "", NekoConfig.showChangePermissions.Bool(), true, true);
                } else if (position == menuDetailsRow) {
                    cell.setText(getString(R.string.OEChatsMenuDetails), "", NekoConfig.showMessageDetails.Bool(), true, true);
                } else if (position == mediaMenuForwardRow) {
                    cell.setText(getString(R.string.Forward), "", NaConfig.INSTANCE.getMediaViewerMenuItemForward().Bool(), true, true);
                } else if (position == mediaMenuNoQuoteForwardRow) {
                    cell.setText(getString(R.string.NoQuoteForward), "", NaConfig.INSTANCE.getMediaViewerMenuItemNoQuoteForward().Bool(), true, true);
                } else if (position == mediaMenuCopyFrameRow) {
                    cell.setText(getString(R.string.CopyVideoFrame), "", NaConfig.INSTANCE.getMediaViewerMenuItemCopyFrame().Bool(), true, true);
                } else if (position == mediaMenuCopyPhotoRow) {
                    cell.setText(getString(R.string.CopyPhoto), "", NaConfig.INSTANCE.getMediaViewerMenuItemCopyPhoto().Bool(), true, true);
                } else if (position == mediaMenuProfilePhotoRow) {
                    cell.setText(getString(R.string.SetProfilePhoto), "", NaConfig.INSTANCE.getMediaViewerMenuItemSetProfilePhoto().Bool(), true, true);
                } else if (position == mediaMenuQrRow) {
                    cell.setText(getString(R.string.ScanQRCode), "", NaConfig.INSTANCE.getMediaViewerMenuItemScanQRCode().Bool(), true, true);
                } else if (position == deleteMenuBanUsersRow) {
                    cell.setText(getString(R.string.DeleteBanUsers), "", NaConfig.INSTANCE.getDefaultDeleteMenuBanUsers().Bool(), true, true);
                } else if (position == deleteMenuReportSpamRow) {
                    cell.setText(getString(R.string.DeleteReportSpam), "", NaConfig.INSTANCE.getDefaultDeleteMenReportSpam().Bool(), true, true);
                } else if (position == deleteMenuDeleteAllRow) {
                    cell.setText(getString(R.string.DeleteAll), "", NaConfig.INSTANCE.getDefaultDeleteMenuDeleteAll().Bool(), true, true);
                } else if (position == deleteMenuCommonGroupsRow) {
                    cell.setText(getString(R.string.DoActionsInCommonGroups), "", NaConfig.INSTANCE.getDefaultDeleteMenuDoActionsInCommonGroups().Bool(), false, true);
                }
                cell.setPad(1);
                cell.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
            } else if (type == TYPE_INFO_PRIVACY) {
                TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                cell.setText(null);
                boolean bottom = position == menusDividerRow;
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
            if (position == buttonsHeaderRow || position == menusHeaderRow) {
                return TYPE_HEADER;
            }
            if (position == buttonsDividerRow || position == menusDividerRow) {
                return TYPE_INFO_PRIVACY;
            }
            if (position == bottomButtonRow) {
                return TYPE_SETTINGS;
            }
            if (position == actionBarButtonsGroupRow || position == chatMenuGroupRow
                    || position == messageMenuGroupRow || position == mediaViewerMenuGroupRow
                    || position == deleteMenuGroupRow) {
                return TYPE_EXPANDABLE_SWITCH;
            }
            if (groupHeaderFor(position) != -1) {
                return TYPE_ROUND_CHECK;
            }
            return TYPE_CHECK;
        }
    }
}
