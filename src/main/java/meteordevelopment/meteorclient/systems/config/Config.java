/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.config;

import meteordevelopment.meteorclient.utils.starlight.Notifications;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.renderer.Fonts;
import meteordevelopment.meteorclient.renderer.text.FontFace;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.System;
import meteordevelopment.meteorclient.systems.Systems;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.Rotations.Correction;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class Config extends System<Config> {
    public final Settings settings = new Settings();

    private final SettingGroup sgVisual = settings.createGroup("Visual");
    private final SettingGroup sgModules = settings.createGroup("Modules");
    private final SettingGroup sgChat = settings.createGroup("Chat");
    private final SettingGroup sgRotations = settings.createGroup("Rotations");
    private final SettingGroup sgMisc = settings.createGroup("Misc");
    private final SettingGroup sgNotifications = settings.createGroup("Notifications");

    // Visual

    public final Setting<Boolean> customFont = sgVisual.add(new BoolSetting.Builder()
        .name("custom-font")
        .description("Use a custom font.")
        .defaultValue(true)
        .build()
    );

    public final Setting<FontFace> font = sgVisual.add(new FontFaceSetting.Builder()
        .name("font")
        .description("Custom font to use.")
        .visible(customFont::get)
        .onChanged(Fonts::load)
        .build()
    );

    public final Setting<Double> rainbowSpeed = sgVisual.add(new DoubleSetting.Builder()
        .name("rainbow-speed")
        .description("The global rainbow speed.")
        .defaultValue(0.5)
        .range(0, 10)
        .sliderMax(5)
        .build()
    );

    public final Setting<Boolean> titleScreenCredits = sgVisual.add(new BoolSetting.Builder()
        .name("title-screen-credits")
        .description("Show Starlight credits on title screen")
        .defaultValue(true)
        .build()
    );

    public final Setting<Boolean> titleScreenSplashes = sgVisual.add(new BoolSetting.Builder()
        .name("title-screen-splashes")
        .description("Show Starlight splash texts on title screen")
        .defaultValue(true)
        .build()
    );

    public final Setting<Boolean> customWindowTitle = sgVisual.add(new BoolSetting.Builder()
        .name("custom-window-title")
        .description("Show custom text in the window title.")
        .defaultValue(false)
        .onModuleActivated(_ -> mc.updateTitle())
        .onChanged(_ -> mc.updateTitle())
        .build()
    );

    public final Setting<String> customWindowTitleText = sgVisual.add(new StringSetting.Builder()
        .name("window-title-text")
        .description("The text it displays in the window title.")
        .visible(customWindowTitle::get)
        .defaultValue("Minecraft {mc_version} - {meteor.name} {meteor.version}")
        .onChanged(_ -> mc.updateTitle())
        .build()
    );

    public final Setting<SettingColor> friendColor = sgVisual.add(new ColorSetting.Builder()
        .name("friend-color")
        .description("The color used to show friends.")
        .defaultValue(new SettingColor(0, 255, 180))
        .build()
    );

    public final Setting<Boolean> syncListSettingWidths = sgVisual.add(new BoolSetting.Builder()
        .name("sync-list-setting-widths")
        .description("Prevents the list setting screens from moving around as you add & remove elements.")
        .defaultValue(false)
        .build()
    );

    public final Setting<ButtonPosition> accountButtonAnchor = sgVisual.add(new EnumSetting.Builder<ButtonPosition>()
        .name("accounts-button")
        .description("Controls the position and visibility of the accounts button in the multiplayer screen.")
        .defaultValue(ButtonPosition.TopRight)
        .build()
    );

    public final Setting<Boolean> showAccountStatus = sgVisual.add(new BoolSetting.Builder()
        .name("account-status")
        .description("Shows information about the current account in the multiplayer screen.")
        .defaultValue(true)
        .build()
    );

    public final Setting<ButtonPosition> proxiesButtonAnchor = sgVisual.add(new EnumSetting.Builder<ButtonPosition>()
        .name("proxies-button")
        .description("Controls the position and visibility of the proxies button in the multiplayer screen.")
        .defaultValue(ButtonPosition.TopRight)
        .build()
    );

    public final Setting<Boolean> showProxiesStatus = sgVisual.add(new BoolSetting.Builder()
        .name("proxy-status")
        .description("Shows information about the current proxy in the multiplayer screen.")
        .defaultValue(true)
        .build()
    );

    // Modules

    public final Setting<List<Module>> hiddenModules = sgModules.add(new ModuleListSetting.Builder()
        .name("hidden-modules")
        .description("Prevent these modules from being rendered as options in the clickgui.")
        .build()
    );

    public final Setting<Integer> moduleSearchCount = sgModules.add(new IntSetting.Builder()
        .name("module-search-count")
        .description("Amount of modules and settings to be shown in the module search bar.")
        .defaultValue(8)
        .min(1).sliderMax(12)
        .build()
    );

    public final Setting<Boolean> moduleAliases = sgModules.add(new BoolSetting.Builder()
        .name("search-module-aliases")
        .description("Whether or not module aliases will be used in the module search bar.")
        .defaultValue(true)
        .build()
    );

    // Chat

    public final Setting<String> prefix = sgChat.add(new StringSetting.Builder()
        .name("prefix")
        .description("Prefix.")
        .defaultValue(".")
        .build()
    );

    public final Setting<Boolean> chatFeedback = sgChat.add(new BoolSetting.Builder()
        .name("chat-feedback")
        .description("Shows chat messages and toggle popups when Starlight performs certain actions.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Boolean> deleteChatFeedback = sgChat.add(new BoolSetting.Builder()
        .name("delete-chat-feedback")
        .description("Delete previous matching chat feedback to keep chat clear.")
        .visible(chatFeedback::get)
        .defaultValue(true)
        .build()
    );

    // Rotations

    public final Setting<Integer> rotationHoldTicks = sgRotations.add(new IntSetting.Builder()
        .name("rotation-hold")
        .description("How long to hold server side rotation when not sending any packets.")
        .defaultValue(1)
        .build()
    );

    public final Setting<Correction> movementCorrection = sgRotations.add(new EnumSetting.Builder<Correction>()
        .name("movement-correction")
        .description("Adjust player movement depending on server side rotation.")
        .defaultValue(Correction.Silent)
        .build()
    );

    // Misc

    public final Setting<Boolean> useTeamColor = sgMisc.add(new BoolSetting.Builder()
        .name("use-team-color")
        .description("Uses player's team color for rendering things like esp and tracers.")
        .defaultValue(true)
        .build()
    );

    // Notifications

    public final Setting<Boolean> popupMessages = sgNotifications.add(new BoolSetting.Builder()
        .name("popup-messages")
        .description("Shows Starlight and Baritone messages as popups instead of in chat. Command output always stays in chat.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Boolean> clickableInChat = sgNotifications.add(new BoolSetting.Builder()
        .name("clickable-in-chat")
        .description("Also puts messages with something to click in chat, popups cannot be clicked.")
        .defaultValue(true)
        .visible(popupMessages::get)
        .build()
    );

    public final Setting<Notifications.Corner> notificationCorner = sgNotifications.add(new EnumSetting.Builder<Notifications.Corner>()
        .name("position")
        .description("Which corner popups appear in.")
        .defaultValue(Notifications.Corner.BottomRight)
        .build()
    );

    public final Setting<Notifications.Animation> notificationAnimation = sgNotifications.add(new EnumSetting.Builder<Notifications.Animation>()
        .name("animation")
        .description("How popups appear and leave.")
        .defaultValue(Notifications.Animation.Slide)
        .build()
    );

    public final Setting<Double> notificationScale = sgNotifications.add(new DoubleSetting.Builder()
        .name("size")
        .description("Scales the whole popup, including text.")
        .defaultValue(1.0)
        .range(0.5, 3)
        .sliderRange(0.5, 2)
        .build()
    );

    public final Setting<Integer> notificationMinWidth = sgNotifications.add(new IntSetting.Builder()
        .name("box-min-width")
        .description("Smallest width of a popup.")
        .defaultValue(180)
        .range(0, 800)
        .sliderRange(0, 500)
        .build()
    );

    public final Setting<Integer> notificationMaxWidth = sgNotifications.add(new IntSetting.Builder()
        .name("text-max-width")
        .description("Text wider than this wraps onto a new line.")
        .defaultValue(340)
        .range(100, 1200)
        .sliderRange(150, 800)
        .build()
    );

    public final Setting<Integer> notificationPadding = sgNotifications.add(new IntSetting.Builder()
        .name("padding")
        .description("Space between the text and the edge of the box.")
        .defaultValue(8)
        .range(0, 40)
        .sliderRange(0, 24)
        .build()
    );

    public final Setting<Integer> notificationSpacing = sgNotifications.add(new IntSetting.Builder()
        .name("spacing")
        .description("Space between popups.")
        .defaultValue(5)
        .range(0, 40)
        .sliderRange(0, 20)
        .build()
    );

    public final Setting<Integer> notificationMargin = sgNotifications.add(new IntSetting.Builder()
        .name("screen-margin")
        .description("Distance from the edge of the screen.")
        .defaultValue(8)
        .range(0, 200)
        .sliderRange(0, 60)
        .build()
    );

    public final Setting<Double> notificationDuration = sgNotifications.add(new DoubleSetting.Builder()
        .name("duration")
        .description("Seconds a popup stays. Long messages stay longer.")
        .defaultValue(3.0)
        .range(0.5, 30)
        .sliderRange(1, 10)
        .build()
    );

    public final Setting<Integer> notificationMax = sgNotifications.add(new IntSetting.Builder()
        .name("max-popups")
        .description("Most popups on screen at once.")
        .defaultValue(6)
        .range(1, 20)
        .sliderRange(1, 12)
        .build()
    );

    public final Setting<Boolean> notificationProgressBar = sgNotifications.add(new BoolSetting.Builder()
        .name("time-bar")
        .description("Shows how long a popup has left.")
        .defaultValue(true)
        .build()
    );

    public final Setting<SettingColor> notificationBackground = sgNotifications.add(new ColorSetting.Builder()
        .name("background-color")
        .description("Box color.")
        .defaultValue(new SettingColor(18, 20, 34, 225))
        .build()
    );

    public final Setting<SettingColor> notificationTextColor = sgNotifications.add(new ColorSetting.Builder()
        .name("text-color")
        .description("Text color.")
        .defaultValue(new SettingColor(255, 255, 255))
        .build()
    );

    public final Setting<SettingColor> notificationInfoColor = sgNotifications.add(new ColorSetting.Builder()
        .name("info-color")
        .description("Accent of messages.")
        .defaultValue(new SettingColor(108, 142, 255))
        .build()
    );

    public final Setting<SettingColor> notificationWarningColor = sgNotifications.add(new ColorSetting.Builder()
        .name("warning-color")
        .description("Accent of warnings.")
        .defaultValue(new SettingColor(240, 200, 80))
        .build()
    );

    public final Setting<SettingColor> notificationErrorColor = sgNotifications.add(new ColorSetting.Builder()
        .name("error-color")
        .description("Accent of errors.")
        .defaultValue(new SettingColor(235, 90, 100))
        .build()
    );

    public final Setting<SettingColor> notificationOnColor = sgNotifications.add(new ColorSetting.Builder()
        .name("enabled-color")
        .description("Accent when a module turns on.")
        .defaultValue(new SettingColor(90, 220, 130))
        .build()
    );

    public final Setting<SettingColor> notificationOffColor = sgNotifications.add(new ColorSetting.Builder()
        .name("disabled-color")
        .description("Accent when a module turns off.")
        .defaultValue(new SettingColor(235, 90, 100))
        .build()
    );

    public List<String> dontShowAgainPrompts = new ArrayList<>();

    public Config() {
        super("config");
    }

    public static Config get() {
        return Systems.get(Config.class);
    }

    @Override
    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();

        tag.putString("version", MeteorClient.VERSION.toString());
        tag.put("settings", settings.toTag());
        tag.put("dontShowAgainPrompts", listToTag(dontShowAgainPrompts));

        return tag;
    }

    @Override
    public Config fromTag(CompoundTag tag) {
        if (tag.contains("settings")) settings.fromTag(tag.getCompoundOrEmpty("settings"));
        if (tag.contains("dontShowAgainPrompts")) dontShowAgainPrompts = listFromTag(tag, "dontShowAgainPrompts");

        return this;
    }

    private ListTag listToTag(List<String> list) {
        ListTag nbt = new ListTag();
        for (String item : list) nbt.add(StringTag.valueOf(item));
        return nbt;
    }

    private List<String> listFromTag(CompoundTag tag, String key) {
        List<String> list = new ArrayList<>();
        for (Tag item : tag.getListOrEmpty(key)) list.add(item.asString().orElse(""));
        return list;
    }

    public enum ButtonPosition {
        TopLeft,
        TopRight,
        BottomLeft,
        BottomRight,
        Hidden,
    }
}
