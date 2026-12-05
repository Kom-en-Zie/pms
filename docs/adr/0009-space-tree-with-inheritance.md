# 0009. One space tree with inherited access, settings and definitions

- Status: Accepted
- Date: 2026-12-05

## Context

Work is organised in spaces, which can be nested. Teams want to define stages, custom fields and
settings once and reuse them in nested spaces, and to give access per space, often based on
Planning Center teams and positions. Permissions in a nested space must never be lower than in the
space above it.

## Decision

- Spaces form **one tree** with a single **GLOBAL** root (`parent_id`, no join table). Every other
  space has exactly one parent. The database enforces a single root, a parent for every non-root
  space and the absence of cycles (trigger with an advisory lock).
- **Access** is granted per space to a user, a directory group or all users, with the ordered
  levels `VIEW < COMMENT < EDIT < MANAGE`. The effective level is the **maximum** over all matching
  grants on the space and its ancestors. Grants can only add access; there are no deny rules.
- **Settings** are key/JSON pairs per space; the deepest space that sets a key wins, then the code
  default.
- **Workflows** (ordered stage sets) and **property definitions** are owned by a space and usable
  in its whole subtree. Each list picks a workflow; each property is either applied to all lists
  below its space or opted into per list.
- The resolution rules are pure Kotlin in `:shared` (`SpaceTree`, `AccessResolver`,
  `SettingsResolver`, `EffectiveProperties`) so the backend and clients apply the same rules.

## Consequences

- One place to define org-wide things (GLOBAL), simple overrides lower in the tree.
- No deny rules: hiding a sub-space from people who can see its parent is impossible by design. Put
  confidential work in a separate top-level space instead.
- The backend keeps the whole tree and all grants in memory (they are small) and reloads them when
  spaces or grants change. If the tree ever grows very large, switch to recursive SQL.
- Moving a space or list to another branch must check that its workflow and properties are still
  reachable from the new place.
