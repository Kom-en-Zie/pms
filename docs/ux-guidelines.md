# UX & UI guidelines

PMS is used by volunteers of the Kom en Zie technical teams, often on a phone, often in a hurry,
and sometimes in a dimmed auditorium during a service. Two goals drive every design decision:

1. **Simplicity.** Someone who opens PMS once a month should get their task done without help.
2. **Mobile first.** Design for a phone, then make good use of the extra space on tablets and
   desktops. Desktop is still a first-class experience, not an afterthought.

## Principles

- **One primary action per screen.** Make it visually obvious (a primary button, or the floating
  action on phones). Secondary actions go in overflow menus or detail screens.
- **Fewer fields, smart defaults.** Only ask for what is needed now. Pre-fill what we can know
  (today's date, the current user, the last used value).
- **Plain language.** Use the words the team uses, not database or technical terms. Short labels,
  and no jargon in error messages: say what happened and what to do next.
- **Forgiving.** Prefer undo (snackbar) over "Are you sure?" dialogs. Only confirm actions that
  are destructive and cannot be undone.
- **Always show state.** Every screen has designed loading, empty, error and offline states.
- **Consistent.** Reuse components from `nl.komenzie.pms.app.designsystem` rather than styling
  one-offs.

## Layout: mobile first, adaptive

Use **window size classes** (`currentWindowAdaptiveInfo()` from `material3-adaptive`, or
`isWide()`/`isExpanded()`) to adapt the layout, never the platform. A narrow desktop window should
look like a phone.

| Width class | Breakpoint | Typical device | Layout |
|-------------|------------|----------------|--------|
| Compact     | < 600 dp   | Phone (portrait) | Single pane; tabs in a **bottom bar** |
| Medium      | 600–839 dp | Tablet, foldable, small window | Single pane; tabs in a **bottom bar** |
| Expanded+   | ≥ 840 dp   | Desktop, large tablet | **List-detail** two panes; tabs in the **top bar** |

- **Everything is shown for one space**, picked with the switcher at the top left ("PMS | space
  name", or "Kom en Zie" for the global space). On wide screens it opens a dropdown with the
  nested tree of spaces, on narrower ones a full-screen modal. The global space shows all of
  Kom en Zie.
- The tabs are the pages of that space: **Home** (sub-spaces, running projects, sections),
  **Secties**, **Projecten**, **Mijn werk** and **Instellingen** (only for those who manage the
  space). Lists and "Mijn werk" include the sub-spaces, grouped per space.
- The bar (Tractie's navigation bar in Kom en Zie's colours) is black and always at the top, with
  the switcher, the bell and the account button. `AppShell` puts the tabs in it on expanded
  widths, and in a black bottom bar (within thumb reach) below that.
- **Notifications are a flyout** (Tractie's side panel), opened with the bell. On expanded widths
  it docks beside the screen like a task beside its list, so opening a notification shows its task
  in the main area while the list stays. On narrower windows it slides in over the screen and closes
  when a notification is opened.
- **A task's conversation** (comments, with its history folded in between) is its own pane. With
  800 dp or more for the task, it sits beside the task at the right; beside a list, the task's
  pane doubles to make room, as far as the list keeps 360 dp. With less room, a sticky footer
  shows the start of the newest comment or change and when it was, with a dot for unread
  comments, and opens the conversation sliding in from the right: within the pane beside a list,
  or as a screen of its own on phones (so the back button closes it).
- Keep **3 to 5 tabs**.
- On large screens, use the space for **more context** (list + detail side by side), not for
  stretched forms. Limit text and form content to a readable width (about 600–700 dp).
- Design every screen at **360 × 640 dp** first. It must work there without horizontal scrolling.

## Touch & interaction

- Touch targets are at least **48 × 48 dp**.
- Put primary actions **within thumb reach** (bottom of the screen) on compact layouts.
- Support **keyboard and mouse** on desktop: tab order, Enter to submit, Esc to close dialogs,
  hover states, and right-click where it is natural.
- The **on-screen keyboard** shrinks the window instead of covering it, so the field being typed in
  stays in view above it (in a scrolling list, Compose scrolls it there). While it is open, hide
  what only takes room, such as the bottom bar and the conversation footer (`Platform.keyboardOpen`).
- Never rely on gestures alone (swipe to delete) without a visible alternative.
- Hover only adds a preview, never something you can't reach otherwise. Resting the mouse on an
  @-mention shows that person's card attached to the name; a click (or a tap on touch screens)
  opens their profile as a modal with a cross at the top right. Like every modal that shows
  something, it also closes with Escape, a click outside and the back button: it has a route of its
  own (`/mensen/<id>`) over the screen it was opened from.

## Visual design

- The design language is the NS's **Tractie** design system, built as PMS's own components in
  `designsystem/` (ADR 0013). They are calm: thin borders, small radii (3, 6 and 12 dp), bold
  headings, quiet hover and pressed tints, and no ripples.
- The brand is **Kom en Zie**: black with the logo's gold-to-white gradient as the only accent
  (primary buttons, the selected navigation item). Gold is never used as a flat colour. In the
  light theme the gradient sits on black; in the dark theme the gradient is the fill.
- Support **light and dark themes**, following the system setting by default. Dark mode is not
  a luxury for a team that often works in a dark auditorium. Under Account → Weergave, people
  can choose light or dark for one device instead.
- Colour contrast meets **WCAG 2.2 AA**: 4.5:1 for text, 3:1 for large text and UI components.
- Never use colour as the only signal. Pair it with an icon or text (e.g. status chips).
- Use the type scale (`PmsTheme.type`: title, heading, subheading, body, bodySmall, label,
  caption) and the colour roles (`PmsTheme.colors`). Don't set custom font sizes or colours in
  screens.

## Motion

Animations confirm what happened; they never make anyone wait.

- Durations: 120 ms (`Motion.FAST`) for fades and colour changes, 180 ms (`Motion.NORMAL`) for
  screen transitions, at most 220 ms. Everything stays interactive while it animates.
- Lists animate items in, out and into their new place (`Modifier.animateItem` with the
  `Motion` specs). Screens slide in a short distance and fade.
- Changes show immediately (optimistic updates); the server catches up.
- Repetitive work should not need the mouse: quick-add fields keep focus after Enter, Escape
  cancels inline edits, Ctrl/Cmd+Enter posts comments and saves descriptions. In the @-suggestions
  the first person is highlighted; Tab, Shift+Tab or the arrow keys move the highlight, Enter picks
  and Escape closes them. A mention in a text field edits as one character and one word
  (Backspace, Option/Ctrl+Backspace, the arrow keys), never as the code behind it.

## Accessibility

- Every icon-only button has a `contentDescription`.
- Text scales with the user's font size setting. Test at 200%.
- Make semantics explicit for custom components (`Modifier.semantics`).
- Show focus clearly for keyboard users.

## Language & text

- UI text lives in Compose resources (`composeResources/values/strings.xml`), never hard-coded.
- The default UI language is **Dutch**, since the users are Dutch-speaking volunteers. Add other
  languages as `values-<lang>/strings.xml` when needed.
- Format dates, times and numbers for the user's locale.

## Performance on mobile

- The web app's first load downloads the Wasm runtime, which is several MB compressed. Later
  visits use the browser cache. Keep the first screen lightweight and show progress quickly.
- Avoid loading large lists in one go. Page or lazy-load (`LazyColumn`).
