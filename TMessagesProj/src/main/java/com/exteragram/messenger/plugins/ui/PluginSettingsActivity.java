package com.exteragram.messenger.plugins.ui;

/**
 * Шим {@code com.exteragram.messenger.plugins.ui.PluginSettingsActivity} —
 * второй по востребованности класс каталога (21 плагин).
 *
 * Идиома у всех одна: взять свой Plugin из реестра и открыть его экран
 * настроек, {@code presentFragment(PluginSettingsActivity(java_plugin))}.
 * Поэтому конструктор принимает и объект плагина, и его id.
 */
public class PluginSettingsActivity extends app.exteraless.plugins.ui.PluginSettingsActivity {

    public PluginSettingsActivity(app.exteraless.plugins.Plugin plugin) {
        super(plugin != null ? plugin.id : null);
    }

    public PluginSettingsActivity(app.exteraless.plugins.Plugin plugin, String targetSetting) {
        super(plugin, targetSetting);
    }

    public PluginSettingsActivity(com.exteragram.messenger.plugins.Plugin plugin) {
        super(plugin != null ? plugin.getId() : null);
    }

    public PluginSettingsActivity(com.exteragram.messenger.plugins.Plugin plugin, String targetSetting) {
        super(plugin instanceof app.exteraless.plugins.Plugin
                ? (app.exteraless.plugins.Plugin) plugin
                : (plugin != null ? app.exteraless.plugins.PluginsController.getInstance().getPlugin(plugin.getId()) : null),
                targetSetting);
    }

    public PluginSettingsActivity(String pluginId) {
        super(pluginId);
    }

    public PluginSettingsActivity(String pluginId, String targetSetting) {
        super(app.exteraless.plugins.PluginsController.getInstance().getPlugin(pluginId), targetSetting);
    }
}
