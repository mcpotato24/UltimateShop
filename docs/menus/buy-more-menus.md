# 🔽Buy More Menus

{% hint style="info" %}
Buy more menu means select quantity you want, not means open a new menu that can purchase this item again.
{% endhint %}

## Buy More Menus Config

Buy more menu files are saved in the `/buy_more_menus/` folder.

Buy more menus have those special options compare than common menu:

```yaml
amount-items:
  1:
    display-item:
      material: GREEN_WOOL
      name: '&a+1'
      lore:
        - '&7Click to add 1 amount.'
    add-amount: 1
  2:
    display-item:
      material: GREEN_WOOL
      name: '&a+10'
      lore:
        - '&7Click to add 10 amount.'
    add-amount: 10
  3:
    display-item:
      material: GREEN_WOOL
      name: '&a+32'
      lore:
        - '&7Click to add 32 amount.'
    add-amount: 32
  4:
    display-item:
      material: RED_WOOL
      name: '&c-1'
      lore:
        - '&7Click to remove 1 amount.'
    add-amount: -1
  5:
    display-item:
      material: RED_WOOL
      name: '&c-10'
      lore:
        - '&7Click to remove 10 amount.'
    add-amount: -10
  6:
    display-item:
      material: RED_WOOL
      name: '&c-32'
      lore:
        - '&7Click to remove 32 amount.'
    add-amount: -32

display-item: B

confirm-items:
  C:
    display-item:
      material: PAPER
      name: '&aConfirm'
      lore:
        - '&7Click to finish the trade!'
    modify-lore: true
  D:
    display-item:
      material: PAPER
      name: '&a&lCLICK TO BUY'
      lore:
        - '&aClick to confirm and purchase'
        - '&athe quantity you have selected.'
    # You can remove click-action option, then confirm button can do all things, like buy, sell, sell all.
    # If this option exists, then this confirm button can only do the thing.
    click-action: buy
  E:
    display-item:
      material: PAPER
      name: '&c&lCLICK TO SELL'
      lore:
        - '&cClick to confirm and sell'
        - '&cthe quantity you have selected.'
    click-action: sell
```

* amount-items: Select amount item config. `add-amount` can be replaced to `set-amount` option.
* display-item: Must be a single char, use this char in `layout` option to set where it will display in menu.
* confirm-items: Confirm buy or sell item config.
* confirm-items.??.click-action: Make this confirm button can only do specified thing, like buy, sell.
* confirm-items.??.modify-lore: Whether we will modify display item lore to add info about price, limits and so on. You can set add lore info at `config.yml` file. **Optional (default to true)**

## Set Buy More Menu

You have 2 way to set buy more menu for products. By default, all products use the buy more menu you set in `config.yml` file. There are 3 types of default buy more menus.&#x20;

* If this product has both buy price and sell price, we will use `default` one you set here.
* If this product don't has sell price, we will use `only-buy` one you set here.
* If this product don't has buy price, we will use `only-sell` one you set here.

```yaml
  buy-more-menu:
    not-open-when-invalid: true
    default:
      menu: buy-more
      max-amount: 64
    only-buy:
      menu: buy-more-buy
      max-amount: 64
    only-sell:
      menu: buy-more-sell
      max-amount: 64
```

You can also set `buy-more-menu` section in each product configs, in [Shops](../shops/shops.md) page, we have told you how to do that with an example.

If you want to disable buy more menu for specified shops or products, just use `buy-more` option in shop configs or product configs, this also claimed in [Shops](../shops/shops.md) page.

Other option:

* not-open-when-invalid: If there is only a purchase button in the buy more menu and the product is not purchasable (meaning there is no buy price), then we consider this buy more menu to be invalid and cannot be opened, and the same applies to sell. (Added in 3.12.1)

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

## FAQ: Can we separate buy more and sell more?

A: This feature added in version 3.12.1, and premium version only, for example of it, please view [here](../features/custom-click-event-premium.md#example-only-buy-more-menu).
