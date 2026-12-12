/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.misc;

import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;

/**
 * Other code checks {@link meteordevelopment.meteorclient.utils.starlight.Privacy#isStreaming()}, so this never
 * has to turn other modules on and off.
 */
public class StreamerMode extends Module {
    public StreamerMode() {
        super(Categories.Misc, "streamer-mode", "Hides your coordinates, name, skin, waypoints and the server address in the HUD.");
        runInMainMenu = true;
    }
}
