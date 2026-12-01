package app.exteraless.player;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;
import org.telegram.messenger.LocaleController;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.media.audiofx.AudioEffect;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.text.InputType;
import android.text.TextUtils;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Cells.SlideIntChooseView;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextDetailSettingsCell;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.Switch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import app.exteraless.appearance.AppearanceConfig;
import app.exteraless.appearance.Md3AvatarShapes;
import app.exteraless.appearance.Md3AvatarShapesActivity;
import org.telegram.messenger.NotificationCenter;
import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;

public class PlayerSettingsActivity extends BaseNekoSettingsActivity {

    private int appearanceHeaderRow;
    private int bgStyleRow;
    private int colorStyleRow;
    private int monetPaletteRow;
    private int coverShapeRow;
    private int miniCoverShapeRow;
    private int swipeTrackRow;
    private int cropCoverRow;
    private int keepScreenOnRow;
    private int actionButtonsRow;
    private int seekbarWavyRow;
    private int seekbarWaveAmplitudeRow;
    private int seekbarWaveSpeedRow;
    private int miniPlayerWavyRow;
    private int seekbarThicknessRow;
    private int seekbarIndicatorRow;
    private int chatMediaSeekbarRow;
    private int classicPlayerSeekbarRow;
    private int mediaSeekbarStyleRow;
    private int mediaSeekbarIndicatorRow;
    private int appearanceMoreRow;
    private int appearanceShadowRow;

    private int lyricsHeaderRow;
    private int lyricsStyleRow;
    private int lyricsAudioRecognitionRow;
    private int songrecFetchCoverRow;
    private int songrecBackgroundRecognitionRow;
    private int lyricsExperimentalRow;
    private int lyricsSourcesRow;
    private int lyricsPriorityRow;
    private int lyricsTranslateRow;
    private int lyricsAlignmentRow;
    private int lyricsAutoscrollRow;
    private int lyricsTextSizeRow;
    private int lyricsMoreRow;
    private int lyricsShadowRow;

    private boolean appearanceMoreExpanded;
    private boolean lyricsMoreExpanded;

    private int audioHeaderRow;
    private int pauseOnMuteRow;
    private int resumeOnBluetoothRow;
    private int crossfadeRow;
    private int crossfadeDurationRow;
    private int playlistsRow;
    private int sleepTimerRow;
    private int audioShadowRow;

    @Override
    protected String getKey() {
        return "player_settings";
    }

    @Override
    protected String getActionBarTitle() {
        return getString(R.string.OEAppearancePlayerSettings);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listAdapter != null) {
            updateRows();
            listAdapter.notifyDataSetChanged();
        }
    }

    private static boolean isPlayerSeekbarWavy() {
        return AppearanceConfig.playerSeekbarStyle() != 1 && AppearanceConfig.playerWavy.Bool();
    }

    @Override
    protected void updateRows() {
        super.updateRows();

        // Appearance
        appearanceHeaderRow = addRow("appearanceHeader");
        bgStyleRow = addRow("bgStyle");
        colorStyleRow = addRow("colorStyle");
        monetPaletteRow = addRow("monetPalette");
        coverShapeRow = addRow("coverShape");
        miniCoverShapeRow = addRow("miniCoverShape");
        seekbarWavyRow = addRow("seekbarWavy");
        if (isPlayerSeekbarWavy()) {
            seekbarWaveAmplitudeRow = addRow("seekbarWaveAmplitude");
            seekbarWaveSpeedRow = addRow("seekbarWaveSpeed");
        } else {
            seekbarWaveAmplitudeRow = -1;
            seekbarWaveSpeedRow = -1;
        }
        seekbarThicknessRow = addRow("seekbarThickness");
        seekbarIndicatorRow = addRow("seekbarIndicator");
        appearanceMoreRow = addRow();
        if (appearanceMoreExpanded) {
            swipeTrackRow = addRow("swipeTrack");
            cropCoverRow = addRow("cropCover");
            keepScreenOnRow = addRow("keepScreenOn");
            actionButtonsRow = addRow("actionButtons");
            miniPlayerWavyRow = addRow("miniPlayerWavy");
            chatMediaSeekbarRow = addRow("chatMediaSeekbar");
            classicPlayerSeekbarRow = addRow("classicPlayerSeekbar");
            mediaSeekbarStyleRow = addRow("mediaSeekbarStyle");
            mediaSeekbarIndicatorRow = addRow("mediaSeekbarIndicator");
        } else {
            swipeTrackRow = cropCoverRow = keepScreenOnRow = actionButtonsRow = -1;
            miniPlayerWavyRow = chatMediaSeekbarRow = classicPlayerSeekbarRow = -1;
            mediaSeekbarStyleRow = mediaSeekbarIndicatorRow = -1;
        }
        appearanceShadowRow = addRow();

        // Lyrics
        lyricsHeaderRow = addRow("lyricsHeader");
        lyricsStyleRow = addRow("lyricsStyle");
        lyricsAudioRecognitionRow = addRow("lyricsAudioRecognition");
        lyricsSourcesRow = addRow("lyricsSources");
        lyricsTranslateRow = addRow("lyricsTranslate");
        lyricsAlignmentRow = addRow("lyricsAlignment");
        lyricsTextSizeRow = addRow("lyricsTextSize");
        lyricsMoreRow = addRow();
        if (lyricsMoreExpanded) {
            songrecFetchCoverRow = addRow("songrecFetchCover");
            songrecBackgroundRecognitionRow = addRow("songrecBackgroundRecognition");
            lyricsExperimentalRow = addRow("lyricsExperimental");
            lyricsPriorityRow = addRow("lyricsPriority");
            lyricsAutoscrollRow = addRow("lyricsAutoscroll");
        } else {
            songrecFetchCoverRow = songrecBackgroundRecognitionRow = -1;
            lyricsExperimentalRow = lyricsPriorityRow = lyricsAutoscrollRow = -1;
        }
        lyricsShadowRow = addRow();

        // Audio
        audioHeaderRow = addRow("audioHeader");
        pauseOnMuteRow = addRow("pauseOnMute");
        resumeOnBluetoothRow = addRow("resumeOnBluetooth");
        crossfadeRow = addRow("crossfade");
        crossfadeDurationRow = addRow("crossfadeDuration");
        playlistsRow = addRow("playlists");
        sleepTimerRow = addRow("sleepTimer");
        audioShadowRow = addRow();
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new ListAdapter(context);
    }

    @Override
    protected java.util.List<CollapsibleGroup> collapsibleGroups() {
        return java.util.Arrays.asList(
                new CollapsibleGroup(() -> appearanceMoreExpanded, expanded -> appearanceMoreExpanded = expanded),
                new CollapsibleGroup(() -> lyricsMoreExpanded, expanded -> lyricsMoreExpanded = expanded));
    }

    @Override
    protected void onItemClick(View view, int position, float x, float y) {
        if (position == appearanceMoreRow) {
            appearanceMoreExpanded = !appearanceMoreExpanded;
            updateRows();
            if (listAdapter != null) listAdapter.notifyDataSetChanged();
            return;
        } else if (position == lyricsMoreRow) {
            lyricsMoreExpanded = !lyricsMoreExpanded;
            updateRows();
            if (listAdapter != null) listAdapter.notifyDataSetChanged();
            return;
        }
        if (position == bgStyleRow) {
            CharSequence[] options = {
                    getString(R.string.OEAppearancePlayerBackgroundStyleTheme),
                    getString(R.string.OEAppearancePlayerBackgroundStyleBlur),
                    getString(R.string.OEAppearancePlayerBackgroundStyleGradient)
            };
            showSelector(getString(R.string.OEAppearancePlayerBackgroundStyle), options, which -> {
                AppearanceConfig.playerBackgroundStyle.setConfigInt(which);
                refreshPlayerUi();
                if (listAdapter != null) listAdapter.notifyItemChanged(bgStyleRow);
            });
        } else if (position == actionButtonsRow) {
            showActionButtonsDialog();
        } else if (position == seekbarWavyRow) {
            boolean nextVal = !isPlayerSeekbarWavy();
            AppearanceConfig.playerWavy.setConfigBool(nextVal);
            AppearanceConfig.playerSeekbarStyle.setConfigInt(nextVal ? 0 : 1);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(nextVal);
            }
            updateRows();
            if (listAdapter != null) listAdapter.notifyDataSetChanged();
            refreshPlayerUi();
        } else if (position == miniPlayerWavyRow) {
            boolean nextVal = !AppearanceConfig.playerMiniWavy();
            AppearanceConfig.playerMiniWavy.setConfigBool(nextVal);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(nextVal);
            }
            refreshPlayerUi();
        } else if (position == seekbarIndicatorRow) {
            CharSequence[] options = {
                    getString(R.string.OEPlayerSeekbarIndicatorDot),
                    getString(R.string.OEPlayerSeekbarIndicatorBar),
                    getString(R.string.OEPlayerSeekbarIndicatorNone)
            };
            showSelector(getString(R.string.OEPlayerSeekbarIndicator), options, which -> {
                AppearanceConfig.playerSeekbarIndicator.setConfigInt(which);
                if (listAdapter != null) listAdapter.notifyItemChanged(seekbarIndicatorRow);
            });
        } else if (position == chatMediaSeekbarRow) {
            boolean nextVal = !AppearanceConfig.chatMediaSeekbarEnabled();
            AppearanceConfig.chatMediaSeekbarEnabled.setConfigBool(nextVal);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(nextVal);
            }
            refreshPlayerUi();
        } else if (position == classicPlayerSeekbarRow) {
            boolean nextVal = !AppearanceConfig.classicPlayerSeekbarEnabled();
            AppearanceConfig.classicPlayerSeekbarEnabled.setConfigBool(nextVal);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(nextVal);
            }
            refreshPlayerUi();
        } else if (position == mediaSeekbarStyleRow) {
            CharSequence[] options = {
                    getString(R.string.OEAppearancePlayerSeekbarWavy),
                    getString(R.string.OEAppearancePlayerSeekbarStraight)
            };
            showSelector(getString(R.string.OEAppearancePlayerMediaSeekbarStyle), options, which -> {
                AppearanceConfig.mediaSeekbarStyle.setConfigInt(which);
                if (listAdapter != null) listAdapter.notifyItemChanged(mediaSeekbarStyleRow);
            });
        } else if (position == mediaSeekbarIndicatorRow) {
            CharSequence[] options = {
                    getString(R.string.OEPlayerSeekbarIndicatorBar),
                    getString(R.string.OEPlayerSeekbarIndicatorDot),
                    getString(R.string.OEPlayerSeekbarIndicatorNone)
            };
            showSelector(getString(R.string.OEAppearancePlayerMediaSeekbarIndicator), options, which -> {
                AppearanceConfig.mediaSeekbarIndicator.setConfigInt(which);
                if (listAdapter != null) listAdapter.notifyItemChanged(mediaSeekbarIndicatorRow);
            });
        } else if (position == pauseOnMuteRow) {
            boolean nextVal = !AppearanceConfig.playerPauseOnMute();
            AppearanceConfig.playerPauseOnMute.setConfigBool(nextVal);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(nextVal);
            }
        } else if (position == resumeOnBluetoothRow) {
            boolean nextVal = !AppearanceConfig.playerResumeOnBluetooth();
            AppearanceConfig.playerResumeOnBluetooth.setConfigBool(nextVal);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(nextVal);
            }
        } else if (position == lyricsAudioRecognitionRow) {
            boolean nextVal = !AppearanceConfig.playerLyricsAudioRecognition();
            AppearanceConfig.playerLyricsAudioRecognition.setConfigBool(nextVal);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(nextVal);
            }
            if (nextVal) preloadNow();
        } else if (position == songrecFetchCoverRow) {
            boolean nextVal = !AppearanceConfig.songrecFetchCover();
            AppearanceConfig.songrecFetchCover.setConfigBool(nextVal);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(nextVal);
            }
            if (nextVal) preloadNow();
            refreshPlayerUi();
        } else if (position == songrecBackgroundRecognitionRow) {
            boolean nextVal = !AppearanceConfig.songrecBackgroundRecognition();
            AppearanceConfig.songrecBackgroundRecognition.setConfigBool(nextVal);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(nextVal);
            }
            if (nextVal) preloadNow();
        } else if (position == colorStyleRow) {
            CharSequence[] options = {
                    getString(R.string.OEAppearancePlayerColorStyleCover),
                    getString(R.string.OEAppearancePlayerColorStyleTheme)
            };
            showSelector(getString(R.string.OEAppearancePlayerColorStyle), options, which -> {
                AppearanceConfig.playerColorStyle.setConfigInt(which);
                refreshPlayerUi();
                if (listAdapter != null) listAdapter.notifyItemChanged(colorStyleRow);
            });
        } else if (position == monetPaletteRow) {
            CharSequence[] options = {
                    getString(R.string.MonetPaletteFollowTheme),
                    getString(R.string.MonetPaletteTonalSpot),
                    getString(R.string.MonetPaletteNeutral),
                    getString(R.string.MonetPaletteVibrant),
                    getString(R.string.MonetPaletteExpressive),
                    getString(R.string.MonetPaletteRainbow),
                    getString(R.string.MonetPaletteFruitSalad),
                    getString(R.string.MonetPaletteMonochrome),
                    getString(R.string.MonetPaletteFidelity),
                    getString(R.string.MonetPaletteContent)
            };
            showSelector(getString(R.string.MonetPaletteHeader), options, which -> {
                int paletteVal = which - 1; // 0 -> -1 (FOLLOW_THEME), 1..9 -> 0..8
                AppearanceConfig.monetPaletteStyle.setConfigInt(paletteVal);
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    tw.nekomimi.nekogram.helpers.MonetHelper.invalidateCache();
                }
                refreshPlayerUi();
                if (listAdapter != null) listAdapter.notifyItemChanged(monetPaletteRow);
            });
        } else if (position == coverShapeRow) {
            CharSequence[] options = {
                    getString(R.string.OEAppearancePlayerCoverShapeDisabled),
                    getString(R.string.OEAppearancePlayerCoverShapeCycle),
                    getString(R.string.OEAppearancePlayerCoverShapeRandom),
                    getString(R.string.OEAppearancePlayerCoverShapeCustom)
            };
            showSelector(getString(R.string.OEAppearancePlayerCoverShape), options, which -> {
                if (which == 0) {
                    AppearanceConfig.playerCoverShape.setConfigInt(AppearanceConfig.COVER_SHAPE_DISABLED);
                    PlayerArt.clearTrackShapesCache();
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.audioInfoLoaded);
                    if (listAdapter != null) listAdapter.notifyItemChanged(coverShapeRow);
                } else if (which == 1) {
                    AppearanceConfig.playerCoverShape.setConfigInt(AppearanceConfig.COVER_SHAPE_CYCLE);
                    PlayerArt.clearTrackShapesCache();
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.audioInfoLoaded);
                    if (listAdapter != null) listAdapter.notifyItemChanged(coverShapeRow);
                } else if (which == 2) {
                    AppearanceConfig.playerCoverShape.setConfigInt(AppearanceConfig.COVER_SHAPE_RANDOM);
                    PlayerArt.clearTrackShapesCache();
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.audioInfoLoaded);
                    if (listAdapter != null) listAdapter.notifyItemChanged(coverShapeRow);
                } else if (which == 3) {
                    int currentShape = AppearanceConfig.playerCoverShape();
                    if (currentShape < 0) currentShape = 0;
                    Md3AvatarShapesActivity.openShapePicker(getContext(), getResourceProvider(), getString(R.string.OEAppearancePlayerCoverShape), currentShape, shapeId -> {
                        AppearanceConfig.playerCoverShape.setConfigInt(shapeId);
                        PlayerArt.clearTrackShapesCache();
                        NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.audioInfoLoaded);
                        if (listAdapter != null) listAdapter.notifyItemChanged(coverShapeRow);
                    });
                }
            });
        } else if (position == miniCoverShapeRow) {
            CharSequence[] options = {
                    getString(R.string.OEAppearancePlayerCoverShapeFollow),
                    getString(R.string.OEAppearancePlayerCoverShapeDisabled),
                    getString(R.string.OEAppearancePlayerCoverShapeCycle),
                    getString(R.string.OEAppearancePlayerCoverShapeRandom),
                    getString(R.string.OEAppearancePlayerCoverShapeCustom)
            };
            showSelector(getString(R.string.OEAppearancePlayerMiniCoverShape), options, which -> {
                if (which == 0) {
                    AppearanceConfig.playerMiniCoverShape.setConfigInt(AppearanceConfig.COVER_SHAPE_FOLLOW);
                    PlayerArt.clearTrackShapesCache();
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.audioInfoLoaded);
                    if (listAdapter != null) listAdapter.notifyItemChanged(miniCoverShapeRow);
                } else if (which == 1) {
                    AppearanceConfig.playerMiniCoverShape.setConfigInt(AppearanceConfig.COVER_SHAPE_DISABLED);
                    PlayerArt.clearTrackShapesCache();
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.audioInfoLoaded);
                    if (listAdapter != null) listAdapter.notifyItemChanged(miniCoverShapeRow);
                } else if (which == 2) {
                    AppearanceConfig.playerMiniCoverShape.setConfigInt(AppearanceConfig.COVER_SHAPE_CYCLE);
                    PlayerArt.clearTrackShapesCache();
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.audioInfoLoaded);
                    if (listAdapter != null) listAdapter.notifyItemChanged(miniCoverShapeRow);
                } else if (which == 3) {
                    AppearanceConfig.playerMiniCoverShape.setConfigInt(AppearanceConfig.COVER_SHAPE_RANDOM);
                    PlayerArt.clearTrackShapesCache();
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.audioInfoLoaded);
                    if (listAdapter != null) listAdapter.notifyItemChanged(miniCoverShapeRow);
                } else if (which == 4) {
                    int currentShape = AppearanceConfig.playerMiniCoverShape();
                    if (currentShape < 0) currentShape = 0;
                    Md3AvatarShapesActivity.openShapePicker(getContext(), getResourceProvider(), getString(R.string.OEAppearancePlayerMiniCoverShape), currentShape, shapeId -> {
                        AppearanceConfig.playerMiniCoverShape.setConfigInt(shapeId);
                        PlayerArt.clearTrackShapesCache();
                        NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.audioInfoLoaded);
                        if (listAdapter != null) listAdapter.notifyItemChanged(miniCoverShapeRow);
                    });
                }
            });
        } else if (position == swipeTrackRow) {
            AppearanceConfig.playerSwipeTrack.setConfigBool(!AppearanceConfig.playerSwipeTrack());
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(AppearanceConfig.playerSwipeTrack());
            }
        } else if (position == cropCoverRow) {
            AppearanceConfig.playerCropCover.setConfigBool(!AppearanceConfig.playerCropCover());
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(AppearanceConfig.playerCropCover());
            }
            refreshPlayerUi();
        } else if (position == keepScreenOnRow) {
            AppearanceConfig.playerKeepScreenOn.setConfigBool(!AppearanceConfig.playerKeepScreenOn());
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(AppearanceConfig.playerKeepScreenOn());
            }
        } else if (position == lyricsStyleRow) {
            showLyricsStyleDialog();
        } else if (position == lyricsExperimentalRow) {
            AppearanceConfig.playerLyricsExperimental.setConfigBool(!AppearanceConfig.playerLyricsExperimental());
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(AppearanceConfig.playerLyricsExperimental());
            }
            refreshPlayerUi();
        } else if (position == lyricsSourcesRow) {
            showLyricsSourcesDialog();
        } else if (position == lyricsPriorityRow) {
            showLyricsPriorityDialog();
        } else if (position == lyricsTranslateRow) {
            AppearanceConfig.playerLyricsTranslate.setConfigBool(!AppearanceConfig.playerLyricsTranslate());
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(AppearanceConfig.playerLyricsTranslate());
            }
            refreshPlayerUi();
        } else if (position == lyricsAlignmentRow) {
            CharSequence[] options = {
                    getString(R.string.OEAppearancePlayerLyricsAlignmentCenter),
                    getString(R.string.OEAppearancePlayerLyricsAlignmentLeft)
            };
            showSelector(getString(R.string.OEAppearancePlayerLyricsAlignment), options, which -> {
                AppearanceConfig.playerLyricsAlignment.setConfigInt(which);
                refreshPlayerUi();
                if (listAdapter != null) listAdapter.notifyItemChanged(lyricsAlignmentRow);
            });
        } else if (position == lyricsAutoscrollRow) {
            AppearanceConfig.playerLyricsAutoScroll.setConfigBool(!AppearanceConfig.playerLyricsAutoScroll());
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(AppearanceConfig.playerLyricsAutoScroll());
            }
            refreshPlayerUi();
        } else if (position == lyricsTextSizeRow) {
            CharSequence[] options = {
                    getString(R.string.OEAppearancePlayerLyricsTextSizeNormal),
                    getString(R.string.OEAppearancePlayerLyricsTextSizeLarge),
                    getString(R.string.OEAppearancePlayerLyricsTextSizeHuge)
            };
            showSelector(getString(R.string.OEAppearancePlayerLyricsTextSize), options, which -> {
                AppearanceConfig.playerLyricsTextSize.setConfigInt(which);
                refreshPlayerUi();
                if (listAdapter != null) listAdapter.notifyItemChanged(lyricsTextSizeRow);
            });
        } else if (position == crossfadeRow) {
            AppearanceConfig.playerCrossfade.setConfigBool(!AppearanceConfig.playerCrossfade());
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(AppearanceConfig.playerCrossfade());
            }
        } else if (position == crossfadeDurationRow) {
            showCrossfadeDurationDialog();
        } else if (position == playlistsRow) {
            LocalPlaylistsController.getInstance().showPlaylistsDialog(getParentActivity(), getResourceProvider());
        } else if (position == sleepTimerRow) {
            SleepTimer.showDialog(getContext(), getResourceProvider());
        }
    }

    private static final int TYPE_SLIDER = 101;

    private class ListAdapter extends BaseListAdapter {

        public ListAdapter(Context context) {
            super(context);
        }

        @Override
        protected boolean isSectionContent(int viewType) {
            if (viewType == TYPE_SLIDER || viewType == TYPE_COLLAPSIBLE_HEADER) {
                return true;
            }
            return super.isSectionContent(viewType);
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int type = holder.getItemViewType();
            return type == TYPE_CHECK || type == TYPE_SETTINGS || type == TYPE_DETAIL_SETTINGS || type == TYPE_COLLAPSIBLE_HEADER || super.isEnabled(holder);
        }

        @Override
        public int getItemViewType(int position) {
            if (position == appearanceHeaderRow || position == lyricsHeaderRow || position == audioHeaderRow) {
                return TYPE_HEADER;
            } else if (position == appearanceMoreRow || position == lyricsMoreRow) {
                return TYPE_COLLAPSIBLE_HEADER;
            } else if (position == lyricsStyleRow) {
                return TYPE_DETAIL_SETTINGS;
            } else if (position == seekbarThicknessRow || position == seekbarWaveAmplitudeRow || position == seekbarWaveSpeedRow) {
                return TYPE_SLIDER;
            } else if (position == swipeTrackRow || position == cropCoverRow || position == keepScreenOnRow
                    || position == seekbarWavyRow || position == miniPlayerWavyRow || position == chatMediaSeekbarRow || position == classicPlayerSeekbarRow
                    || position == pauseOnMuteRow || position == resumeOnBluetoothRow
                    || position == lyricsAudioRecognitionRow || position == songrecFetchCoverRow || position == songrecBackgroundRecognitionRow || position == lyricsExperimentalRow
                    || position == lyricsTranslateRow || position == lyricsAutoscrollRow || position == crossfadeRow) {
                return TYPE_CHECK;
            } else if (position == bgStyleRow || position == colorStyleRow || position == monetPaletteRow || position == coverShapeRow || position == miniCoverShapeRow
                    || position == actionButtonsRow || position == seekbarIndicatorRow || position == mediaSeekbarStyleRow || position == mediaSeekbarIndicatorRow
                    || position == lyricsSourcesRow || position == lyricsPriorityRow || position == lyricsAlignmentRow
                    || position == lyricsTextSizeRow || position == crossfadeDurationRow || position == playlistsRow || position == sleepTimerRow) {
                return TYPE_SETTINGS;
            } else if (position == appearanceShadowRow || position == lyricsShadowRow || position == audioShadowRow) {
                return TYPE_SHADOW;
            }
            return TYPE_SETTINGS;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == TYPE_SLIDER) {
                SlideIntChooseView cell = new SlideIntChooseView(mContext, getResourceProvider());
                cell.setLayoutParams(new RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT));
                return new RecyclerListView.Holder(cell);
            }
            return super.onCreateViewHolder(parent, viewType);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position, boolean partial) {
            int type = holder.getItemViewType();
            if (type == TYPE_COLLAPSIBLE_HEADER) {
                tw.nekomimi.nekogram.ui.cells.CollapsibleHeaderCell cell = (tw.nekomimi.nekogram.ui.cells.CollapsibleHeaderCell) holder.itemView;
                if (position == appearanceMoreRow) {
                    cell.set(getString(R.string.OEAppearancePlayerAppearanceMore), appearanceMoreExpanded);
                } else if (position == lyricsMoreRow) {
                    cell.set(getString(R.string.OEAppearancePlayerLyricsMore), lyricsMoreExpanded);
                }
            } else if (type == TYPE_SLIDER) {
                if (position == seekbarThicknessRow) {
                    SlideIntChooseView cell = (SlideIntChooseView) holder.itemView;
                    SlideIntChooseView.Options options = SlideIntChooseView.Options.make(0, 2, 16, val -> val + " dp");
                    String thickLabel = getString(R.string.OEPlayerSeekbarThickness);
                    options.toString = (typ, val) -> typ == 0 ? (thickLabel + ": " + val + " dp") : (val + " dp");
                    cell.setLabel(thickLabel);
                    cell.set(AppearanceConfig.playerSeekbarThickness(), options, newValue -> {
                        AppearanceConfig.playerSeekbarThickness.setConfigInt(newValue);
                        refreshPlayerUi();
                    });
                } else if (position == seekbarWaveAmplitudeRow) {
                    SlideIntChooseView cell = (SlideIntChooseView) holder.itemView;
                    SlideIntChooseView.Options options = SlideIntChooseView.Options.make(0, 1, 16, val -> val + " dp");
                    options.toString = (typ, val) -> typ == 0 ? (getString(R.string.OEPlayerWaveAmplitude) + ": " + val + " dp") : (val + " dp");
                    cell.setLabel(getString(R.string.OEPlayerWaveAmplitude));
                    cell.set(AppearanceConfig.playerWaveAmplitude(), options, newValue -> {
                        AppearanceConfig.playerWaveAmplitude.setConfigInt(newValue);
                        refreshPlayerUi();
                    });
                } else if (position == seekbarWaveSpeedRow) {
                    SlideIntChooseView cell = (SlideIntChooseView) holder.itemView;
                    SlideIntChooseView.Options options = SlideIntChooseView.Options.make(0, 1, 20, String::valueOf);
                    options.toString = (typ, val) -> typ == 0 ? (getString(R.string.OEPlayerWaveSpeed) + ": " + val) : String.valueOf(val);
                    cell.setLabel(getString(R.string.OEPlayerWaveSpeed));
                    cell.set(AppearanceConfig.playerWaveSpeed(), options, newValue -> {
                        AppearanceConfig.playerWaveSpeed.setConfigInt(newValue);
                        refreshPlayerUi();
                    });
                }
            } else if (type == TYPE_HEADER) {
                HeaderCell cell = (HeaderCell) holder.itemView;
                if (position == appearanceHeaderRow) {
                    cell.setText(getString(R.string.OEAppearancePlayerAppearanceHeader));
                } else if (position == lyricsHeaderRow) {
                    cell.setText(getString(R.string.OEAppearancePlayerLyricsHeader));
                } else if (position == audioHeaderRow) {
                    cell.setText(getString(R.string.OEAppearancePlayerAudioHeader));
                }
            } else if (type == TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                if (position == swipeTrackRow) {
                    cell.setTextAndCheck(getString(R.string.OEAppearancePlayerSwipeTrack), AppearanceConfig.playerSwipeTrack(), true);
                } else if (position == cropCoverRow) {
                    cell.setTextAndCheck(getString(R.string.OEAppearancePlayerCropCover), AppearanceConfig.playerCropCover(), true);
                } else if (position == keepScreenOnRow) {
                    cell.setTextAndCheck(getString(R.string.OEAppearancePlayerKeepScreenOn), AppearanceConfig.playerKeepScreenOn(), false);
                } else if (position == seekbarWavyRow) {
                    cell.setTextAndCheck(getString(R.string.OEPlayerShowWave), isPlayerSeekbarWavy(), true);
                } else if (position == miniPlayerWavyRow) {
                    cell.setTextAndCheck(getString(R.string.OEPlayerMiniWavy), AppearanceConfig.playerMiniWavy(), true);
                } else if (position == chatMediaSeekbarRow) {
                    cell.setTextAndValueAndCheck(getString(R.string.OEAppearancePlayerChatSeekbar), getString(R.string.OEAppearancePlayerChatSeekbarDesc), AppearanceConfig.chatMediaSeekbarEnabled(), true, true);
                } else if (position == classicPlayerSeekbarRow) {
                    cell.setTextAndValueAndCheck(getString(R.string.OEAppearancePlayerClassicSeekbar), getString(R.string.OEAppearancePlayerClassicSeekbarDesc), AppearanceConfig.classicPlayerSeekbarEnabled(), true, true);
                } else if (position == pauseOnMuteRow) {
                    cell.setTextAndCheck(getString(R.string.OEAppearancePlayerPauseOnMute), AppearanceConfig.playerPauseOnMute(), true);
                } else if (position == resumeOnBluetoothRow) {
                    cell.setTextAndCheck(getString(R.string.OEAppearancePlayerResumeOnBluetooth), AppearanceConfig.playerResumeOnBluetooth(), true);
                } else if (position == lyricsAudioRecognitionRow) {
                    cell.setTextAndValueAndCheck(getString(R.string.OEAppearancePlayerLyricsAudioRecognition), getString(R.string.OEAppearancePlayerLyricsAudioRecognitionDesc), AppearanceConfig.playerLyricsAudioRecognition(), true, true);
                } else if (position == songrecFetchCoverRow) {
                    cell.setTextAndValueAndCheck(getString(R.string.OEAppearanceSongrecFetchCover), getString(R.string.OEAppearanceSongrecFetchCoverDesc), AppearanceConfig.songrecFetchCover(), true, true);
                } else if (position == songrecBackgroundRecognitionRow) {
                    cell.setTextAndValueAndCheck(getString(R.string.OEAppearanceSongrecBackgroundRecognition), getString(R.string.OEAppearanceSongrecBackgroundRecognitionDesc), AppearanceConfig.songrecBackgroundRecognition(), true, true);
                } else if (position == lyricsExperimentalRow) {
                    cell.setTextAndCheck(getString(R.string.OEAppearancePlayerLyricsExperimental), AppearanceConfig.playerLyricsExperimental(), true);
                } else if (position == lyricsTranslateRow) {
                    cell.setTextAndValueAndCheck(getString(R.string.OEAppearancePlayerLyricsTranslate), getString(R.string.OEAppearancePlayerLyricsTranslateDesc), AppearanceConfig.playerLyricsTranslate(), true, true);
                } else if (position == lyricsAutoscrollRow) {
                    cell.setTextAndCheck(getString(R.string.OEAppearancePlayerLyricsAutoScroll), AppearanceConfig.playerLyricsAutoScroll(), true);
                } else if (position == crossfadeRow) {
                    cell.setTextAndValueAndCheck(getString(R.string.OEAppearancePlayerCrossfade), getString(R.string.OEAppearancePlayerCrossfadeDesc), AppearanceConfig.playerCrossfade(), true, true);
                }
            } else if (type == TYPE_SETTINGS) {
                TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                cell.setIcon(0);
                if (position == bgStyleRow) {
                    int bgStyle = AppearanceConfig.playerBackgroundStyle();
                    String bgStyleName = bgStyle == 1 ? getString(R.string.OEAppearancePlayerBackgroundStyleBlur) : bgStyle == 2 ? getString(R.string.OEAppearancePlayerBackgroundStyleGradient) : getString(R.string.OEAppearancePlayerBackgroundStyleTheme);
                    cell.setTextAndValue(getString(R.string.OEAppearancePlayerBackgroundStyle), bgStyleName, true);
                } else if (position == actionButtonsRow) {
                    String active = AppearanceConfig.playerActionButtons();
                    String[] parts = (active != null && !active.isEmpty()) ? active.split(",") : new String[]{"speed", "lyrics", "playlist", "sleep", "queue"};
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < parts.length; i++) {
                        if (i > 0) sb.append(", ");
                        String a = parts[i].trim();
                        if ("speed".equals(a)) sb.append(getString(R.string.OEPlayerSpeed));
                        else if ("lyrics".equals(a)) sb.append(getString(R.string.OEPlayerLyrics));
                        else if ("playlist".equals(a)) sb.append(getString(R.string.AudioAddToPlaylist));
                        else if ("sleep".equals(a)) sb.append(getString(R.string.OEAppearancePlayerSleepTimer));
                        else if ("queue".equals(a)) sb.append(getString(R.string.OEPlayerQueue));
                        else if ("share".equals(a)) sb.append(getString(R.string.Forward));
                        else if ("like".equals(a)) sb.append(getString(R.string.AudioSaveToMyProfile));
                    }
                    cell.setTextAndValue(getString(R.string.OEPlayerActionButtons), sb.toString(), true);
                } else if (position == seekbarIndicatorRow) {
                    int ind = AppearanceConfig.playerSeekbarIndicator();
                    String indName = ind == 1 ? getString(R.string.OEPlayerSeekbarIndicatorBar) : ind == 2 ? getString(R.string.OEPlayerSeekbarIndicatorNone) : getString(R.string.OEPlayerSeekbarIndicatorDot);
                    cell.setTextAndValue(getString(R.string.OEPlayerSeekbarIndicator), indName, true);
                } else if (position == mediaSeekbarStyleRow) {
                    int style = AppearanceConfig.mediaSeekbarStyle();
                    String styleName = style == 1 ? getString(R.string.OEAppearancePlayerSeekbarStraight) : getString(R.string.OEAppearancePlayerSeekbarWavy);
                    cell.setTextAndValue(getString(R.string.OEAppearancePlayerMediaSeekbarStyle), styleName, true);
                } else if (position == mediaSeekbarIndicatorRow) {
                    int ind = AppearanceConfig.mediaSeekbarIndicator();
                    String indName = ind == 1 ? getString(R.string.OEPlayerSeekbarIndicatorDot) : ind == 2 ? getString(R.string.OEPlayerSeekbarIndicatorNone) : getString(R.string.OEPlayerSeekbarIndicatorBar);
                    cell.setTextAndValue(getString(R.string.OEAppearancePlayerMediaSeekbarIndicator), indName, false);
                } else if (position == colorStyleRow) {
                    int colorStyle = AppearanceConfig.playerColorStyle();
                    String colorName = colorStyle == 1 ? getString(R.string.OEAppearancePlayerColorStyleTheme) : getString(R.string.OEAppearancePlayerColorStyleCover);
                    cell.setTextAndValue(getString(R.string.OEAppearancePlayerColorStyle), colorName, true);
                } else if (position == monetPaletteRow) {
                    int p = AppearanceConfig.monetPaletteStyle();
                    int resId;
                    switch (p) {
                        case AppearanceConfig.MONET_PALETTE_FOLLOW_THEME: resId = R.string.MonetPaletteFollowTheme; break;
                        case AppearanceConfig.MONET_PALETTE_NEUTRAL: resId = R.string.MonetPaletteNeutral; break;
                        case AppearanceConfig.MONET_PALETTE_VIBRANT: resId = R.string.MonetPaletteVibrant; break;
                        case AppearanceConfig.MONET_PALETTE_EXPRESSIVE: resId = R.string.MonetPaletteExpressive; break;
                        case AppearanceConfig.MONET_PALETTE_RAINBOW: resId = R.string.MonetPaletteRainbow; break;
                        case AppearanceConfig.MONET_PALETTE_FRUIT_SALAD: resId = R.string.MonetPaletteFruitSalad; break;
                        case AppearanceConfig.MONET_PALETTE_MONOCHROME: resId = R.string.MonetPaletteMonochrome; break;
                        case AppearanceConfig.MONET_PALETTE_FIDELITY: resId = R.string.MonetPaletteFidelity; break;
                        case AppearanceConfig.MONET_PALETTE_CONTENT: resId = R.string.MonetPaletteContent; break;
                        default: resId = R.string.MonetPaletteTonalSpot; break;
                    }
                    cell.setTextAndValue(getString(R.string.MonetPaletteHeader), getString(resId), true);
                } else if (position == coverShapeRow) {
                    int shapeMode = AppearanceConfig.playerCoverShape();
                    String shapeStr;
                    if (shapeMode == AppearanceConfig.COVER_SHAPE_DISABLED) {
                        shapeStr = getString(R.string.OEAppearancePlayerCoverShapeDisabled);
                    } else if (shapeMode == AppearanceConfig.COVER_SHAPE_CYCLE) {
                        shapeStr = getString(R.string.OEAppearancePlayerCoverShapeCycle);
                    } else if (shapeMode == AppearanceConfig.COVER_SHAPE_RANDOM) {
                        shapeStr = getString(R.string.OEAppearancePlayerCoverShapeRandom);
                    } else if (shapeMode >= 0 && shapeMode < Md3AvatarShapes.SHAPE_NAMES.length) {
                        shapeStr = Md3AvatarShapes.SHAPE_NAMES[shapeMode];
                    } else {
                        shapeStr = getString(R.string.OEAppearancePlayerCoverShapeCycle);
                    }
                    cell.setTextAndValue(getString(R.string.OEAppearancePlayerCoverShape), shapeStr, true);
                } else if (position == miniCoverShapeRow) {
                    int shapeMode = AppearanceConfig.playerMiniCoverShape();
                    String shapeStr;
                    if (shapeMode == AppearanceConfig.COVER_SHAPE_FOLLOW) {
                        shapeStr = getString(R.string.OEAppearancePlayerCoverShapeFollow);
                    } else if (shapeMode == AppearanceConfig.COVER_SHAPE_DISABLED) {
                        shapeStr = getString(R.string.OEAppearancePlayerCoverShapeDisabled);
                    } else if (shapeMode == AppearanceConfig.COVER_SHAPE_CYCLE) {
                        shapeStr = getString(R.string.OEAppearancePlayerCoverShapeCycle);
                    } else if (shapeMode == AppearanceConfig.COVER_SHAPE_RANDOM) {
                        shapeStr = getString(R.string.OEAppearancePlayerCoverShapeRandom);
                    } else if (shapeMode >= 0 && shapeMode < Md3AvatarShapes.SHAPE_NAMES.length) {
                        shapeStr = Md3AvatarShapes.SHAPE_NAMES[shapeMode];
                    } else {
                        shapeStr = getString(R.string.OEAppearancePlayerCoverShapeFollow);
                    }
                    cell.setTextAndValue(getString(R.string.OEAppearancePlayerMiniCoverShape), shapeStr, true);
                } else if (position == lyricsSourcesRow) {
                    cell.setTextAndValue(getString(R.string.OEAppearancePlayerLyricsSources), getString(R.string.OEAppearancePlayerLyricsSourcesDesc), true);
                } else if (position == lyricsPriorityRow) {
                    cell.setTextAndValue(getString(R.string.OEAppearancePlayerLyricsPriority), getString(R.string.OEAppearancePlayerLyricsPriorityDesc), true);
                } else if (position == lyricsAlignmentRow) {
                    int alignMode = AppearanceConfig.playerLyricsAlignment();
                    String alignName = alignMode == 0 ? getString(R.string.OEAppearancePlayerLyricsAlignmentCenter) : getString(R.string.OEAppearancePlayerLyricsAlignmentLeft);
                    cell.setTextAndValue(getString(R.string.OEAppearancePlayerLyricsAlignment), alignName, true);
                } else if (position == lyricsTextSizeRow) {
                    int textSizeMode = AppearanceConfig.playerLyricsTextSize();
                    String textSizeName = textSizeMode == 0 ? getString(R.string.OEAppearancePlayerLyricsTextSizeNormal) : textSizeMode == 2 ? getString(R.string.OEAppearancePlayerLyricsTextSizeHuge) : getString(R.string.OEAppearancePlayerLyricsTextSizeLarge);
                    cell.setTextAndValue(getString(R.string.OEAppearancePlayerLyricsTextSize), textSizeName, false);
                } else if (position == crossfadeDurationRow) {
                    int fadeIn = AppearanceConfig.playerCrossfadeFadeInDuration();
                    int fadeOut = AppearanceConfig.playerCrossfadeFadeOutDuration();
                    String summary = org.telegram.messenger.LocaleController.formatPluralString("Seconds", fadeIn) + " · " + org.telegram.messenger.LocaleController.formatPluralString("Seconds", fadeOut);
                    cell.setTextAndValue(getString(R.string.OEAppearancePlayerCrossfadeDuration), summary, true);
                } else if (position == playlistsRow) {
                    cell.setTextAndValue(getString(R.string.OEPlayerLocalPlaylists), getString(R.string.OEPlayerLocalPlaylistsDesc), true);
                } else if (position == sleepTimerRow) {
                    SleepTimer timer = SleepTimer.getInstance();
                    String timerStatus = timer.isRunning() ? timer.getFormattedRemaining() : getString(R.string.OEAppearancePlayerSleepTimerOff);
                    cell.setTextAndValue(getString(R.string.OEAppearancePlayerSleepTimer), timerStatus, true);
                }
            } else if (type == TYPE_DETAIL_SETTINGS) {
                TextDetailSettingsCell cell = (TextDetailSettingsCell) holder.itemView;
                if (position == lyricsStyleRow) {
                    cell.setMultilineDetail(true);
                    String styleName = PlayerStyle.isExpressiveLyrics()
                            ? getString(R.string.OEAppearancePlayerLyricsStyleExpressive)
                            : getString(R.string.OEAppearancePlayerLyricsStyleStandard);
                    String detail = styleName + " · " + getString(R.string.OEAppearancePlayerLyricsStyleDesc);
                    cell.setTextAndValue(getString(R.string.OEAppearancePlayerLyricsStyle), detail, true);
                }
            }
        }
    }

    private void showLyricsStyleDialog() {
        if (getContext() == null) return;
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), getResourceProvider());
        builder.setTitle(getString(R.string.OEAppearancePlayerLyricsStyle));

        LinearLayout container = new LinearLayout(getContext());
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(20), dp(4), dp(20), dp(8));

        TextView descView = new TextView(getContext());
        descView.setText(getString(R.string.OEAppearancePlayerLyricsStyleDesc));
        descView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        descView.setLineSpacing(0, 1.2f);
        descView.setTextColor(Theme.getColor(Theme.key_dialogTextGray2, getResourceProvider()));
        descView.setPadding(dp(4), 0, dp(4), dp(12));
        container.addView(descView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        int currentStyle = PlayerStyle.lyricsStyle();
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton, getResourceProvider());
        int textColor = Theme.getColor(Theme.key_dialogTextBlack, getResourceProvider());
        boolean isDark = Theme.isCurrentThemeDark();
        String[] labels = {
                getString(R.string.OEAppearancePlayerLyricsStyleStandard),
                getString(R.string.OEAppearancePlayerLyricsStyleExpressive)
        };
        int[] values = {
                PlayerStyle.LYRICS_STYLE_STANDARD,
                PlayerStyle.LYRICS_STYLE_EXPRESSIVE
        };

        final AlertDialog[] dialogRef = new AlertDialog[1];
        for (int i = 0; i < labels.length; i++) {
            final int styleValue = values[i];
            boolean selected = currentStyle == styleValue;
            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            int rowBgColor = selected
                    ? ColorUtils.setAlphaComponent(accent, isDark ? 44 : 28)
                    : Theme.multAlpha(textColor, 0.05f);
            row.setBackground(Theme.createSimpleSelectorRoundRectDrawable(dp(14), rowBgColor, Theme.multAlpha(accent, 0.16f)));

            TextView label = new TextView(getContext());
            label.setText(labels[i]);
            label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            if (selected) {
                label.setTypeface(AndroidUtilities.bold());
            }
            label.setTextColor(selected ? accent : textColor);
            row.addView(label, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            if (selected) {
                TextView check = new TextView(getContext());
                check.setText("✓");
                check.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
                check.setTypeface(AndroidUtilities.bold());
                check.setTextColor(accent);
                check.setPadding(dp(8), 0, 0, 0);
                row.addView(check, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            }

            row.setOnClickListener(v -> {
                AppearanceConfig.playerLyricsStyle.setConfigInt(styleValue);
                refreshPlayerUi();
                if (listAdapter != null) {
                    listAdapter.notifyItemChanged(lyricsStyleRow);
                }
                if (dialogRef[0] != null) {
                    dialogRef[0].dismiss();
                }
            });

            LinearLayout.LayoutParams rowLp = LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, i == 0 ? 0 : 6, 0, 0);
            container.addView(row, rowLp);
        }

        builder.setView(container);
        builder.setNegativeButton(getString(R.string.Cancel), null);
        dialogRef[0] = builder.create();
        showDialog(dialogRef[0]);
    }

    private void showLyricsSourcesDialog() {
        if (getContext() == null) return;
        android.app.Dialog dialog = new android.app.Dialog(getContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(getContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(20), dp(20), dp(16));

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(24));
        bg.setColor(Theme.getColor(Theme.key_dialogBackground));
        root.setBackground(bg);

        TextView title = new TextView(getContext());
        title.setText(getString(R.string.OEAppearancePlayerLyricsSources));
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        title.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        title.setTypeface(AndroidUtilities.bold());
        title.setPadding(0, 0, 0, dp(14));
        root.addView(title);

        ScrollView scroll = new ScrollView(getContext());
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout container = new LinearLayout(getContext());
        container.setOrientation(LinearLayout.VERTICAL);

        addSourceToggle(container, getString(R.string.OEAppearancePlayerLyricsProviderLrcLib), getString(R.string.OEAppearancePlayerLyricsProviderLrcLibDesc), AppearanceConfig.playerLyricsLrcLib(), val -> {
            AppearanceConfig.playerLyricsLrcLib.setConfigBool(val);
        });

        addSourceToggle(container, getString(R.string.OEAppearancePlayerLyricsProviderKuGou), getString(R.string.OEAppearancePlayerLyricsProviderKuGouDesc), AppearanceConfig.playerLyricsKuGou(), val -> {
            AppearanceConfig.playerLyricsKuGou.setConfigBool(val);
        });

        addSourceToggle(container, getString(R.string.OEAppearancePlayerLyricsProviderBetterLyrics), getString(R.string.OEAppearancePlayerLyricsProviderBetterLyricsDesc), AppearanceConfig.playerLyricsBetterLyrics(), val -> {
            AppearanceConfig.playerLyricsBetterLyrics.setConfigBool(val);
        });

        addSourceToggle(container, getString(R.string.OEAppearancePlayerLyricsProviderPaxsenix), getString(R.string.OEAppearancePlayerLyricsProviderPaxsenixDesc), AppearanceConfig.playerLyricsPaxsenix(), val -> {
            AppearanceConfig.playerLyricsPaxsenix.setConfigBool(val);
        });

        addSourceToggle(container, getString(R.string.OEAppearancePlayerLyricsProviderLyricsPlus), getString(R.string.OEAppearancePlayerLyricsProviderLyricsPlusDesc), AppearanceConfig.playerLyricsLyricsPlus(), val -> {
            AppearanceConfig.playerLyricsLyricsPlus.setConfigBool(val);
        });

        addSourceToggle(container, getString(R.string.OEAppearancePlayerLyricsProviderZemer), getString(R.string.OEAppearancePlayerLyricsProviderZemerDesc), AppearanceConfig.playerLyricsZemer(), val -> {
            AppearanceConfig.playerLyricsZemer.setConfigBool(val);
        });

        TextView note = new TextView(getContext());
        note.setText(getString(R.string.OEAppearancePlayerLyricsNote));
        note.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        note.setTextColor(Theme.getColor(Theme.key_dialogTextGray2));
        note.setPadding(0, dp(14), 0, dp(14));
        container.addView(note);

        scroll.addView(container);
        root.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView closeBtn = new TextView(getContext());
        closeBtn.setText(getString(R.string.Close));
        closeBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        closeBtn.setTextColor(accent != 0 ? accent : 0xff00d2b4);
        closeBtn.setGravity(Gravity.RIGHT);
        closeBtn.setPadding(dp(16), dp(12), dp(12), dp(8));
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        root.addView(closeBtn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int dialogWidth = Math.min(AndroidUtilities.displaySize.x - dp(32), dp(350));
            dialog.getWindow().setLayout(dialogWidth, dp(500));
        }
        dialog.show();
    }

    private void addSourceToggle(LinearLayout parent, String name, String desc, boolean checked, Utilities.Callback<Boolean> onToggle) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), dp(4), dp(10));

        LinearLayout textCol = new LinearLayout(getContext());
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView nameView = new TextView(getContext());
        nameView.setText(name);
        nameView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        nameView.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        textCol.addView(nameView);

        TextView descView = new TextView(getContext());
        descView.setText(desc);
        descView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        descView.setTextColor(Theme.getColor(Theme.key_dialogTextGray2));
        textCol.addView(descView);

        row.addView(textCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(getContext());
        sw.setChecked(checked, false);
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        swLp.leftMargin = dp(14);
        swLp.rightMargin = dp(4);
        row.addView(sw, swLp);

        row.setOnClickListener(v -> {
            boolean next = !sw.isChecked();
            sw.setChecked(next, true);
            onToggle.run(next);
        });

        parent.addView(row);
    }

    private void showLyricsPriorityDialog() {
        if (getContext() == null) return;
        android.app.Dialog dialog = new android.app.Dialog(getContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(getContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(20), dp(20), dp(16));

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(24));
        bg.setColor(Theme.getColor(Theme.key_dialogBackground));
        root.setBackground(bg);

        TextView title = new TextView(getContext());
        title.setText(getString(R.string.OEAppearancePlayerLyricsPriority));
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        title.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        title.setTypeface(AndroidUtilities.bold());
        root.addView(title);

        TextView desc = new TextView(getContext());
        desc.setText(getString(R.string.OEAppearancePlayerLyricsPriorityDesc));
        desc.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        desc.setTextColor(Theme.getColor(Theme.key_dialogTextGray2));
        desc.setPadding(0, dp(4), 0, dp(12));
        root.addView(desc);

        String currentOrder = AppearanceConfig.playerLyricsProviderOrder();
        final List<String> list = new ArrayList<>();
        for (String s : currentOrder.split(",")) {
            String trimmed = s.trim();
            if (!trimmed.isEmpty()) {
                list.add(trimmed);
            }
        }

        RecyclerView recycler = new RecyclerView(getContext());
        recycler.setLayoutManager(new LinearLayoutManager(getContext()));
        recycler.setOverScrollMode(View.OVER_SCROLL_NEVER);

        class PriorityViewHolder extends RecyclerView.ViewHolder {
            final TextView number;
            final TextView name;
            final ImageView handle;

            PriorityViewHolder(View itemView) {
                super(itemView);
                number = itemView.findViewById(1);
                name = itemView.findViewById(2);
                handle = itemView.findViewById(3);
            }
        }

        final ItemTouchHelper[] touchHelperRef = new ItemTouchHelper[1];

        RecyclerView.Adapter<PriorityViewHolder> adapter = new RecyclerView.Adapter<PriorityViewHolder>() {
            @NonNull
            @Override
            public PriorityViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                LinearLayout row = new LinearLayout(getContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(12), dp(10), dp(12), dp(10));

                GradientDrawable rowBg = new GradientDrawable();
                rowBg.setCornerRadius(dp(12));
                rowBg.setColor(Theme.getColor(Theme.key_dialogBackgroundGray));
                row.setBackground(rowBg);

                TextView numView = new TextView(getContext());
                numView.setId(1);
                numView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
                numView.setTypeface(AndroidUtilities.bold());
                numView.setTextColor(Theme.getColor(Theme.key_dialogTextGray2));
                numView.setGravity(Gravity.CENTER);
                row.addView(numView, new LinearLayout.LayoutParams(dp(24), LinearLayout.LayoutParams.WRAP_CONTENT));

                TextView nameView = new TextView(getContext());
                nameView.setId(2);
                nameView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
                nameView.setTypeface(AndroidUtilities.bold());
                nameView.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
                LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                nameLp.leftMargin = dp(8);
                nameLp.rightMargin = dp(8);
                row.addView(nameView, nameLp);

                ImageView handleView = new ImageView(getContext());
                handleView.setId(3);
                handleView.setImageResource(R.drawable.msg_reorder);
                handleView.setColorFilter(new PorterDuffColorFilter(Theme.getColor(Theme.key_dialogTextGray2), PorterDuff.Mode.SRC_IN));
                handleView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                handleView.setPadding(dp(4), dp(4), dp(4), dp(4));
                row.addView(handleView, new LinearLayout.LayoutParams(dp(32), dp(32)));

                RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = dp(6);
                row.setLayoutParams(lp);

                return new PriorityViewHolder(row);
            }

            @Override
            public void onBindViewHolder(@NonNull PriorityViewHolder holder, int position) {
                holder.number.setText(String.valueOf(position + 1));
                String providerName = list.get(position);
                holder.name.setText(providerName);
                holder.handle.setOnTouchListener((v, event) -> {
                    if (event.getActionMasked() == MotionEvent.ACTION_DOWN && touchHelperRef[0] != null) {
                        touchHelperRef[0].startDrag(holder);
                    }
                    return false;
                });
            }

            @Override
            public int getItemCount() {
                return list.size();
            }
        };

        ItemTouchHelper touchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                int from = viewHolder.getAdapterPosition();
                int to = target.getAdapterPosition();
                if (from >= 0 && to >= 0 && from < list.size() && to < list.size() && from != to) {
                    Collections.swap(list, from, to);
                    adapter.notifyItemMoved(from, to);
                    adapter.notifyItemChanged(from);
                    adapter.notifyItemChanged(to);
                    return true;
                }
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
            }

            @Override
            public boolean isLongPressDragEnabled() {
                return true;
            }
        });
        touchHelperRef[0] = touchHelper;
        touchHelper.attachToRecyclerView(recycler);
        recycler.setAdapter(adapter);

        root.addView(recycler, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView doneBtn = new TextView(getContext());
        doneBtn.setText(getString(R.string.Done));
        doneBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        doneBtn.setTypeface(AndroidUtilities.bold());
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        doneBtn.setTextColor(accent != 0 ? accent : 0xff00d2b4);
        doneBtn.setGravity(Gravity.RIGHT);
        doneBtn.setPadding(dp(16), dp(12), dp(8), dp(4));
        doneBtn.setOnClickListener(v -> {
            String newOrder = String.join(",", list);
            AppearanceConfig.playerLyricsProviderOrder.setConfigString(newOrder);
            dialog.dismiss();
            if (listAdapter != null) listAdapter.notifyItemChanged(lyricsPriorityRow);
            BulletinFactory.of(PlayerSettingsActivity.this).createSimpleBulletin(R.drawable.msg_filled_data_music, getString(R.string.Done)).show();
        });
        root.addView(doneBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int dialogWidth = Math.min(AndroidUtilities.displaySize.x - dp(32), dp(350));
            dialog.getWindow().setLayout(dialogWidth, dp(440));
        }
        dialog.show();
    }

    private void refreshPlayerUi() {
        PlayerSheet.onLyricsSettingsChanged();
        org.telegram.messenger.MessageObject mo = org.telegram.messenger.MediaController.getInstance().getPlayingMessageObject();
        org.telegram.messenger.NotificationCenter nc = org.telegram.messenger.NotificationCenter.getInstance(currentAccount);
        nc.postNotificationName(org.telegram.messenger.NotificationCenter.audioInfoLoaded, mo);
        nc.postNotificationName(org.telegram.messenger.NotificationCenter.updateInterfaces, 0);
    }

    private void preloadNow() {
        org.telegram.messenger.MessageObject mo = org.telegram.messenger.MediaController.getInstance().getPlayingMessageObject();
        if (mo != null) PlayerArt.preloadPlaylistAhead(mo);
    }

    private void showSelector(String title, CharSequence[] options, Utilities.Callback<Integer> onSelected) {
        if (getContext() == null) return;
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), getResourceProvider());
        builder.setTitle(title);
        builder.setItems(options, (dialog, which) -> {
            onSelected.run(which);
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void showCrossfadeDurationDialog() {
        if (getParentActivity() == null) {
            return;
        }
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            // Android 5.0+ MD3 container
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder.setTitle(getString(R.string.OEAppearancePlayerCrossfadeDuration));

        LinearLayout container = new LinearLayout(getParentActivity());
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(20), dp(12), dp(20), dp(8));

        LinearLayout cardsLayout = new LinearLayout(getParentActivity());
        cardsLayout.setOrientation(LinearLayout.HORIZONTAL);
        cardsLayout.setWeightSum(2f);

        int accentColor = Theme.getColor(Theme.key_featuredStickers_addButton, getResourceProvider());
        boolean isDark = Theme.isCurrentThemeDark();
        int cardBg = ColorUtils.setAlphaComponent(accentColor, isDark ? 42 : 28);

        LinearLayout card1 = new LinearLayout(getParentActivity());
        card1.setOrientation(LinearLayout.VERTICAL);
        card1.setGravity(Gravity.CENTER);
        card1.setPadding(dp(14), dp(10), dp(14), dp(10));
        card1.setBackground(Theme.createRoundRectDrawable(dp(12), cardBg));

        TextView titleText1 = new TextView(getParentActivity());
        titleText1.setText(getString(R.string.OEAppearancePlayerCrossfadeFadeIn));
        titleText1.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        titleText1.setGravity(Gravity.CENTER);
        titleText1.setTextColor(Theme.getColor(Theme.key_dialogTextGray2, getResourceProvider()));
        card1.addView(titleText1, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 4));

        TextView valueText1 = new TextView(getParentActivity());
        valueText1.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        valueText1.setTypeface(AndroidUtilities.bold());
        valueText1.setGravity(Gravity.CENTER);
        valueText1.setTextColor(accentColor);
        card1.addView(valueText1);

        LinearLayout card2 = new LinearLayout(getParentActivity());
        card2.setOrientation(LinearLayout.VERTICAL);
        card2.setGravity(Gravity.CENTER);
        card2.setPadding(dp(14), dp(10), dp(14), dp(10));
        card2.setBackground(Theme.createRoundRectDrawable(dp(12), cardBg));

        TextView titleText2 = new TextView(getParentActivity());
        titleText2.setText(getString(R.string.OEAppearancePlayerCrossfadeFadeOut));
        titleText2.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        titleText2.setGravity(Gravity.CENTER);
        titleText2.setTextColor(Theme.getColor(Theme.key_dialogTextGray2, getResourceProvider()));
        card2.addView(titleText2, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 4));

        TextView valueText2 = new TextView(getParentActivity());
        valueText2.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        valueText2.setTypeface(AndroidUtilities.bold());
        valueText2.setGravity(Gravity.CENTER);
        valueText2.setTextColor(accentColor);
        card2.addView(valueText2);

        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = dp(6);
        cardsLayout.addView(card1, lp1);

        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp2.leftMargin = dp(6);
        cardsLayout.addView(card2, lp2);

        container.addView(cardsLayout, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));

        Md3RangeSlider slider = new Md3RangeSlider(getParentActivity());
        int currentFadeIn = AppearanceConfig.playerCrossfadeFadeInDuration();
        int currentFadeOut = AppearanceConfig.playerCrossfadeFadeOutDuration();
        slider.setRange(0, 12);
        slider.setValues(currentFadeIn, currentFadeOut);
        slider.setLabels("", "");

        final int[] inVal = new int[]{currentFadeIn};
        final int[] outVal = new int[]{currentFadeOut};

        Runnable updateCards = () -> {
            valueText1.setText(org.telegram.messenger.LocaleController.formatPluralString("Seconds", inVal[0]));
            valueText2.setText(org.telegram.messenger.LocaleController.formatPluralString("Seconds", outVal[0]));
        };
        updateCards.run();

        slider.setOnRangeChangeListener((val1, val2, fromUser) -> {
            inVal[0] = val1;
            outVal[0] = val2;
            updateCards.run();
        });

        container.addView(slider, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 6, 0, 8));

        builder.setView(container);
        builder.setPositiveButton(getString(R.string.Save), (dialog, which) -> {
            AppearanceConfig.playerCrossfadeFadeInDuration.setConfigInt(inVal[0]);
            AppearanceConfig.playerCrossfadeFadeOutDuration.setConfigInt(outVal[0]);
            AppearanceConfig.playerCrossfadeDuration.setConfigInt(outVal[0]);
            if (listAdapter != null) {
                listAdapter.notifyItemChanged(crossfadeDurationRow);
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void showActionButtonsDialog() {
        if (getParentActivity() == null) return;
        final String[] keys = new String[]{
                "speed",
                "lyrics",
                "playlist",
                "sleep",
                "queue",
                "share",
                "like"
        };
        CharSequence[] items = new CharSequence[]{
                getString(R.string.OEPlayerSpeed),
                getString(R.string.OEPlayerLyrics),
                getString(R.string.AudioAddToPlaylist),
                getString(R.string.OEAppearancePlayerSleepTimer),
                getString(R.string.OEPlayerQueue),
                getString(R.string.Forward),
                getString(R.string.AudioSaveToMyProfile)
        };
        String currentActions = AppearanceConfig.playerActionButtons();
        boolean[] checked = new boolean[keys.length];
        for (int i = 0; i < keys.length; i++) {
            checked[i] = currentActions.contains(keys[i]);
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder.setTitle(getString(R.string.OEPlayerActionButtons));

        ScrollView scrollView = new ScrollView(getParentActivity());
        LinearLayout container = new LinearLayout(getParentActivity());
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(0, dp(8), 0, dp(8));
        scrollView.addView(container);

        CheckBoxCell[] cells = new CheckBoxCell[keys.length];
        for (int i = 0; i < keys.length; i++) {
            final int index = i;
            CheckBoxCell cell = new CheckBoxCell(getParentActivity(), 1, getResourceProvider());
            cell.setBackground(Theme.getSelectorDrawable(false));
            cell.setPadding(dp(12), 0, dp(12), 0);
            cell.setText(items[i], "", checked[i], false);
            cell.setOnClickListener(v -> {
                boolean next = !cells[index].isChecked();
                if (!next) {
                    int count = 0;
                    for (int j = 0; j < cells.length; j++) {
                        if (j == index ? next : cells[j].isChecked()) count++;
                    }
                    if (count < 1) {
                        BulletinFactory.of(PlayerSettingsActivity.this).createSimpleBulletin(R.raw.info, getString(R.string.OEPlayerActionButtonsMin)).show();
                        return;
                    }
                }
                cells[index].setChecked(next, true);
            });
            cells[i] = cell;
            container.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 50, 0, 2, 0, 2));
        }

        builder.setView(scrollView);
        builder.setPositiveButton(getString(R.string.Save), (dialog, which) -> {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < keys.length; i++) {
                if (cells[i].isChecked()) {
                    if (sb.length() > 0) sb.append(",");
                    sb.append(keys[i]);
                }
            }
            AppearanceConfig.playerActionButtons.setConfigString(sb.toString());
            if (listAdapter != null) listAdapter.notifyItemChanged(actionButtonsRow);
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    @Override
    public int getSearchGuid() {
        return 31000;
    }

    @Override
    public String getSearchPrefix() {
        return "OEPlayer";
    }

    @Override
    public String getSearchTitle() {
        return LocaleController.getString(R.string.OEAppearancePlayerSettings);
    }

    @Override
    public int getSearchIcon() {
        return R.drawable.baseline_music_note_outline_24;
    }
}
