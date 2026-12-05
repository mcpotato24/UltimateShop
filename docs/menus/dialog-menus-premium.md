# 💬Native Dialog UI - Premium

Native Dialog uses the **Paper 1.21.9+** Dialog API to present native action buttons or item-action lists to Java players. Native dialog layouts **do not require an Ore resource pack** (Ore is a separate graphical layout built on top of the dialog transport).

## Enable Native Dialog

Configure global defaults in `config.yml`:

```yaml
menu:
  dialog:
    enabled: true
    not-auto-close: true
    auto-add-sprite:
      enabled: true
      auto-hide: true
      format: '<sprite:"{namespace}:{atlas}":{path}>'
```

Save a Common menu as `menus/common_menus/categories.yml`:

```yaml
title: '&8Categories'
size: 9
layout:
  - '0000A0000'
dialog:
  enabled: true
  layout: multi-action
  content: '&7Choose a category'
  button-width: 150
  columns: 2
arcmenu:
  enabled: false
buttons:
  A:
    display-item:
      material: WHEAT
      name: '&aFarming'
    actions:
      1:
        type: shop_menu
        shop: farming
```

Make sure the `farming` shop already exists. Run `/shop reload`, then run `/shop menu categories` on a supported Java 1.21.9+ client. Under normal selection, both global and menu `dialog.enabled` must be `true` (note: ArcMenu takes priority if also enabled and available; global `menu.force-ui` overrides switches).

## Native Layouts

| Menu `dialog.layout` | Result |
| --- | --- |
| `multi-action` | Native multi-action button grid |
| `item-action-list` | Native item-action list |
| `ore` | Ore graphical UI for supported menu types |

Root `layout` supplies entry order while ignoring empty spacer slots; individual entries can override native item-action behaviour via their own `dialog.layout`. Visibility uses `menu-visibility.dialog` or `menu-visibility.item-action-list` depending on the active layout.

To hide a button's sprite icon, add this at the button root (not inside `display-item` or `ui`):

```yaml
dialog:
  show-sprite: false
```

Global `auto-add-sprite.auto-hide: true` prevents duplicate sprites when an entry already displays an item icon.

## Dialog Text & Controls

| Menu `dialog` Key | Purpose |
| --- | --- |
| `enabled` | Allows Dialog |
| `layout` | Selects native layout or `ore` |
| `content` | Dialog body (falls back to root `content`) |
| `button-width`, `columns` | Native action button width and columns (defaults `150`, `2`) |
| `not-auto-close` | Keeps supported info dialogs open after an action |
| `default-button` | Fallback exit label |
| `info.display-item`, `info.title` | Product info appearance |
| `info.buttons.buy/sell/buy-more/sell-all/back` | Info action labels |
| `buy-more.display-item/title/input/buttons.confirm` | Native quantity input flow |
| `search.input`, `search.buttons.search` | Search controls |
| `favourite-edit.title/content/buttons.*` | Favourite edit controls |
| `details` | Ore product details label |

Shared text and behaviour options fall back to global `menu.dialog.*` (`content`, `button-width`, and `columns` are read from the menu itself; `auto-add-sprite` is global-only). All labels support language references and placeholders.

```yaml
  # Premium version only
  # Require Paper 1.21.9+ version.
  dialog:
    default-button: '{lang:menu.dialog.default-button}'
    search:
      input: '{lang:menu.dialog.search.input}'
      buttons:
        search: '{lang:menu.dialog.search.buttons.search}'
    buy-more:
      display-item: true
      title: '{lang:menu.dialog.buy-more.title}'
      input: '{lang:menu.dialog.buy-more.input}'
      buttons:
        confirm: '{lang:menu.dialog.buy-more.buttons.confirm}'
    info:
      display-item: true
      title: '{lang:menu.dialog.info.title}'
      buttons:
        buy: '{lang:menu.dialog.info.buttons.buy}'
        sell: '{lang:menu.dialog.info.buttons.sell}'
        buy-more: '{lang:menu.dialog.info.buttons.buy-more}'
        sell-all: '{lang:menu.dialog.info.buttons.sell-all}'
        back: '{lang:menu.dialog.info.buttons.back}'
    favourite-edit:
      title: '{lang:menu.dialog.favourite-edit.title}'
      content: '{lang:menu.dialog.favourite-edit.content}'
      buttons:
        forward: '{lang:menu.dialog.favourite-edit.buttons.forward}'
        backward: '{lang:menu.dialog.favourite-edit.buttons.backward}'
        remove: '{lang:menu.dialog.favourite-edit.buttons.remove}'
        back: '{lang:menu.dialog.favourite-edit.buttons.back}'
```

## Hybrid Dialog Views (Opt-in)

Two per-menu keys let dialog menus hand specific steps back to classic
inventory views. Both default to the historic dialog-only behavior, so
existing menus are unchanged unless you opt in.

### Search results in inventory: `dialog.results-view`

Search menus only. Set `results-view: inventory` to keep the native dialog
text input but render matches in the classic search inventory:

```yml
dialog:
  enabled: true
  content: '<gray>Type a keyword, then press Search.'
  results-view: inventory # default: dialog
```

Behavior:

* The menu still opens as a dialog first, so keyword entry keeps the native
  dialog input. Submitting the keyword opens the classic inventory with the
  matches; the submitted keyword is stored on the dialog, so going back
  restores the dialog with the latest keyword intact.
* Inside the inventory results, the `input-name` / `search-name` action
  buttons return deposited input items to the player first, then reopen the
  native dialog input instead of the chat prompt, so repeat searches stay in
  the dialog flow. Input items are returned, not transferred: place them
  again after arriving at the inventory view.

### Result clicks open the quantity menu: `dialog.product-action`

Shop and search result menus. Set `product-action: purchase` so clicking a
product opens the normal classic quantity (buy-more) inventory instead of
the product information dialog:

```yml
dialog:
  enabled: true
  product-action: purchase # default: info
```

Behavior:

* Dialog product actions and hybrid inventory LEFT clicks never perform an
  instant purchase in `purchase` mode. They open the regular
  inventory quantity menu, using the same menu the product would normally
  use: the only-buy / only-sell defaults or the product's custom
  `buy-more-menu` section. A quantity menu without a loaded menu config is
  rejected even when `menu.buy-more-menu.not-open-when-invalid` is off.
* In classic inventory search results with both `results-view: inventory`
  and `product-action: purchase`, LEFT click opens the quantity menu (or
  opens the information dialog when no usable quantity menu exists).
  RIGHT and other click types keep the legacy click behavior unchanged;
  without the opt-in, result clicks behave exactly as before.
* When the product has no usable quantity menu (buy-more disabled, or the
  menu is rejected by `menu.buy-more-menu.not-open-when-invalid`), the click
  falls back to the information dialog. Trade and click semantics are
  otherwise unchanged.
* The information dialog Back button returns through the GUI history and
  falls back to the product's shop with normal menu routing when there is
  no previous view.

### Product hover tooltips: `dialog.product-lore`

Shop and search result menus. Set `dialog.product-lore` to replace the
hover tooltip of product entries with an independent dialog-only template:

```yml
dialog:
  enabled: true
  layout: multi-action
  product-action: purchase
  product-lore:
    - '@a<gray>Buy: {buy-price}'
    - '@b<gray>Sell: {sell-price}'
    - '<gray>{item-name} x{amount}'
```

Behavior:

* The template uses the same placeholder and `@` conditional engine as
  inventory `add-lore`, computed for the current product at unit amount
  (`amount` is `1`). Price-first lines should use `@a` (has buy price)
  and `@b` (has sell price), as above. Common placeholders include
  `{buy-price}`, `{sell-price}`, `{item-name}`, and `{amount}`. Both shop
  and search menus additionally support `{shop}` (shop ID) and
  `{product}` (product ID).
* When present, the rendered template replaces the display-item lore for
  product entries. Inventory hotkey hints and the search `result-lore`
  header are not concatenated. Both `multi-action` button tooltips and
  `item-action-list` item tooltips use the same rendered lore.
* When absent, tooltips keep the existing display-item content unchanged.
* Lines support MiniMessage and PlaceholderAPI. Leading and trailing
  blank lines are trimmed; interior blank separator lines are kept.

## Product & Quantity Flow

Selecting a product shows its available actions filtered by click bindings, prices, and eligibility (`ui.products.actions` configures graphical cards, not native dialog buttons).

When the selected Buy More menu enables `dialog.enabled` and the product supports `select-amount`, native quantity input opens (labels come from source shop `dialog.buy-more`); otherwise it falls back to Inventory Buy More. The chosen quantity and any per-open menu/cap overrides persist through input and confirmation.

## Search & Favourites

Search provides keyword input and result info, while Favourites provide browse and edit controls—neither converts physical input slots into native controls, and `dialog.layout: ore` resolves to native `multi-action`.

<a id="ore-layout"></a>

## Ore Layout

Set `dialog.layout: ore` on a Common or Shop menu and configure graphical areas/placement under `ui` (requires [generating the resource pack](ore-menus-premium.md); native `button-width` and `columns` do not position Ore cards).

[UI Modes](ui-overview.md) · [Buy More Menus](buy-more-menus.md) · [Search Menus](search-menus-premium.md) · [Favourite Menus](favourite-menus-premium.md)
