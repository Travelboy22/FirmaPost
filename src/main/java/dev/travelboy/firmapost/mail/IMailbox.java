package dev.travelboy.firmapost.mail;

import java.util.Optional;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

/**
 * What the post box screen needs to know about a mailbox: implemented by the server's {@link Mailbox} and by the
 * read-only {@link dev.travelboy.firmapost.client.ClientMailbox} copy sent to the client. From Mighty Mail (MIT).
 */
public interface IMailbox {
    UUID getId();

    Optional<GameProfile> getOwner();

    Optional<String> getCustomName();
}
