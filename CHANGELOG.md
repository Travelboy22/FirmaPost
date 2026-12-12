# Firma Post 1.0.0 (NeoForge 1.21.1)

First release. A fork of Mighty Mail by MrCrayfish (MIT), rebuilt for TerraFirmaCraft.

## New
- Mailbox and post box for every TFC wood (20), plus ArborFirmaCraft (14) and Beneath (2) woods when those mods are installed. Models are new: a box on a log post with wrought iron bands and a copper flag, and a log-pedestal post box with iron corner straps and a letter slot. Each uses its wood's own planks and log textures.
- Roman mailbox and Roman post box for every TFC rock (21): a carved stone chest on a Tuscan column with bronze bands, a bronze tabula ansata holding the slot and a copper signal disc; and an altar-shaped post box (ara) with scroll cushions and a bronze plaque. Recipes: 6 bricks + bronze ingot (`#c:ingots/bronze`), 7 bricks + bronze sheet (`#c:sheets/bronze`). Tag `#firmapost:roman_boxes`, mined with a pickaxe.
- Recipes from TFC materials: mailbox from 6 lumber and a wrought iron ingot (`#c:ingots/wrought_iron`), post box from 7 lumber and a wrought iron sheet (`#c:sheets/wrought_iron`).
- Rename your mailbox: sneak and use it with an empty hand. Only the owner can; the current name starts selected.
- Letters: a message with no items, written with one paper (`#firmapost:letter_paper`). Use to read on a page.
- Parcels: up to six stacks plus a note, wrapped with one burlap cloth (`#firmapost:parcel_wrapping`). Use to unwrap; the note comes out as a letter.
- Stationery slot on the post box screen; `requireStationery` config to turn it off. The send button stays grey until a mailbox, a message or items, and the right paper or burlap are in place, and its tooltip says which is missing.
- Delivery time: instant by default; config `deliveryDelayTicks`, `delayTicksPerBlock`, `crossDimensionDelayTicks`, `maxDelayTicks`. Waiting mail keeps its arrival time through saves.
- KubeJS (optional):
  - `FirmaPost` binding: set delivery time, stationery, limits, queue size and message length at runtime; `banItem` / `allowItem`; `letter`, `parcel`, `sendToPlayer`, `sendToMailbox`, `mailboxesOf`, `findMailbox`, `isBanned`. Overrides reset on script reload.
  - `FirmaPostEvents.mailSent` (cancel, change delay or mail), `itemCheck` (refuse stacks), `mailDelivered`.
  - Block types `firmapost:mailbox` and `firmapost:post_box` for custom boxes with their own textures, wooden or Roman (`.roman()`).
- NeoForge events `MailSentEvent`, `MailItemCheckEvent`, `MailDeliveredEvent` (in `dev.travelboy.firmapost.api`).
- Tags `#firmapost:unmailable`, `#firmapost:mailboxes`, `#firmapost:post_boxes`.
- TFC item sizes for the boxes, letter and parcel.
- Four TFC field guide entries under "The Post" (Mailbox, Post Box, Letters and Parcels, Roman Post).
- Config: `maxMailboxesPerPlayer`, `mailboxInventoryRows`, `mailQueueSize`, `allowedDimensions`, `banSendingItemsWithInventories`, `bannedItems`, `requireStationery`, `maxMessageLength`, and the four delivery-time options.

## Changed from Mighty Mail
- NeoForge only, no Framework dependency: registries, config (`ModConfigSpec`), networking (payloads) and menu data use NeoForge APIs.
- `bannedItems` now matches item ids (`minecraft:diamond`).
- Opening a parcel puts the items in the inventory instead of dropping them, and keeps the note as a letter.
- Mailbox block data `PresetName` names a box placed by /setblock or a structure; boxes register as soon as they load.
- Mailboxes face the player who placed them. The mailbox limit is checked by the block, so custom boxes follow it too.
- Save data is `firmapost_delivery_service.dat` (not shared with Mighty Mail).
- No migrate command and no vanilla-wood mailboxes.
