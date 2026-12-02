package app.exteraless.settings;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.ThemeActivity;

import java.util.ArrayList;
import java.util.Arrays;

import app.exteraless.OpenExteraConfig;
import app.exteraless.chats.BotMetadataSyncHelper;
import app.exteraless.chats.ChatsConfig;
import app.exteraless.chats.ProfileInvisibleMetadata;
import app.exteraless.chats.WideChannelPostsPreviewCell;
import kotlin.Unit;
import tw.nekomimi.nekogram.config.ConfigItem;
import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;
import tw.nekomimi.nekogram.ui.PopupBuilder;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;

/**
 * Dedicated "Chat & Feed Settings" sub-screen for Chats settings:
 * Channel Feed & Forums, Plugins/Commands/Widgets, and Chat Styling & Extras.
 */
public class OpenExteraChatFeedSettingsActivity extends BaseNekoSettingsActivity {

    private static final int TYPE_WIDE_CHANNEL_PREVIEW = 200;

    private WideChannelPostsPreviewCell wideChannelPostsPreviewCell;

    // Channel Feed & Forums
    private int channelPostsHeaderRow;
    private int wideChannelPostsPreviewRow;
    private int wideChannelPostsRow;
    private int wideFeedPostsRow;
    private int feedInChatMenuRow;
    private int feedSettingsRow;
    private int channelPostsDividerRow;

    // Plugins, Commands & Widgets
    private int commandsHeaderRow;
    private int pluginCommandSuggestionsRow;
    private int pluginCommandPrefixesRow;
    private int customCommandsRow;
    private int autoRunWidgetsRow;
    private int commandsDividerRow;

    // Styling & Extras
    private int stylingHeaderRow;
    private int textAnimationRow;
    private int coloredTextRow;
    private int incomingMessageAnimationRow;
    private int outgoingMessageAnimationRow;
    private int customEmojiStatusRow;
    private int freeProfileAppearanceRow;
    private int botProfileSyncRow;
    private int chatSettingsRow;
    private int stylingDividerRow;

    @Override
    public boolean onFragmentCreate() {
        ChatsConfig.init();
        return super.onFragmentCreate();
    }

    @Override
    protected void updateRows() {
        super.updateRows();

        // 1. Channel Feed & Forums
        channelPostsHeaderRow = addRow("channelPostsHeader");
        wideChannelPostsPreviewRow = addRow("wideChannelPostsPreview");
        wideChannelPostsRow = addRow("wideChannelPosts");
        wideFeedPostsRow = addRow("wideFeedPosts");
        feedInChatMenuRow = addRow("feedInChatMenu");
        feedSettingsRow = addRow("feedSettings");
        channelPostsDividerRow = addRow();

        // 2. Plugins, Commands & Widgets
        commandsHeaderRow = addRow("commandsHeader");
        pluginCommandSuggestionsRow = addRow("pluginCommandSuggestions");
        pluginCommandPrefixesRow = OpenExteraConfig.pluginCommandSuggestions.Bool() ? addRow("pluginCommandPrefixes") : -1;
        customCommandsRow = OpenExteraConfig.pluginCommandSuggestions.Bool() ? addRow("customCommands") : -1;
        autoRunWidgetsRow = addRow("autoRunWidgets");
        commandsDividerRow = addRow();

        // 3. Styling & Extras
        stylingHeaderRow = addRow("stylingHeader");
        textAnimationRow = addRow("textAnimation");
        coloredTextRow = addRow("coloredText");
        incomingMessageAnimationRow = addRow("incomingMessageAnimation");
        outgoingMessageAnimationRow = addRow("outgoingMessageAnimation");
        customEmojiStatusRow = addRow("customEmojiStatus");
        freeProfileAppearanceRow = addRow("freeProfileAppearance");
        botProfileSyncRow = addRow("botProfileSync");
        chatSettingsRow = addRow("chatSettings");
        stylingDividerRow = addRow();
    }

    @Override
    protected String getActionBarTitle() {
        return getString(R.string.OEChatsChatFeedTitle);
    }

    @Override
    public int getSearchGuid() {
        return 24300;
    }

    @Override
    public int getSearchIcon() {
        return R.drawable.msg_discussion;
    }

    @Override
    public String getSearchPrefix() {
        return "OEChatFeed";
    }

    @Override
    protected String getKey() {
        return "exteraless_chat_feed";
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new ListAdapter(context);
    }

    @Override
    protected void onItemClick(View view, int position, float x, float y) {
        if (position == feedSettingsRow) {
            presentFragment(new app.exteraless.feed.ui.FeedChannelsActivity());
            return;
        } else if (position == customCommandsRow) {
            presentFragment(new app.exteraless.plugins.ui.CustomCommandsActivity());
            return;
        } else if (position == textAnimationRow) {
            presentFragment(new app.exteraless.chats.TextAnimationSettingsActivity());
            return;
        } else if (position == chatSettingsRow) {
            presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC));
            return;
        } else if (position == incomingMessageAnimationRow) {
            showOptions(view, messageAnimationOptions(), index -> {
                ChatsConfig.incomingMessageAnimation.setConfigInt(index);
                if (listAdapter != null) listAdapter.notifyItemChanged(position);
            });
            return;
        } else if (position == outgoingMessageAnimationRow) {
            showOptions(view, messageAnimationOptions(), index -> {
                ChatsConfig.outgoingMessageAnimation.setConfigInt(index);
                if (listAdapter != null) listAdapter.notifyItemChanged(position);
            });
            return;
        } else if (position == pluginCommandPrefixesRow) {
            showPluginCommandPrefixesDialog();
            return;
        } else if (position == customEmojiStatusRow || position == freeProfileAppearanceRow) {
            if (!OpenExteraConfig.botProfileSync.Bool()) {
                BulletinFactory.of(this).createErrorBulletin(getString(R.string.OEBotProfileSyncRequired)).show();
                return;
            }
        } else if (position == botProfileSyncRow) {
            handleBotProfileSyncClick(view);
            return;
        }

        ConfigItem item = configForRow(position);
        if (item == null) {
            return;
        }
        boolean next = item.toggleConfigBool();
        if (view instanceof TextCheckCell) {
            ((TextCheckCell) view).setChecked(next);
        }
        if (position == wideChannelPostsRow) {
            if (wideChannelPostsPreviewCell != null) {
                wideChannelPostsPreviewCell.setWide(next, true);
            }
            rebuildAll();
        } else if (position == pluginCommandSuggestionsRow) {
            reloadList();
        } else if (position == customEmojiStatusRow || position == freeProfileAppearanceRow) {
            ProfileInvisibleMetadata.resyncSelfMetadata(currentAccount, null);
        }
    }

    private ConfigItem configForRow(int position) {
        if (position == wideChannelPostsRow) return ChatsConfig.wideChannelPosts;
        if (position == wideFeedPostsRow) return ChatsConfig.wideFeedPosts;
        if (position == feedInChatMenuRow) return ChatsConfig.showFeedInChatMenu;
        if (position == pluginCommandSuggestionsRow) return OpenExteraConfig.pluginCommandSuggestions;
        if (position == autoRunWidgetsRow) return ChatsConfig.autoRunWidgets;
        if (position == coloredTextRow) return OpenExteraConfig.coloredText;
        if (position == customEmojiStatusRow) return OpenExteraConfig.customEmojiStatus;
        if (position == freeProfileAppearanceRow) return OpenExteraConfig.freeProfileAppearance;
        return null;
    }

    private void showPluginCommandPrefixesDialog() {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.OEPluginCommandPrefixes));
        final EditTextBoldCursor editText = new EditTextBoldCursor(getParentActivity());
        editText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        editText.setText(OpenExteraConfig.pluginCommandPrefixes());
        editText.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        editText.setHintColor(Theme.getColor(Theme.key_dialogTextHint));
        editText.setCursorColor(Theme.getColor(Theme.key_dialogTextBlack));
        FrameLayout frameLayout = new FrameLayout(getParentActivity());
        frameLayout.addView(editText, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP | Gravity.LEFT, 24, 8, 24, 0));
        builder.setView(frameLayout);
        builder.setPositiveButton(getString(R.string.OK), (dialogInterface, i) -> {
            String val = editText.getText().toString().trim();
            if (val.isEmpty()) {
                val = ".,!,$,?";
            }
            OpenExteraConfig.pluginCommandPrefixes.setConfigString(val);
            if (listAdapter != null && pluginCommandPrefixesRow != -1) {
                listAdapter.notifyItemChanged(pluginCommandPrefixesRow);
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void handleBotProfileSyncClick(View view) {
        boolean currentlyEnabled = OpenExteraConfig.botProfileSync.Bool();
        if (currentlyEnabled) {
            OpenExteraConfig.botProfileSync.setConfigBool(false);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(false);
            }
            if (listAdapter != null) {
                if (customEmojiStatusRow != -1) listAdapter.notifyItemChanged(customEmojiStatusRow);
                if (freeProfileAppearanceRow != -1) listAdapter.notifyItemChanged(freeProfileAppearanceRow);
            }
            ProfileInvisibleMetadata.resyncSelfMetadata(currentAccount, null);
            return;
        }
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog progressDialog = new AlertDialog(getParentActivity(), AlertDialog.ALERT_TYPE_SPINNER);
        progressDialog.setMessage(getString(R.string.OEBotProfileSyncProgress));
        progressDialog.setCanCancel(false);
        try {
            progressDialog.show();
        } catch (Exception ignored) {}

        BotMetadataSyncHelper.ensureBotReady(currentAccount, true, result -> {
            try {
                if (progressDialog.isShowing()) {
                    progressDialog.dismiss();
                }
            } catch (Exception ignored) {}

            if (result.getSuccess()) {
                OpenExteraConfig.botProfileSync.setConfigBool(true);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(true);
                } else if (listAdapter != null && botProfileSyncRow != -1) {
                    listAdapter.notifyItemChanged(botProfileSyncRow);
                }
                if (listAdapter != null) {
                    if (customEmojiStatusRow != -1) listAdapter.notifyItemChanged(customEmojiStatusRow);
                    if (freeProfileAppearanceRow != -1) listAdapter.notifyItemChanged(freeProfileAppearanceRow);
                }
                ProfileInvisibleMetadata.resyncSelfMetadata(currentAccount, null);
                String username = result.getBotUsername();
                if (!username.isEmpty()) {
                    BulletinFactory.of(this).createSuccessBulletin(
                            LocaleController.formatString(R.string.OEBotProfileSyncSuccess, username)
                    ).show();
                }
            } else {
                OpenExteraConfig.botProfileSync.setConfigBool(false);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(false);
                } else if (listAdapter != null && botProfileSyncRow != -1) {
                    listAdapter.notifyItemChanged(botProfileSyncRow);
                }
                if (getParentActivity() != null) {
                    AlertDialog.Builder errBuilder = new AlertDialog.Builder(getParentActivity(), resourcesProvider);
                    errBuilder.setTitle(getString(R.string.OEBotProfileSyncFailedTitle));
                    errBuilder.setMessage(result.formatUserMessage());
                    errBuilder.setPositiveButton(getString(R.string.OK), null);
                    showDialog(errBuilder.create());
                }
            }
            return Unit.INSTANCE;
        });
    }

    private CharSequence[] messageAnimationOptions() {
        return new CharSequence[]{
                getString(R.string.OEChatsMessageAnimDefault),
                getString(R.string.OEChatsMessageAnimNone),
                getString(R.string.OEChatsMessageAnimFade),
                getString(R.string.OEChatsMessageAnimSlide),
                getString(R.string.OEChatsMessageAnimScale),
                getString(R.string.OEChatsMessageAnimPop)
        };
    }

    private interface OnIndexSelected {
        void run(int index);
    }

    private void showOptions(View view, CharSequence[] options, OnIndexSelected onSelected) {
        PopupBuilder builder = new PopupBuilder(view);
        builder.setItems(new ArrayList<>(Arrays.asList(options)), (index, text) -> {
            onSelected.run(index);
            return Unit.INSTANCE;
        });
        builder.show();
    }

    private static int clampIndex(int value, int size) {
        return value >= 0 && value < size ? value : 0;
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
            if (viewType == TYPE_WIDE_CHANNEL_PREVIEW) {
                wideChannelPostsPreviewCell = new WideChannelPostsPreviewCell(mContext, OpenExteraChatFeedSettingsActivity.this);
                wideChannelPostsPreviewCell.setOnResized(() -> {
                    if (listView != null && !listView.getSelectorRect().isEmpty()) {
                        listView.updateSelector();
                    }
                });
                return new RecyclerListView.Holder(wideChannelPostsPreviewCell);
            }
            return super.onCreateViewHolder(parent, viewType);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            int type = holder.getItemViewType();
            if (type == TYPE_WIDE_CHANNEL_PREVIEW) {
                ((WideChannelPostsPreviewCell) holder.itemView)
                        .setWide(ChatsConfig.wideChannelPosts.Bool(), false);
            } else if (type == TYPE_HEADER) {
                HeaderCell cell = (HeaderCell) holder.itemView;
                if (position == channelPostsHeaderRow) {
                    cell.setText(getString(R.string.OEChatsChannelPosts));
                } else if (position == commandsHeaderRow) {
                    cell.setText(getString(R.string.OEBackupSectionPlugins));
                } else if (position == stylingHeaderRow) {
                    cell.setText(getString(R.string.OEChatsStylingExtrasHeader));
                }
            } else if (type == TYPE_TEXT) {
                TextCell cell = (TextCell) holder.itemView;
                if (position == feedSettingsRow) {
                    cell.setTextAndIcon(getString(R.string.FeedSettings), R.drawable.ic_feed, false);
                    cell.setSubtitle(getString(R.string.FeedChannelsInfo));
                } else if (position == chatSettingsRow) {
                    cell.setTextAndIcon(getString(R.string.OEChatsChatSettings), R.drawable.msg_discussion, false);
                    cell.setSubtitle(getString(R.string.OEChatsChatSettingsInfo));
                }
            } else if (type == TYPE_SETTINGS) {
                TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                if (position == pluginCommandPrefixesRow) {
                    cell.setTextAndValue(getString(R.string.OEPluginCommandPrefixes),
                            OpenExteraConfig.pluginCommandPrefixes(), true);
                } else if (position == customCommandsRow) {
                    int count = app.exteraless.plugins.PluginsController.getInstance().getCustomCommands().size();
                    cell.setTextAndValue(getString(R.string.CustomCommandsTitle),
                            count > 0 ? String.valueOf(count) : getString(R.string.CustomCommandsEmpty), true);
                } else if (position == textAnimationRow) {
                    cell.setTextAndValue(getString(R.string.OEChatsTextAnimation),
                            ChatsConfig.textAnimationEnabled.Bool() ? getString(R.string.NotificationsOn) : getString(R.string.NotificationsOff), true);
                } else if (position == incomingMessageAnimationRow) {
                    CharSequence[] options = messageAnimationOptions();
                    cell.setTextAndValue(getString(R.string.OEChatsIncomingMessageAnimation),
                            options[clampIndex(ChatsConfig.incomingMessageAnimation(), options.length)], true);
                } else if (position == outgoingMessageAnimationRow) {
                    CharSequence[] options = messageAnimationOptions();
                    cell.setTextAndValue(getString(R.string.OEChatsOutgoingMessageAnimation),
                            options[clampIndex(ChatsConfig.outgoingMessageAnimation(), options.length)], true);
                }
            } else if (type == TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                if (position == wideChannelPostsRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsWideChannelPosts), ChatsConfig.wideChannelPosts.Bool(), true);
                } else if (position == wideFeedPostsRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsWideFeedPosts), ChatsConfig.wideFeedPosts.Bool(), true);
                } else if (position == feedInChatMenuRow) {
                    cell.setTextAndCheck(getString(R.string.FeedInChatMenu), ChatsConfig.showFeedInChatMenu.Bool(), true);
                } else if (position == pluginCommandSuggestionsRow) {
                    cell.setTextAndCheck(getString(R.string.OEPluginCommandSuggestions), OpenExteraConfig.pluginCommandSuggestions.Bool(), true);
                } else if (position == autoRunWidgetsRow) {
                    cell.setTextAndCheck(getString(R.string.AutoRunWidgets), ChatsConfig.autoRunWidgets.Bool(), false);
                } else if (position == coloredTextRow) {
                    cell.setTextAndCheck(getString(R.string.OEColoredText), OpenExteraConfig.coloredText.Bool(), true);
                } else if (position == customEmojiStatusRow) {
                    cell.setTextAndCheck(getString(R.string.OECustomEmojiStatus),
                            OpenExteraConfig.botProfileSync.Bool() && OpenExteraConfig.customEmojiStatus.Bool(), true);
                } else if (position == freeProfileAppearanceRow) {
                    cell.setTextAndCheck(getString(R.string.OEFreeProfileAppearance),
                            OpenExteraConfig.botProfileSync.Bool() && OpenExteraConfig.freeProfileAppearance.Bool(), true);
                } else if (position == botProfileSyncRow) {
                    cell.setTextAndCheck(getString(R.string.OEBotProfileSync), OpenExteraConfig.botProfileSync.Bool(), true);
                }
            } else if (type == TYPE_INFO_PRIVACY) {
                TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                if (position == commandsDividerRow) {
                    cell.setText(getString(R.string.OEPluginCommandPrefixesInfo));
                } else if (position == stylingDividerRow) {
                    cell.setText(getString(R.string.OEBotProfileSyncInfo));
                } else {
                    cell.setText(null);
                }
                boolean bottom = position == stylingDividerRow;
                cell.setBackground(Theme.getThemedDrawable(mContext,
                        bottom ? R.drawable.greydivider_bottom : R.drawable.greydivider,
                        Theme.key_windowBackgroundGrayShadow));
            }
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int type = holder.getItemViewType();
            return type != TYPE_HEADER && type != TYPE_INFO_PRIVACY && type != TYPE_WIDE_CHANNEL_PREVIEW;
        }

        @Override
        public int getItemViewType(int position) {
            if (position == wideChannelPostsPreviewRow) {
                return TYPE_WIDE_CHANNEL_PREVIEW;
            }
            if (position == channelPostsHeaderRow || position == commandsHeaderRow || position == stylingHeaderRow) {
                return TYPE_HEADER;
            }
            if (position == channelPostsDividerRow || position == commandsDividerRow || position == stylingDividerRow) {
                return TYPE_INFO_PRIVACY;
            }
            if (position == feedSettingsRow || position == chatSettingsRow) {
                return TYPE_TEXT;
            }
            if (position == pluginCommandPrefixesRow || position == customCommandsRow
                    || position == textAnimationRow || position == incomingMessageAnimationRow
                    || position == outgoingMessageAnimationRow) {
                return TYPE_SETTINGS;
            }
            return TYPE_CHECK;
        }
    }
}
