/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.utils.starlight;

/** Which anticheat a ++ module tunes itself for. */
public enum AntiCheat {
    Custom,
    Grim,
    Vulcan,
    NCP;

    /** Picks the value for the selected anticheat. */
    public <T> T pick(T custom, T grim, T vulcan, T ncp) {
        return switch (this) {
            case Custom -> custom;
            case Grim -> grim;
            case Vulcan -> vulcan;
            case NCP -> ncp;
        };
    }
}
