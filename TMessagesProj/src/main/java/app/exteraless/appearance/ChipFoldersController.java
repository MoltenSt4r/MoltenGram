package app.exteraless.appearance;

import android.view.View;
import android.view.ViewGroup;

import org.telegram.ui.Components.FilterTabsView;

/**
 * Native controller for Material 3 Chip Folders rendered directly via {@link Md3ChipTabHelper}
 * and {@link FilterTabsView} (no dynamic DEX/Xposed loader required).
 */
public class ChipFoldersController {

    private static volatile ChipFoldersController instance;

    private boolean isRunning;

    public static ChipFoldersController getInstance() {
        if (instance == null) {
            synchronized (ChipFoldersController.class) {
                if (instance == null) {
                    instance = new ChipFoldersController();
                }
            }
        }
        return instance;
    }

    private ChipFoldersController() {
    }

    public synchronized void init() {
        if (isEnabled()) {
            start();
        }
    }

    public boolean isEnabled() {
        return AppearanceConfig.chipFoldersEnabled.Bool();
    }

    public synchronized boolean isRunning() {
        return isRunning;
    }

    public synchronized void start() {
        isRunning = true;
    }

    public synchronized void stop() {
        isRunning = false;
    }

    public String buildConfig() {
        return "style:" + AppearanceConfig.chipFoldersStyle.Int()
                + ";shape:" + AppearanceConfig.chipFoldersShape.Int()
                + ";size:" + AppearanceConfig.chipFoldersSize.Int()
                + ";spacing:" + AppearanceConfig.chipFoldersSpacing.Int()
                + ";ra:" + AppearanceConfig.chipFoldersRadiusActive.Int()
                + ";ri:" + AppearanceConfig.chipFoldersRadiusInactive.Int()
                + ";rca:" + AppearanceConfig.chipFoldersRadiusCustomActive.Int()
                + ";ro:" + AppearanceConfig.chipFoldersRadiusOuter.Int()
                + ";ri_in:" + AppearanceConfig.chipFoldersRadiusInner.Int()
                + ";raa:" + AppearanceConfig.chipFoldersRadiusAltActive.Int()
                + ";rao:" + AppearanceConfig.chipFoldersRadiusAltOuter.Int()
                + ";md3:" + (AppearanceConfig.chipFoldersMd3Colors.Bool() ? 1 : 0)
                + ";sdiv:" + (AppearanceConfig.chipFoldersScrollDivider.Bool() ? 1 : 0)
                + ";h:" + AppearanceConfig.chipFoldersCustomHeight.Int()
                + ";sp:" + AppearanceConfig.chipFoldersCustomSpacing.Int()
                + ";lpad:" + AppearanceConfig.chipFoldersListTopPadding.Int()
                + ";bpad:" + AppearanceConfig.chipFoldersBarBottomPadding.Int()
                + ";ca:" + AppearanceConfig.chipFoldersColorActive.Int()
                + ";ci:" + AppearanceConfig.chipFoldersColorInactive.Int()
                + ";ta:" + AppearanceConfig.chipFoldersColorTextActive.Int()
                + ";ti:" + AppearanceConfig.chipFoldersColorTextInactive.Int()
                + ";anim:" + AppearanceConfig.chipFoldersAnim.Int()
                + ";aspd:" + AppearanceConfig.chipFoldersAnimSpeed.Int();
    }

    public void updateSettings() {
    }

    /**
     * Refreshes the native {@link FoldersPreviewCell} / {@link FilterTabsView} preview directly
     * so updated {@link Md3ChipTabHelper} styling takes effect immediately.
     */
    public void refreshPreview(View cell) {
        if (cell == null) {
            return;
        }
        refreshPreviewTree(cell);
        cell.requestLayout();
        cell.invalidate();
    }

    private static void refreshPreviewTree(View view) {
        if (view instanceof FilterTabsView) {
            FilterTabsView tabsView = (FilterTabsView) view;
            tabsView.updateColors();
            tabsView.requestLayout();
            tabsView.invalidate();
            return;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0, count = group.getChildCount(); i < count; i++) {
                refreshPreviewTree(group.getChildAt(i));
            }
        }
    }
}
