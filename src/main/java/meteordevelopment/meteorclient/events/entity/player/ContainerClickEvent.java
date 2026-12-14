/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.events.entity.player;

import meteordevelopment.meteorclient.events.Cancellable;
import net.minecraft.world.inventory.ContainerInput;

public class ContainerClickEvent extends Cancellable {
    private static final ContainerClickEvent INSTANCE = new ContainerClickEvent();

    public int containerId, slot, button;
    public ContainerInput input;

    public static ContainerClickEvent get(int containerId, int slot, int button, ContainerInput input) {
        INSTANCE.setCancelled(false);
        INSTANCE.containerId = containerId;
        INSTANCE.slot = slot;
        INSTANCE.button = button;
        INSTANCE.input = input;
        return INSTANCE;
    }
}
