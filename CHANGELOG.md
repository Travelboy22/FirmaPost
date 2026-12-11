# Firma Post 1.0.0 (NeoForge 1.21.1)

First release. A fork of Mighty Mail by MrCrayfish (MIT), rebuilt for TerraFirmaCraft.

## New
- Mailbox and post box for every TFC wood (20), plus ArborFirmaCraft (14) and Beneath (2) woods when those mods are installed. Models are new: a box on a log post with wrought iron bands and a copper flag, and a log-pedestal post box with iron corner straps and a letter slot. Each uses its wood's own planks and log textures.
- Recipes from TFC materials: mailbox from 6 lumber and a wrought iron ingot (`#c:ingots/wrought_iron`), post box from 7 lumber and a wrought iron sheet (`#c:sheets/wrought_iron`).
- Letters: a message with no items, written with one paper (`#firmapost:letter_paper`). Use to read on a page.
- Parcels: up to six stacks plus a note, wrapped with one burlap cloth (`#firmapost:parcel_wrapping`). Use to unwrap; the note comes out as a letter.
- Stationery slot on the post box screen; `requireStationery` config to turn it off.
- `MailSentEvent` (cancellable, mail replaceable) for KubeJS `NativeEvents`.
- Tags `#firmapost:unmailable`, `#firmapost:mailboxes`, `#firmapost:post_boxes`.
- TFC item sizes for the boxes, letter and parcel.
- Three TFC field guide pages under "The Post".
- Config: `maxMailboxesPerPlayer`, `mailboxInventoryRows`, `mailQueueSize`, `allowedDimensions`, `banSendingItemsWithInventories`, `bannedItems`, `requireStationery`, `maxMessageLength`.

## Changed from Mighty Mail
- NeoForge only, no Framework dependency: registries, config (`ModConfigSpec`), networking (payloads) and menu data use NeoForge APIs.
- `bannedItems` now matches item ids (`minecraft:diamond`).
- Opening a parcel puts the items in the inventory instead of dropping them, and keeps the note as a letter.
- Mailboxes face the player who placed them.
- Save data is `firmapost_delivery_service.dat` (not shared with Mighty Mail).
- No migrate command and no vanilla-wood mailboxes.
