# 🔽Buy More Menus

Buy More menus let players choose a quantity for a selected product (quantities represent **trade units**—if one trade gives multiple items, the total scales accordingly). Players open them via a product's `select-amount` action or a `buy_more_menu` action with shop/product context.

Inventory quantity menus live in `menus/buy_more_menus/` (built-in: `buy-more.yml`, `buy-more-buy.yml`, `buy-more-sell.yml`) and cannot be opened standalone via `/shop menu`.

## Choose Menus and Caps

Global defaults in `config.yml`:

```yaml
menu:
  buy-more-menu:
    not-open-when-invalid: true
    display-item-max-stack: true
    default:
      menu: buy-more
      max-amount: 693
    only-buy:
      menu: buy-more-buy
      max-amount: 693
    only-sell:
      menu: buy-more-sell
      max-amount: 693
```

| `menu.buy-more-menu` Option | Purpose |
| --- | --- |
| `default` | Menu and max units when a product has both buy and sell prices |
| `only-buy` | Menu and max units when a product can only be bought |
| `only-sell` | Menu and max units when a product can only be sold |
| `not-open-when-invalid` | Blocks opening if the product has no valid confirm control |
| `display-item-max-stack` | Raises preview stack size up to 99 on Minecraft 1.20.5+ |

Shop `settings.buy-more` sets the default toggle, and individual products can override `buy-more` and `buy-more-menu` (selected quantity is clamped between `1` and `max-amount`, regardless of preview slot count):

```yaml
items:
  A:
    buy-more: true
    buy-more-menu:
      menu: buy-more
      max-amount: 128
```

The default click binding is `menu.click-event.select-amount: SHIFT_RIGHT` (set to `NEVER` to disable). The `buy_more_menu` action accepts `shop` and `item`, and Premium also allows per-open `buy-more-menu.menu` and `buy-more-menu.max-amount` overrides; see [Custom Click Event](../features/custom-click-event-premium.md#example-only-buy-more-menu).

## Inventory Quantity Menu Example

Create a file in `menus/buy_more_menus/` and reference its ID above:

```yaml
title: 'Choose amount'
size: 27
layout:
  - '000000000'
  - '01a2b3c00'
  - '000D0E000'
dialog:
  enabled: false
amount-items:
  '1':
    display-item:
      material: RED_WOOL
      name: '&c-1'
    add-amount: -1
  '2':
    display-item:
      material: GREEN_WOOL
      name: '&a+1'
    add-amount: 1
  '3':
    display-item:
      material: PAPER
      name: '&eSet to 64'
    set-amount: 64
display-items: [a, b, c]
display-items-padding-item:
  material: GRAY_STAINED_GLASS_PANE
  name: ' '
confirm-items:
  D:
    display-item:
      material: EMERALD
      name: '&aBuy x{amount}'
    click-action: buy
    modify-lore: true
  E:
    display-item:
      material: GOLD_INGOT
      name: '&eSell x{amount}'
    click-action: sell
    modify-lore: true
```

Amount, preview, and confirm IDs must appear in `layout`, and each control type should use distinct IDs. Common `buttons` can still be used for filler or back buttons. The menu starts at quantity `1`.

## Quantity Menu Configuration Reference

| Key | Behaviour |
| --- | --- |
| `amount-items.<id>.display-item` | Appearance of an amount adjustment button |
| `amount-items.<id>.add-amount` | Adds or subtracts from the current quantity |
| `amount-items.<id>.set-amount` | Sets a fixed quantity (used when `add-amount` is absent or `0`) |
| `display-items` | Ordered preview symbols (takes priority over singular `display-item`) |
| `display-item` | Single preview symbol shorthand |
| `display-items-padding-item` | Filler for unused preview slots (Display Item format) |
| `confirm-items.<id>.display-item` | Confirm button appearance; supports `{amount}` |
| `confirm-items.<id>.click-action` | Fixed action (`buy`, `sell`, `buy-or-sell`, `sell-all`); omit to use the opening click's action |
| `confirm-items.<id>.modify-lore` | Generates price/info lore for the chosen quantity (default `true`) |
| Control `menu-visibility` | Per-presentation filtering |
| `dialog.enabled` | Allows native quantity input when Dialog is available |

Preview items split across preview slots up to the active stack cap, with unused slots showing the padding item or air; confirming still runs normal trade validation (preview stacks are never given directly).

This file supports standard title, size, layout, `buttons`, and lifecycle actions, but **does not** inherit the source shop's `settings.menu-settings` or global graphical `menu.ui`. Its `bedrock`, `arcmenu`, `ui`, and `display-items-ui` keys do not define other quantity presentations.

## Quantity Selection Across Presentations

| Presentation | Quantity Controls | Text Source |
| --- | --- | --- |
| Inventory | Amount buttons, preview, and confirm controls in this file | Current Buy More file |
| Bedrock Form | Text input followed by product info confirmation | Source shop menu `bedrock.buy-or-sell` → global `menu.bedrock.buy-or-sell` |
| Native Dialog | Native input if this file enables `dialog.enabled`, else Inventory | Source shop menu `dialog.buy-more` → global `menu.dialog.buy-more` |
| ArcMenu | Quantity controls inside the graphical product details panel | Graphical settings and ArcMenu text |

In Bedrock Form, quantity input is part of the source shop flow and never renders Inventory slot controls. In Native Dialog, action-level menu and cap overrides persist across input and confirmation (global `menu.force-ui` can still override Dialog selection).

In ArcMenu, `select-amount` (default right-click) opens product details where +/- buttons, scroll wheel, or direct [text quantity input](arcmenu-menus-premium.md#quantity-input) adjust the count when Buy More and a quantity action are available. Inventory `confirm-items` labels do not rename graphical or native info actions.

## Stack Mode: Native Stack Purchases (Opt-In)

Stack mode is an opt-in quantity mode for buy more menus. The selection
counts **stacks**, and the trade delivers `selected x stack-size` single
units through the normal price/products pipeline. Example: 3 selected stacks
at `stack-size: 64` buys 192 units; `max-amount: 64` stacks of 64 means 4096
single-unit product purchases.

```yaml
# In a buy_more_menus/*.yml file, or inline in a product or buy_more_menu
# action buy-more-menu section (inline wins, menu yaml is the fallback).
quantity-mode: stacks
stack-size: 64
max-amount: 64
```

* `quantity-mode`: `items` (default, existing behavior) or `stacks`.
* `stack-size`: Units per stack, default `64`. An explicit `64` applies even
when the item's natural max stack is smaller (for example 16): the trade
still delivers 64 single units per selected stack, split across natural
stacks by the normal give logic.
* `max-amount`: Always counts the **selected entries**: units in `items`
mode, stacks in `stacks` mode. Normal mode keeps the old source exactly
(inline section only, default 64); stack mode resolves the inline override
first, then menu yaml.
* Numeric options are validated strictly: only YAML integral numbers or exact
decimal integer strings count. A float like `2.5`, a word like `lots`, or an
out-of-range value is malformed, and malformed stack config disables stack
mode instead of guessing.
* The worst case (`max-amount x stack-size`) must fit the existing `9999`
transaction cap: larger combinations are invalid config, never silently
capped trades. Coherent cap is `floor(9999 / stack-size)` (156 selections at
size 64). Costs, limits and success messages all count **units** (the
multiplied trade amount), enforced by the unchanged buy/sell pipeline.
* In stack confirm buttons `{amount}` renders the multiplied unit count used
for pricing (for example `192` for 3 stacks of 64).
* The preview icons represent the **selected stack count** (3 selected stacks
render an icon of 3, never a capped slice of the unit total), the item name
is preserved, and only a `<gray>x{stack-size}` lore line is appended. Catalog
and product data are only cloned, never mutated.
* Quantity buttons hide invalid operations when `hide-invalid-amount-buttons`
is enabled: a button only shows when its exact delta/set result lands inside
`1..max` and actually changes the selection (so `-1` is hidden while `1` is
selected). The default is `true` for stacks and `false` for normal mode, so
normal menus keep the legacy clamp overshoot behavior exactly. Set it to
`true` explicitly to hide invalid operations in a normal menu too. Clicking a
hidden slot is ignored by the same shared rule.
* Stack mode is **inventory-only**, fallback included. Dialog and form quantity
inputs cannot express stack units, so any stack intent redirects to inventory
from their `openGUI` entries before any dialog/form lifecycle. There are no
stack dialogs or stack forms.
* `sell-all` in a stack menu still sells the player's maximum able amount in
units (existing pipeline behavior); its confirm preview uses the multiplied
trade amount as the estimate, same as normal mode.

### Eligibility and Fail-Safe Fallback

The first native stack mode is **vanilla-only and honest about it**. Stack
mode never throws a bad transaction. When the product is not eligible, or the
stack config is invalid, the entry opens the ordinary default/only-buy/
only-sell menu as inventory instead of leaving a stack menu trading plain
units, and fails closed (opens nothing) when no usable ordinary menu exists.
A confirm click that loses eligibility mid-session reroutes the same way
before any pricing or trade runs:

* The product must be exactly **one** plain vanilla item product: a `material`
key resolving through the real vanilla registry on the raw, untrimmed value
(padded or saved-lookup keys reject, so hooks can never slip in indirectly),
an `amount` that is absent (default 1) or strict numeric `1` (no `1.0`,
expressions, or placeholders), no custom items, hooks, matchers, economies,
components, NBT, `min-amount`/`max-amount` bounds, custom `max-stack`, or
delivery flags. The product's own natural max stack must exceed 1,
independent of any custom display max-stack. Anything else refuses, otherwise
the multiplier could exponentiate bundle contents.
* The display must be plain vanilla too (no hook/match/custom-item source, a
present `material` resolving vanilla, no conditional display). At runtime the
already-displayed item is reused, never a fresh product resolution: its
material must equal the configured product material (a plain visual sanity
check only, display metadata is never compared), and its amount placeholder
must be `1` (otherwise the multiplier would double-count via
`display-item.calculate-amount`).
* Invalid stack config (non-`stacks` intent aside: non-positive or malformed
`stack-size`/`max-amount`, or a combination above the `9999` cap) disables
stack mode and falls back to the ordinary menu explicitly.

#### Custom Eligibility: CraftEngine Hook Products (CraftEngine Only)

Vanilla rules above still apply unchanged. CraftEngine is the only accepted
hook provider for native stacks; every other provider falls back to the
ordinary menu:

```yaml
products:
  1:
    hook-plugin: CraftEngine
    hook-item: 'crafteddelight;;onion'
    amount: 1
```

* The product must be exactly **one** `HOOK_ITEM` with `hook-plugin:
CraftEngine` (exact spelling), a canonical `hook-item` of the form
`namespace;;id` where both sides match the vanilla key character rules
(`[a-z0-9._-]+` and `[a-z0-9/._-]+`, never trimmed, so padded values
reject), and an `amount` that is absent (default 1) or strict numeric `1`.
No `material`, saved `item`, `hook-item-type`, matchers, economies,
`custom-type`, `min-amount`/`max-amount`, custom `max-stack`, components,
NBT, `change-item`, `plugin-enchants`, or disabled `give-item`/`take`.
An unknown CraftEngine ID fails closed at runtime through the identity
check below, never as a guessed vanilla item.
* The display is either absent (show the first product itself) or an
explicit same-hook display: identical `hook-plugin` plus identical
`hook-item`, count 1, only cosmetic `name`/`lore` alongside — the display
section allowlists exactly `hook-plugin`, `hook-item`, `amount`, `name`,
`lore`, so food, tool, enchants, attributes, `custom-model-data`, `cmd`,
`item-model`, and every other component override rejects even with a
matching ID. No conditional display, and no conflicting keys.
* At runtime one already-displayed raw stack is constructed per
eligibility call and never a separate product build: it must not be air,
its actual max stack must exceed 1, its amount must be 1 when
`display-item.calculate-amount` is enabled, and the stable
`HookManager.getHookItemID(plugin, displayStack)` result must exactly
equal the configured product ID. A missing manager, unavailable plugin,
missing ID, or mismatch returns `false` and the existing fallback opens
the ordinary menu; pricing, limits, and transaction identity are untouched
and the stack multiplier still applies exactly once.
* Previews keep names plain and append one dynamic lore line,
`<!italic><gray>x{stack-size}</gray>` (gray secondary text per STYLING).

### Same Shop/Item Shortcut Without Duplicate Shops

Before this feature, selling fixed 64-bundles of a 16-natural item required a
synthetic duplicate shop/product mapping. Instead, point a `buy_more_menu`
action at the **same** shop and item with an inline stack menu override:

```yaml
# Inside any click-event-actions section. Replaces the synthetic mapping.
1:
  type: buy_more_menu
  shop: '{shop}'
  item: '{item}'
  buy-more-menu:
    menu: buy-more-stacks
    max-amount: 64
    quantity-mode: stacks
    stack-size: 64
```

A ready-made `buy-more-stacks.yml` example ships in `buy_more_menus/`.
Migration tip: test the stack menu on the real product first, and only delete
the duplicate bundle shop after the stack trade prices and amounts check out.

## Default Trade Amounts

Before a player picks a quantity, `default-buy-amount` and `default-sell-amount` apply independently; once a quantity is chosen, both buy and sell use that count. `{buy-amount}` and `{sell-amount}` reflect those trade counts, while explicit display-item stack sizes stay separate. See [Default Trade Amounts](../shops/products.md#default-trade-amounts).

## FAQ: Can we separate buy more and sell more?

A: This feature added in version 3.12.1, and premium version only, for example of it, please view [here](../features/custom-click-event-premium.md#example-only-buy-more-menu).

[Shop Menus](shop-menus.md) · [UI Modes](ui-overview.md) · [Display Item Add Lore](display-item-add-lore.md)
