package dev.travelboy.firmapost.client;

import java.util.Optional;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import dev.travelboy.firmapost.mail.IMailbox;

/** Read-only copy of a mailbox as the post box screen sees it. Plain data, safe on both sides. From Mighty Mail (MIT). */
public record ClientMailbox(UUID id, Optional<GameProfile> owner, Optional<String> customName) implements IMailbox {
    @Override
    public UUID getId() {
        return this.id;
    }

    @Override
    public Optional<GameProfile> getOwner() {
        return this.owner;
    }

    @Override
    public Optional<String> getCustomName() {
        return this.customName;
    }
}
