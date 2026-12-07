# QCopy — UI/UX & Theme Specification (`docs/UI_SPEC.md`)

- **Archetype:** Cobalt-Sky & Mint **2.5D Satin Slab Frosted Liquid Glass** (KAIZEN-008, KAIZEN-009, KAIZEN-018, KAIZEN-019, KAIZEN-020).
- **Reference Inspiration:** Dribbble Privacy Utility Glass UI (`https://dribbble.com/tags/mobile-ui-design`), Adobe Stock Pastel Liquid Glass (`https://stock.adobe.com/th/search?k=mobile+ui&asset_id=1447990742`).
- **Color Tokens:**
  - **Light (Ceramic Frosted):** Surface `#F1F6FC`, Frosted Card `rgba(255,255,255,0.82)`, Soft Rim `#FFFFFF`, Ink `#0E1A2B`, Muted `#596B82`.
  - **Dark (Carbon Frosted):** Surface `#080D16`, Frosted Card `rgba(18,27,42,0.84)`, Soft Rim `rgba(255,255,255,0.14)`, Ink `#F1F6FD`, Muted `#8EA3BD`.
  - **Accent Gradient:** Satin Cobalt (`#2563EB` -> `#1D4ED8`), Secondary Sky (`#0EA5E9`).
- **2.5D Satin Slab & Compact Viewport:**
  - Interactive zoomed-out full-card preview canvas by default (`CopyCanvasView`) with one-tap mode switches (`Redaction Mask` | `Watermark & Sign`).
  - Zero emojis on controls/cards/tabs — 24dp monochrome VectorDrawables (`ic_menu`, `ic_photo`, `ic_blur`, `ic_bar`, `ic_undo`, `ic_edit`, `ic_save`, `ic_share`).
  - Secondary settings (Language `EN/TH`, Light/Dark theme, Upgrade Pro `฿49`, Restore Purchase, Privacy info) inside the 3-line Menu (`ic_menu`).
