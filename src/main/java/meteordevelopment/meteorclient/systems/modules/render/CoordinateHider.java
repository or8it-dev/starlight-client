/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.render;

import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;

/** The work happens in {@link meteordevelopment.meteorclient.utils.starlight.Privacy}. */
public class CoordinateHider extends Module {
    public CoordinateHider() {
        super(Categories.Render, "coordinate-hider", "Shows fake coordinates on the HUD and blocks the F3 screen.");
        runInMainMenu = true;
    }
}
