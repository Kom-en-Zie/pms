# 0012. AsciiDoc for rich text, with attachment references and a per-task index

- Status: Accepted
- Date: 2026-12-05

## Context

Task descriptions, comments and rich-text properties need formatting and embedded files (photos of
broken equipment, quotes, cable diagrams). Every file a task uses, wherever it is referenced, must
show up in the task's attachments section and be easy to query.

## Decision

- All rich text is **AsciiDoc**, stored as plain text.
- Files are referenced as **`attachment:<uuid>`**, used as the target of the standard macros
  (`image::attachment:<uuid>[alt]`, `link:attachment:<uuid>[label]`), so the text stays valid
  AsciiDoc and readable without PMS. Renderers resolve the target to the download URL.
- `AttachmentReferences` in `:shared` finds references; `TaskAttachmentIndex` computes a task's
  complete set of references from uploads, description, comments and property values.
- The backend stores that set in `task_attachment` (with the source: upload, description, comment
  id or property id), **rebuilt in the same transaction** as every change to one of the sources.
- File bytes live in a storage backend (a Docker volume first) behind `storage_backend` +
  `storage_key`; the database holds metadata and a SHA-256 checksum.
- Access to a file follows the space it was uploaded in; referencing a file grants nothing.

## Consequences

- "All attachments of a task" is one indexed query, and the UI can show where each file is used.
- Every write path that touches rich text or property values must call
  `TaskAttachmentIndexer.reindex`. Tests cover the indexer; feature code must not forget the call.
- The client needs an AsciiDoc renderer for Compose. No mature Kotlin Multiplatform one exists yet;
  start with a subset (paragraphs, emphasis, lists, links, images) and grow it.
- Moving a task to another space doesn't move its files. People who can see the task but not the
  original space see a placeholder instead of the file.
