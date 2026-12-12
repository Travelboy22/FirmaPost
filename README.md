# Firma Post

Mailboxes and post boxes for TerraFirmaCraft. Set a mailbox outside your house, then send letters and parcels to other players from a post box. Built from TFC lumber and wrought iron, in every TFC wood.

Firma Post is a fork of [Mighty Mail](https://github.com/MrCrayfish/MightyMail) by MrCrayfish (MIT License), rebuilt for NeoForge 1.21.1 and TerraFirmaCraft. It does not need MrCrayfish's Framework library.

## How it works

1. Craft a **mailbox** and place it outside your house. You are asked to name it; that is the name senders see. To rename it later, sneak and use it with an empty hand (owner only).
2. Craft a **post box** and use it. The left side lists every mailbox in the world.
3. Pick a mailbox, write a message, and put **paper** in the side slot: press send and a **letter** goes out.
4. Or put up to six stacks in the parcel slots and **burlap cloth** in the side slot: they go out as a **parcel**, with the message as a note inside.
5. Mail arrives at once (a pack can set a delivery time instead). The copper flag on the mailbox goes up; opening the box takes it down.

## Blocks and items

| Thing | What it does | Recipe |
| --- | --- | --- |
| Mailbox (one per wood) | Receives mail. 9 slots by default. Flag goes up when mail arrives. Gives a comparator signal. | `LLL / LIL / _L_`: 6 lumber of that wood, 1 wrought iron ingot |
| Post Box (one per wood) | Sends mail. 6 parcel slots, 1 stationery slot, message box, mailbox list with search (`@name` searches owners). | `LSL / L_L / LLL`: 7 lumber of that wood, 1 wrought iron sheet |
| Roman Mailbox (one per rock) | Same as the mailbox: a carved stone chest on a short column, bronze bands, a bronze plaque (tabula ansata) with the slot, a copper signal disc that rises with mail. | `BBB / BIB / _B_`: 6 bricks of that rock, 1 bronze ingot |
| Roman Post Box (one per rock) | Same as the post box, shaped like a small Roman altar with a bronze plaque holding the slot. | `BSB / B_B / BBB`: 7 bricks of that rock, 1 bronze sheet |
| Letter | A message and the sender's name. Use it to read it on a page. | Written at a post box with one paper |
| Parcel | Up to six stacks and an optional note. Use it to unwrap: items go to your inventory, the note comes out as a letter. | Wrapped at a post box with one burlap cloth |

Rocks (Roman boxes): all 21 TFC rocks, using each rock's smooth stone and bricks. Romans had no mailboxes; these are what a Roman stonemason would have made.

Woods: all 20 TFC woods. With ArborFirmaCraft installed, its 14 woods too; with Beneath, crimson and warped. The boxes use each wood's own planks and log textures, so they always match.

Delivery: mail waits in a queue (18 per mailbox by default) when the mailbox is full or its chunk is not loaded, and goes in as soon as there is room. Breaking a mailbox drops what is in it and what is still waiting.

Items that hold other items (vessels, shulker boxes, other parcels) cannot be posted.

## Guide

Four entries in the TFC field guide, under "The Post": Mailbox, Post Box, Letters and Parcels, Roman Post.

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
| `delivery.deliveryDelayTicks` | 0 | 0 to 10000000 | Ticks every delivery takes (0 with the others at 0 = instant) |
| `delivery.delayTicksPerBlock` | 0.0 | 0.0 to 1000.0 | Extra ticks per block between post box and mailbox |
| `delivery.crossDimensionDelayTicks` | 0 | 0 to 10000000 | Extra ticks to another dimension |
| `delivery.maxDelayTicks` | 240000 | 0 to 10000000 | Longest any delivery can take |

### Tags

| Tag | Default | Use |
| --- | --- | --- |
| `#firmapost:letter_paper` | `minecraft:paper` | Used up to write a letter |
| `#firmapost:parcel_wrapping` | `tfc:burlap_cloth` | Used up to wrap a parcel |
| `#firmapost:unmailable` | empty | Items that cannot be posted |
| `#firmapost:mailboxes` (item and block) | every mailbox | Recipes, quests, mining |
| `#firmapost:roman_boxes` (item and block) | every Roman mailbox and post box | Mined with a pickaxe |
| `#firmapost:post_boxes` (item and block) | every post box | Recipes, quests, mining |

### Data

- Recipes: `data/firmapost/recipe/mailbox/<wood>.json`, `post_box/<wood>.json`, `roman_mailbox/<rock>.json` and `roman_post_box/<rock>.json`, plain shaped crafting. ArborFirmaCraft and Beneath recipes carry a `neoforge:mod_loaded` condition.
- TFC item sizes: `data/firmapost/tfc/item_size/` (boxes very large and heavy, letter very small, parcel large).
- Mail is stored on items as the `firmapost:mail_info` component (`sender`, `message`); parcel contents use vanilla `minecraft:container`.

### KubeJS

KubeJS is optional; the mod runs without it. With it installed you get a binding, three events and two block types.

#### Delivery time, rules and bans (server scripts)

The `FirmaPost` binding overrides the config while the scripts are loaded (cleared and set again on `/reload`):

```js
// server_scripts/post.js
FirmaPost.setDeliveryDelay(1200)        // every letter takes a minute (ticks; 20 = 1 second)
FirmaPost.setDelayPerBlock(0.1)         // plus 1 tick per 10 blocks of distance
FirmaPost.setCrossDimensionDelay(6000)  // 5 minutes to another dimension
FirmaPost.setMaxDelay(24000)            // never more than a day
// FirmaPost.setInstant()               // back to instant delivery

FirmaPost.banItem('minecraft:diamond')  // cannot be posted
FirmaPost.allowItem('tfc:ceramic/vessel') // can be posted although it holds items
FirmaPost.setRequireStationery(false)   // no paper or burlap needed
FirmaPost.setMaxMailboxesPerPlayer(4)
FirmaPost.setMailQueueSize(32)
FirmaPost.setMaxMessageLength(500)
```

Sending mail from scripts (quest rewards, server notices):

```js
FirmaPost.sendToPlayer(player, FirmaPost.letter('Welcome to the province!', 'The Governor'), 0)
FirmaPost.sendToPlayer(server, uuid, FirmaPost.parcel([Item.of('tfc:food/bread', 4)], 'For the road', 'The Governor'), 1200)
FirmaPost.sendToMailbox(server, 'Villa Marcus', FirmaPost.letter('Taxes are due.', 'Quaestor'), 0)
FirmaPost.mailboxesOf(server, uuid)     // a player's mailboxes
FirmaPost.findMailbox(server, 'Villa Marcus')
FirmaPost.isBanned(item)
```

#### Events (server scripts)

```js
// Before a letter or parcel goes out. Cancel to refuse it (nothing is used up), change the delivery time or the mail.
FirmaPostEvents.mailSent(event => {
  if (event.parcel && event.player.y < 0) event.cancel()
  if (event.parcel) event.delayTicks = event.delayTicks + 1200
  console.info(`${event.player.username} wrote to ${event.recipientName}: ${event.message}`)
})

// Once per stack in a parcel. Refuse items a tag cannot describe.
FirmaPostEvents.itemCheck(event => {
  if (event.item.id == 'tfc:powder/gunpowder') event.allowed = false
})

// Mail went into a mailbox.
FirmaPostEvents.mailDelivered(event => {
  let owner = event.ownerPlayer
  if (owner) owner.tell('You have mail!')
})
```

`mailSent`: `player`, `mailboxId`, `recipient` (owner UUID), `recipientName`, `mail`, `parcel`, `message`, `delayTicks` (settable), `setMail(item)`, `cancel()`.
`itemCheck`: `player`, `item`, `allowed` (settable).
`mailDelivered`: `level`, `pos`, `mailboxId`, `owner`, `ownerPlayer` (null when offline), `mail`.

The same events are plain NeoForge events (`dev.travelboy.firmapost.api.MailSentEvent`, `MailItemCheckEvent`, `MailDeliveredEvent`) for other mods or `NativeEvents`.

#### Custom mailboxes and post boxes (startup scripts)

```js
StartupEvents.registry('block', event => {
  event.create('gilded_mailbox', 'firmapost:mailbox')
    .displayName('Gilded Mailbox')
    .planks('minecraft:block/dark_oak_planks')  // box and lid
    .log('minecraft:block/dark_oak_log')        // post and door
    .iron('tfc:block/metal/smooth/gold')        // bands, hinges, latch
    .flag('tfc:block/metal/smooth/silver')      // the flag
  event.create('stone_post_box', 'firmapost:post_box')
    .displayName('Stone Post Box')
    .planks('tfc:block/rock/smooth/marble')
    .log('tfc:block/rock/bricks/marble')
    .iron('tfc:block/metal/smooth/bronze')
})
```

Add `.roman()` (first, before the textures) for the Roman models; then `.stone(...)`, `.bricks(...)` and `.bronze(...)` set the textures:

```js
  event.create('basalt_capsa', 'firmapost:mailbox').roman()
    .displayName('Basalt Capsa')
    .stone('tfc:block/rock/smooth/basalt')
    .bricks('tfc:block/rock/bricks/basalt')
    .bronze('tfc:block/metal/smooth/black_bronze')
```

They use the same models and work exactly like the built-in boxes (naming, flag, mail queue, limits). They are tagged `#firmapost:mailboxes` or `#firmapost:post_boxes` and mineable with an axe. Give them a recipe in a server script:

```js
ServerEvents.recipes(event => {
  event.shaped('kubejs:gilded_mailbox', ['LLL', 'LGL', ' L '], { L: 'tfc:wood/lumber/oak', G: '#c:ingots/gold' })
  // or change a built-in one
  event.remove({ id: 'firmapost:mailbox/oak' })
  event.shaped('firmapost:mailbox/oak', ['LLL', 'LIL', ' L '], { L: 'tfc:wood/lumber/oak', I: '#c:ingots/bronze' })
})
```

To ban items with a tag instead: `ServerEvents.tags('item', e => e.add('firmapost:unmailable', 'minecraft:diamond'))`.

## Requirements

- Minecraft 1.21.1, NeoForge 21.1 or newer
- TerraFirmaCraft 4.2.16 or newer (and Patchouli, which TFC needs)
- Optional: ArborFirmaCraft, Beneath (extra woods), KubeJS (scripting, custom boxes)

## Building

```
gradlew build
```

The jar is in `build/libs`. `gradlew runGameTestServer` runs the GameTests (dev only, not in the jar). `python tools/gen_assets.py` regenerates the per-wood JSON; `python tools/make_textures.py <Mighty Mail post_box.png>` redraws the textures.

Branch: `1.21.1` only. TerraFirmaCraft 4.2 exists for 1.21.1 only, so there is no 1.20.1 branch.

## License and credit

MIT License. Firma Post by Travelboy22, forked from Mighty Mail by MrCrayfish (MIT); see `LICENSE`. The post box screen texture is Mighty Mail's, recoloured. The block models and item textures are new.
