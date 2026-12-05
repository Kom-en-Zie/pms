# 0013. Our own component library, following the Tractie design system

- Status: Accepted
- Date: 2026-12-05

## Context

The first UI used Material 3 (ADR 0004). The team found it busy: ripples, pill shapes, tonal
surfaces and many container colours competing for attention. PMS is a work tool used in a hurry,
and should look calm and businesslike.

[Tractie](https://blue-water-08c39b403.5.azurestaticapps.net/?path=/docs/tractie--docs) is the
design system the NS uses for its internal applications: web components with design tokens for
colour roles, typography, spacing, radii and shadows. It fits PMS's needs well. Its packages are
not public, though, and its brand assets (NS colours, logo, font and icons) belong to the NS.

## Decision

- Stop using `compose-material3` and the navigation suite. PMS has its own component library in
  `nl.komenzie.pms.app.designsystem`, built on Compose Foundation, that follows Tractie:
  - **Tokens:** Tractie's semantic colour roles (background, content, border, status colours)
    in light and dark, its Roboto type scale (larger on wide windows), the 4 dp spacing scale,
    radii of 3, 6 and 12 dp, thin borders and soft shadows. See `designsystem/theme/`.
  - **Interaction:** a light tint on hover, a stronger one when pressed, and a focus ring for the
    keyboard. No ripples.
  - **Components:**
    - buttons in three levels
    - fields with the label above
    - checkbox, toggle and chips
    - tabs with an underline
    - tags, tiles, dialogs and popover menus
    - toasts, inline messages and a loader
    - a navigation bar: black, at the top on wide windows and at the bottom on phones
- The brand on top is Kom en Zie's, not the NS's. Wherever Tractie uses its brand blue, PMS uses
  black with the logo's gold-to-white gradient as the accent (`designsystem/foundation/Accent.kt`).
  No NS colours, logo, font or icons are used. The icons are Lucide (ISC licence), whose thin
  outlines match Tractie.
- Components keep the names and parameters of the Material components they replaced (`Text`,
  `Button`, `OutlinedTextField`, `DropdownMenu`, `AlertDialog`, …), so screens read the same. Use
  theme values through `PmsTheme.colors`, `PmsTheme.type` and `PmsTheme.shapes`.
- Keep `material3-adaptive` only for window size classes. It has no visual components.

This replaces the Material 3 part of ADR 0004.

## Consequences

- The look is calm and consistent, and every detail is ours to tune. The web bundle no longer
  contains Material.
- We maintain the components ourselves, including accessibility semantics, focus and keyboard
  handling. New components need the same care: reuse the tokens, `StateLayerIndication` and
  `minimumTouchTarget`.
- Tractie is a reference, not a dependency. When it changes, PMS doesn't follow automatically.
