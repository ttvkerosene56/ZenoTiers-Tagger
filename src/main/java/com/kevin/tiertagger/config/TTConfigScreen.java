package com.kevin.tiertagger.config;

import com.kevin.tiertagger.TierCache;
import com.kevin.tiertagger.TierTagger;
import com.kevin.tiertagger.model.TierList;
import com.kevin.tiertagger.tierlist.PlayerSearchScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tab.Tab;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.text.Text;
import net.uku3lig.ukulib.config.option.*;
import net.uku3lig.ukulib.config.option.widget.ButtonTab;
import net.uku3lig.ukulib.config.screen.TabbedConfigScreen;
import net.uku3lig.ukulib.utils.Ukutils;

import java.util.*;
import java.util.stream.Collectors;

public class TTConfigScreen extends TabbedConfigScreen<TierTaggerConfig> {
    public TTConfigScreen(Screen parent) {
        super("ZenoTiers Config", parent, TierTagger.getManager());
    }

    @Override
    protected Tab[] getTabs(TierTaggerConfig config) {
        return new Tab[]{new MainSettingsTab(), new ColorsTab(), new TierlistTab()};
    }

    public class MainSettingsTab extends ButtonTab<TierTaggerConfig> {
        public MainSettingsTab() {
            super("zenotiers.config", TTConfigScreen.this.manager);
        }

        @Override
        protected WidgetCreator[] getWidgets(TierTaggerConfig config) {
            return new WidgetCreator[]{
                    CyclingOption.ofBoolean("zenotiers.config.enabled", config.isEnabled(), config::setEnabled),
                    new CyclingOption<>("zenotiers.config.gamemode", TierCache.getGamemodes(), config.getGameMode(), m -> config.setGameMode(m.id()), m -> Text.literal(m.title()),
                            m -> m.isNone() ? Tooltip.of(Text.translatable("zenotiers.config.gamemode.none")) : null, !config.getGameMode().isNone()),
                    CyclingOption.ofBoolean("zenotiers.config.retired", config.isShowRetired(), config::setShowRetired),
                    CyclingOption.ofTranslatableEnum("zenotiers.config.highest", TierTaggerConfig.HighestMode.class, config.getHighestMode(), config::setHighestMode, SimpleOption.constantTooltip(Text.translatable("zenotiers.config.highest.desc"))),
                    CyclingOption.ofBoolean("zenotiers.config.icons", config.isShowIcons(), config::setShowIcons),
                    CyclingOption.ofBoolean("zenotiers.config.playerList", config.isPlayerList(), config::setPlayerList),
                    new SimpleButton("zenotiers.clear", b -> TierCache.clearCache()),
                    new ScreenOpenButton("zenotiers.config.search", PlayerSearchScreen::new)
            };
        }
    }

    public class TierlistTab extends ButtonTab<TierTaggerConfig> {
        public TierlistTab() {
            super("zenotiers.config.tierlists", TTConfigScreen.this.manager);
        }

        @Override
        protected WidgetCreator[] getWidgets(TierTaggerConfig config) {
            Optional<TierList> current = TierList.findByUrl(config.getApiUrl());

            List<WidgetCreator> widgets = Arrays.stream(TierList.values())
                    .map(t -> {
                        boolean isCurrent = current.isPresent() && current.get() == t;
                        return new SimpleButton(Text.of(t.styledName(isCurrent)), b -> {
                            config.setApiUrl(t.getUrl());
                            TierTagger.getManager().saveConfig();
                            TTConfigScreen.this.close();
                            TierCache.init();
                            Ukutils.sendToast(Text.literal("Tierlist changed to " + t.getName() + "!"), Text.literal("Reloading tiers..."));
                        }, !isCurrent);
                    })
                    .collect(Collectors.toList());

            if (current.isEmpty()) {
                widgets.add(new SimpleButton(Text.of("Custom (selected, " + config.getApiUrl() + ")"), b -> {}, false));
            }

            return widgets.toArray(WidgetCreator[]::new);
        }
    }

    public class ColorsTab extends ButtonTab<TierTaggerConfig> {
        protected ColorsTab() {
            super("zenotiers.colors", TTConfigScreen.this.manager);
        }

        @Override
        protected WidgetCreator[] getWidgets(TierTaggerConfig config) {
            // i genuinely don't understand but chaining the calls just EXPLODES????
            Comparator<Map.Entry<String, Integer>> comparator = Comparator.comparing(e -> e.getKey().charAt(2));
            comparator = comparator.thenComparing(e -> e.getKey().charAt(0));

            List<ColorOption> tiers = config.getTierColors().entrySet().stream()
                    .sorted(comparator)
                    .map(e -> new ColorOption(e.getKey(), e.getValue(), val -> config.getTierColors().put(e.getKey(), val)))
                    .collect(Collectors.toList());

            tiers.addLast(new ColorOption("zenotiers.colors.retired", config.getRetiredColor(), config::setRetiredColor));

            return tiers.toArray(WidgetCreator[]::new);
        }
    }
}
