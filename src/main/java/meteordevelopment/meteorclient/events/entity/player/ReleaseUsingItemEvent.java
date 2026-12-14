/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.events.entity.player;

/** Posted before the client tells the server to release the item being used. */
public class ReleaseUsingItemEvent {
    private static final ReleaseUsingItemEvent INSTANCE = new ReleaseUsingItemEvent();

    public static ReleaseUsingItemEvent get() {
        return INSTANCE;
    }
}
