# Firma Post

Mailboxes and post boxes for TerraFirmaCraft. Set a mailbox outside your house, then send letters and parcels to other players from a post box. Built from TFC lumber and wrought iron, in every TFC wood.

Firma Post is a fork of [Mighty Mail](https://github.com/MrCrayfish/MightyMail) by MrCrayfish (MIT License), rebuilt for NeoForge 1.21.1 and TerraFirmaCraft. It does not need MrCrayfish's Framework library.

## How it works

1. Craft a **mailbox** and place it outside your house. You are asked to name it; that is the name senders see.
2. Craft a **post box** and use it. The left side lists every mailbox in the world.
3. Pick a mailbox, write a message, and put **paper** in the side slot: press send and a **letter** goes out.
4. Or put up to six stacks in the parcel slots and **burlap cloth** in the side slot: they go out as a **parcel**, with the message as a note inside.
5. Mail arrives at once. The copper flag on the mailbox goes up; opening the box takes it down.

## Blocks and items

| Thing | What it does | Recipe |
| --- | --- | --- |
| Mailbox (one per wood) | Receives mail. 9 slots by default. Flag goes up when mail arrives. Gives a comparator signal. | `LLL / LIL / _L_`: 6 lumber of that wood, 1 wrought iron ingot |
| Post Box (one per wood) | Sends mail. 6 parcel slots, 1 stationery slot, message box, mailbox list with search (`@name` searches owners). | `LSL / L_L / LLL`: 7 lumber of that wood, 1 wrought iron sheet |
| Letter | A message and the sender's name. Use it to read it on a page. | Written at a post box with one paper |
| Parcel | Up to six stacks and an optional note. Use it to unwrap: items go to your inventory, the note comes out as a letter. | Wrapped at a post box with one burlap cloth |

Woods: all 20 TFC woods. With ArborFirmaCraft installed, its 14 woods too; with Beneath, crimson and warped. The boxes use each wood's own planks and log textures, so they always match.

Delivery: mail waits in a queue (18 per mailbox by default) when the mailbox is full or its chunk is not loaded, and goes in as soon as there is room. Breaking a mailbox drops what is in it and what is still waiting.

Items that hold other items (vessels, shulker boxes, other parcels) cannot be posted.

## Guide

Three pages in the TFC field guide, under "The Post": Mailbox, Post Box, Letters and Parcels.

## For modpack makers

### Config (`serverconfig/firmapost-server.toml`, synced to clients)

| Option | Default | Range | What it does |
| --- | --- | --- | --- |
| `mailbox.maxMailboxesPerPlayer` | 16 | 1 to 10000 | Mailboxes one player can own |
| `mailbox.mailboxInventoryRows` | 1 | 1 to 6 | Rows of 9 slots in a mailbox (new mailboxes only) |
| `mailbox.mailQueueSize` | 18 | 0 to 256 | Mail that can wait for a full or unloaded mailbox |
| `mailbox.allowedDimensions` | empty (all) | ids | Dimensions where mailboxes work |
| `sending.banSendingItemsWithInventories` | true | | Refuse items that hold items |
| `sending.bannedItems` | empty | item ids | Items that can never be posted |
| `sending.requireStationery` | true | | Use paper or burlap per send |
| `sending.maxMessageLength` | 300 | 0 to 1000 | Characters in a letter or note |

### Tags

| Tag | Default | Use |
| --- | --- | --- |
| `#firmapost:letter_paper` | `minecraft:paper` | Used up to write a letter |
| `#firmapost:parcel_wrapping` | `tfc:burlap_cloth` | Used up to wrap a parcel |
| `#firmapost:unmailable` | empty | Items that cannot be posted |
| `#firmapost:mailboxes` (item and block) | every mailbox | Recipes, quests, mining |
| `#firmapost:post_boxes` (item and block) | every post box | Recipes, quests, mining |

### Data

- Recipes: `data/firmapost/recipe/mailbox/<wood>.json` and `post_box/<wood>.json`, plain shaped crafting. ArborFirmaCraft and Beneath recipes carry a `neoforge:mod_loaded` condition.
- TFC item sizes: `data/firmapost/tfc/item_size/` (boxes very large and heavy, letter very small, parcel large).
- Mail is stored on items as the `firmapost:mail_info` component (`sender`, `message`); parcel contents use vanilla `minecraft:container`.

### KubeJS

`dev.travelboy.firmapost.api.MailSentEvent` is posted on the NeoForge event bus when a player sends mail, after the checks and before paper or burlap is used. Cancel it to refuse the send (nothing is used up), or replace the mail. Use it from a server script with `NativeEvents`:

```js
// server_scripts/firmapost.js
NativeEvents.onEvent('dev.travelboy.firmapost.api.MailSentEvent', e => {
  // No parcels from underground
  if (e.isParcel() && e.getSender().getY() < 0) e.setCanceled(true)
  // Log every send
  console.info(`${e.getSender().getName().getString()} posted to ${e.getRecipientName()}`)
})
```

Methods: `getSender()` (the player), `getMailboxId()`, `getRecipient()` (owner UUID or null), `getRecipientName()`, `getMail()`, `setMail(stack)`, `isParcel()`, `setCanceled(bool)`.

Recipes can be changed with KubeJS as normal crafting recipes, for example:

```js
ServerEvents.recipes(e => {
  e.remove({ id: 'firmapost:mailbox/oak' })
  e.shaped('firmapost:mailbox/oak', ['LLL', 'LIL', ' L '], { L: 'tfc:wood/lumber/oak', I: '#c:ingots/bronze' })
})
```

KubeJS is optional; the mod runs without it.

## Requirements

- Minecraft 1.21.1, NeoForge 21.1 or newer
- TerraFirmaCraft 4.2.16 or newer (and Patchouli, which TFC needs)
- Optional: ArborFirmaCraft, Beneath (extra woods), KubeJS (events)

## Building

```
gradlew build
```

The jar is in `build/libs`. `gradlew runGameTestServer` runs the GameTests (dev only, not in the jar). `python tools/gen_assets.py` regenerates the per-wood JSON; `python tools/make_textures.py <Mighty Mail post_box.png>` redraws the textures.

Branch: `1.21.1` only. TerraFirmaCraft 4.2 exists for 1.21.1 only, so there is no 1.20.1 branch.

## License and credit

MIT License. Firma Post by Travelboy22, forked from Mighty Mail by MrCrayfish (MIT); see `LICENSE`. The post box screen texture is Mighty Mail's, recoloured. The block models and item textures are new.
