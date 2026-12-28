# Interactive text in lore books

> [!NOTE]
> **Platform scope:** Interactive click/hover handling, `reader.allowRunCommandClicks`, two-line title auto-scaling, and the 2.2.2 bookplate/content reader layout are **Forge `1.20.1` (`v2.2.2`)** features. The legacy **NeoForge `1.21.1` (`1.0.0`)** CurseForge build predates these book reader upgrades.

Pack authors can add rich formatting, hover tooltips, clickable links, and page jumps inside lore book pages using vanilla Minecraft JSON text components. RPG Lore adds no custom markup—everything uses standard vanilla component JSON.

![RPG Lore screenshot showing interactive book page in Minecraft](/screenshots/docs/rpg-lore/rpglore-interactive-book-page.webp "Hover tooltips, underlined clickable page jumps, and styled text components rendered on parchment.")

## Page format

Each entry in a book's `"pages"` array can be written in three ways:

1. **Plain string** (automatically wrapped as `{"text": "..."}`):
   ```json
   "pages": [
     "Just plain text. Newlines\nwork as expected."
   ]
   ```
2. **Inline JSON object** (recommended—no quote escaping needed):
   ```json
   "pages": [
     {
       "text": "",
       "extra": [
         { "text": "Chapter I\n\n", "bold": true, "color": "dark_red" },
         { "text": "Click me", "color": "blue", "underlined": true, "clickEvent": { "action": "open_url", "value": "https://www.minecraft.net" } }
       ]
     }
   ]
   ```
3. **Serialized JSON string** (vanilla book NBT string format, with internal quotes escaped as `\"`):
   ```json
   "pages": [
     "{\"text\":\"Chapter I\\n\\nIt began with a whisper...\",\"color\":\"dark_red\",\"bold\":true}"
   ]
   ```

> [!NOTE]
> If a string entry starts with `{` after trimming whitespace, RPG Lore checks that it is well-formed JSON and warns in `/rpglore validate` if quotes or braces are malformed.

## Hover tooltips (`show_text`)

Use a `hoverEvent` with `"action": "show_text"` to show a tooltip when the reader hovers over a span of text on any content page:

```json
{
  "text": "Hover me",
  "color": "gold",
  "hoverEvent": {
    "action": "show_text",
    "contents": {
      "text": "A whispered marginal note.",
      "color": "gray",
      "italic": true
    }
  }
}
```

## Click events

A `clickEvent` triggers an action when clicked on any **content page** (the auto-generated title page does not support clicks):

| Action | Behavior in RPG Lore | Notes |
|---|---|---|
| `suggest_command` | Pastes `value` into the player's chat input without running it | Always enabled |
| `copy_to_clipboard` | Copies `value` to the player's clipboard | Always enabled |
| `open_url` | Opens Minecraft's standard URL confirmation screen | Always enabled |
| `change_page` | Jumps to a content page inside the same book; hovering previews `Page X of Y` in gold (for target pages `>= 1` when no custom `hoverEvent` is present) | **1-based content page number** (excludes title page) |
| `run_command` | Executes a command as the player | **Blocked by default** (`reader.allowRunCommandClicks = false` in `server.toml`) |
| `open_file` | Opens a local file path | **Always blocked** for security |

### `change_page` numbering and clamping

`change_page` values count **content pages starting at `1`**, ignoring the auto-generated title page at index `0`:

- `"value": "1"` jumps to the first content page.
- `"value": "3"` jumps to the third content page.
- `"value": "0"` (or negative integers) clamps to the **title page** (index `0`).
- Numbers larger than the book's last page clamp to the **last content page**.
- Non-numeric values have no effect.

```json
{
  "text": "Jump to page 3",
  "color": "dark_purple",
  "underlined": true,
  "clickEvent": {
    "action": "change_page",
    "value": "3"
  }
}
```

### `run_command` security gating

Because lore packs are frequently installed from third-party sources, `run_command` clicks are **disabled by default**. Operators who specifically want clickable commands inside books must opt in inside `<world>/serverconfig/rpg_lore/server.toml`:

```toml
[reader]
allowRunCommandClicks = true
```

> [!NOTE]
> Because `reader.allowRunCommandClicks` is synced to clients inside the Codex player-state packet, `codex.enabled` must remain `true` for clients to receive the opt-in flag.

## Translate components

You can use vanilla `"translate"` components backed by translation keys in your resource pack:

```json
{
  "translate": "my_pack.lore.chapter_one",
  "with": ["Argonath"]
}
```

## Auto-generated title page & content layout

Page `0` is rendered inside an **ornamental bookplate frame with gold-accented corner brackets**, generated automatically from `title`, `title_color`, `author`, and `author_color` (`CodexColorUtil.ensureParchmentContrast` clamps colors into deep manuscript ink tones with max RGB channel `<= 44`, pulling bright yellows/golds toward rich sepia-bronze against cream parchment):

1. **Title:** Drawn at `1.5×` base size, bold and centered, across at most **2 lines**. RPG Lore tests scale multipliers from `1.0` down to `0.75` in `0.05` steps and chooses the largest multiplier that fits two lines. If the title still exceeds two lines at `0.75`, the second line is truncated with `...`.
2. **Ornament:** A drawn **diamond fleuron divider** centered below the title.
3. **Author:** `By <author>` drawn in regular weight, centered below the ornament in deep sepia ink (or clamped `author_color`), wrapped to the `114` px page text width and truncated with `...` only if it runs out of vertical space inside the frame.

On **content pages (`page 1+`)**, `BookTextLayout.lineStep` adapts vertical line spacing from `11px` on short pages/TOCs down to `9px` on dense pages (`128px` text height), colored spans pass through `CodexColorUtil.ensureParchmentContrast`, custom dark-ink page arrows handle navigation, and hovering clickable lines shows a subtle tint highlight + left accent bar (plus a `Page X of Y` hover tooltip on `change_page` links).

## Complete copy-pasteable example

Drop this directly into `config/rpg_lore/books/interactive_text_example.json` (also available in [interactive_text_example.json](examples/interactive_text_example.json)), reload with `/rpglore reload`, inspect diagnostics with `/rpglore validate rpg_lore:interactive_text_example`, and test it with `/rpglore give @s rpg_lore:interactive_text_example`:

```json
{
  "title": "The Exceedingly Long Chronicle of the Twelve Fallen Kings of",
  "author": "Reader Test",
  "generation": 0,
  "weight": 1.0,
  "title_color": "FFD700",
  "description": "A test book for hover and click events in the lore reader.",
  "category": "Testing",
  "drop_conditions": {
    "require_player_kill": true
  },
  "pages": [
    "{\"text\":\"\",\"extra\":[{\"text\":\"Reader test page one.\\n\\n\"},{\"text\":\"Hover me\",\"color\":\"gold\",\"hoverEvent\":{\"action\":\"show_text\",\"contents\":{\"text\":\"A whispered marginal note.\",\"color\":\"gray\",\"italic\":true}}},{\"text\":\" - a show_text tooltip.\\n\\n\"},{\"text\":\"Suggest a command\",\"color\":\"aqua\",\"underlined\":true,\"clickEvent\":{\"action\":\"suggest_command\",\"value\":\"/rpglore validate\"}},{\"text\":\"\\n\\n\"},{\"text\":\"Copy to clipboard\",\"color\":\"green\",\"underlined\":true,\"clickEvent\":{\"action\":\"copy_to_clipboard\",\"value\":\"rpg_lore:interactive_text_example\"}}]}",
    "{\"text\":\"\",\"extra\":[{\"text\":\"Reader test page two.\\n\\n\"},{\"text\":\"Open a URL\",\"color\":\"blue\",\"underlined\":true,\"clickEvent\":{\"action\":\"open_url\",\"value\":\"https://www.minecraft.net\"}},{\"text\":\" - shows the vanilla confirm screen.\\n\\n\"},{\"text\":\"Jump to page 3\",\"color\":\"dark_purple\",\"underlined\":true,\"clickEvent\":{\"action\":\"change_page\",\"value\":\"3\"}},{\"text\":\"\\n\\n\"},{\"text\":\"Run a command\",\"color\":\"red\",\"underlined\":true,\"hoverEvent\":{\"action\":\"show_text\",\"contents\":{\"text\":\"Blocked unless reader.allowRunCommandClicks is true\"}},\"clickEvent\":{\"action\":\"run_command\",\"value\":\"/say lore book click\"}}]}",
    "{\"text\":\"\",\"extra\":[{\"text\":\"Reader test page three.\\n\\n\"},{\"text\":\"Back to page 1\",\"color\":\"dark_purple\",\"underlined\":true,\"clickEvent\":{\"action\":\"change_page\",\"value\":\"1\"}},{\"text\":\"\\n\\nAlso check the title page: the 60-character title above should wrap to two lines, shrink one step at a time, and never overlap the ornament or author.\"}]}"
  ]
}
```
