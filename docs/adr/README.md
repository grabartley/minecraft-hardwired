# Architecture Decision Records

These records capture **why** Hardwired is built the way it is. They are not specifications: what the mod does lives in [`../prd.md`](../prd.md), and the acceptance criteria for a specific piece of work live on the issue that owns it.

A record is historical. When a decision changes, add a new record superseding the old one rather than editing it, so the reasoning behind the original choice is not lost.

The engineering standards for every mod in this family are the [shared mod standards](https://github.com/grabartley/grabartley-plugins/blob/main/plugins/minecraft-modding/standards.md).

| Record | Decision |
|---|---|
| [0001](0001-a-linter-forbids-comments-rather-than-a-formatter-stripping-them.md) | A linter forbids comments rather than a formatter stripping them |
| [0002](0002-wire-is-saved-per-world.md) | Wire is saved per world, not per chunk |
| [0003](0003-voice-streams-short-reads-and-a-separate-client-command.md) | Voice uses short stream reads, and client settings have their own command |
| [0004](0004-cast-light-is-a-client-pass-over-vanilla-light.md) | Cast light is a client pass over vanilla light |
