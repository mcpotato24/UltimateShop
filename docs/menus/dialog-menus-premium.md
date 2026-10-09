# 💬Dialog Menus - Premium

{% hint style="info" %}
## Dialog Menu share same menu files with bedrock menus and classic inventory menus. We can auto translate the menu into 3 different types, you do not need any manually change.
{% endhint %}

## Requirements

Dialog menus use Minecraft's native Dialog UI and require Paper 1.21.9 or newer and plugin version 4.7.0 or newer.

Because plugin has a feature called close action, but client close the dialog UI will not send any packet to server, so dialog menus in this plugin do not support closed by ESC, <mark style="color:red;">**you have to provide at least one button to let player close the UI with**</mark> [<mark style="color:red;">**close**</mark>](../format/action-format.md#close) <mark style="color:red;">**action.**</mark>

## Enabling Dialog Menus

Enable the global feature in `config.yml`:

```yml
menu:
  dialog:
    enabled: true # <--- Set it to true
```

Add a Dialog section to each menu that should use it:

```yml
dialog:
  enabled: true # <--- Set it to true.
  content: '<gray>Select a product or action.'
  # multi-action (default) or item-action-list
  layout: multi-action
  button-width: 150
  columns: 2
```

After enable, dialog menus will override the classic inventory menu, some menu types does not support dialog menu.

## Extra options for dialog menus

You can add those extra options for menu configs. For example:

<pre class="language-yml"><code class="lang-yml">title: '{shop-name}'
size: 54

# Added line
<strong>dialog:
</strong>  enabled: true
  content: '&#x3C;gray>Select a category.'
  button-width: 180
  columns: 2
</code></pre>

A display item with an empty name does not create a Dialog button.

* enabled: Uses Dialog for this menu. The global option must also be enabled.
* content: Body shown below the title. Supports language placeholders and MiniMessage.
*   layout: `multi-action` (default) displays normal action buttons. `item-action-list` displays menu buttons as an inventory-style icon with its clickable label on the right. A button whose `actions` contains a direct `type: close` is automatically used as the footer, so it can reliably run `close-actions`. If none exists, a footer button using `menu.dialog.default-button` is generated as a fallback. This requires Paper 1.21.9+ and Java clients.

    `item-action-list` is always a single vertical column because it uses Minecraft item body components. `dialog.columns` applies only to `multi-action` buttons.

A picture of item-action-list type of button menu provided below:

<figure><img src="../.gitbook/assets/a4fa41db9c5e6de6003b541c5d0339f9.png" alt=""><figcaption></figcaption></figure>

Each button may override the menu layout with `buttons.<id>.dialog.layout`:

```yml
buttons:
  close:
    dialog:
      layout: multi-action
```

Supported values are `multi-action` and `item-action-list`. When omitted, the button inherits `dialog.layout` from its menu.

* button-width: Default to 150. Width of each action button.
* columns: Default to 2. Number of button columns.

## Sprite Icons

### Automatic Sprites

By default, buttons in dialog menus do not include any icons, it's boring for view, so we support you auto add sprite compoents at each button to display the item icon before each button.

```yml
menu:
  dialog:
    auto-add-sprite:
      enabled: true # <--- Set this to true
      format: '<sprite:"{namespace}:{atlas}":{path}>'
```

Before you use this feature, you have to download the material -> vanilla text path mapping, find the content in config.yml file:

```yaml
  # Premium version only. Generates a Material -> vanilla texture path mapping from the Minecraft client assets.
  minecraft-item-material-file:
    enabled: false
    generate-new-one: false
    file: 'item-materials.json'
```

* Set both `enabled` and `generate-new-one` option to `true`.
* Stop your server and restart it.
* Plugin will auto download the file.
* After successfully download, you need set `generate-new-one` to `false`. **If your server upgraded game version, you need delete old mapping file and regenerate new one.**

<figure><img src="../.gitbook/assets/image (17).png" alt=""><figcaption></figcaption></figure>

### Explicit Display Item Sprite

Set a complete MiniMessage sprite under `display-item` to override the Material mapping:

```yml
display-item:
  material: SUNFLOWER
  name: '<yellow>Sunflower'
  sprite: '<sprite:"minecraft:blocks":block/sunflower_front>'
```

The `sprite` value must be a complete MiniMessage expression beginning with `<sprite`, not only a texture path.

{% hint style="info" %}
We only support matching various icons through materials. If your item has custom textures or models, we recommend manually setting the dialog sprite, as mentioned earlier.
{% endhint %}

### Sprite in Product Message

You can even use sprite in product message, set `display-item.auto-use-sprite-item-name` option to `true` in `config.yml` file then the product name in message will become a icon! Only supports vanilla items.

<figure><img src="../.gitbook/assets/image (18).png" alt=""><figcaption></figcaption></figure>

```yaml
display-item:
  # Require Paper 1.21.9+ version, only supports Java players.
  auto-use-sprite-item-name: true
```

### Global Text Options

The following options are under `menu.dialog` in `config.yml`:

* `default-button`: fallback close button when no custom actions exist
* `not-auto-close`: keeps the product information Dialog open after a buy or sell action
* `search.*`: search input and button labels
* `buy-more.*`: amount selection labels
* `info.display-item`: displays the product's display item as an item body in the product information Dialog
* `info.*`: product information title and button labels
* `favourite-edit.*`: favourite editing labels

These values support `{lang:...}` language references. Product information strings also support relevant placeholders such as `{item-name}` and `{amount}`.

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
