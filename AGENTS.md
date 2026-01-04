# 🤖 Jules Agent Configuration: WTMI (Way Too Many Ingredients)

## 1. Project Overview
- **Name:** Way Too Many Ingredients (WTMI)
- **Type:** Cobblemon Side-Mod
- **Framework:** Architectury
- **Language:** Java 21
- **Goal:** Implement Sandwich Boost mechanics from Pokémon Scarlet & Violet in Cobblemon

WTMI is a **mechanics port**, not a content mod.
The goal is to faithfully reproduce **Sandwich Powers** using Cobblemon systems where possible.

---

## 2. Reference Repositories (READ-ONLY)
| Path | Purpose |
|----|--------|
| `/home/jules/reference-repos/cobblemon` | Pokémon data, aspects, properties, encounter logic |
| `/home/jules/reference-repos/cobblemon-showdown` | Reference for power effects that interact with battles |

Never edit reference repositories.

---

## 3. Core Design Philosophy
> **Sandwiches do not add new Pokémon behavior.  
> They modify probabilities, rates, and outcomes.**

Therefore:
- Sandwich effects must be **modifiers**, not replacements
- Prefer **existing Cobblemon hooks** over custom systems
- Effects should be stackable, inspectable, and reversible

---

## 4. Task Modes

### Mode A — DISCOVERY
- Analyze how Sandwich Powers work in Scarlet/Violet:
    - Encounter Power
    - Exp Power
    - Catch Power
    - Item Drop Power
- Map each effect to Cobblemon systems:
    - spawning
    - loot tables
    - XP calculation
    - capture logic
- Produce documentation before coding

### Mode B — IMPLEMENTATION
- Implement effects as:
    - properties
    - aspects
    - modifiers
- Effects must:
    - have clear duration
    - be removable
    - not leak after expiration

---

## 5. Data-Driven First (CRITICAL)

- Sandwiches
- Ingredients
- Condiments
- Resulting Powers

**All of these must be data-driven.**

Prefer:
- Datapack JSON
- Codec-backed registries
- Minimal Java glue

Java code must never encode balance values.

---

## 6. Persistence & Scope Rules
- Sandwich effects are:
    - player-scoped
    - time-limited
- Effects must:
    - persist across dimension changes
    - expire correctly
    - not persist across server restarts unless explicitly designed

Document all persistence decisions.

---

## 7. Research Requirement
Before implementing any Sandwich Power:
- Identify the closest Cobblemon system it modifies
- Cite the Cobblemon class or event used
- Explain why this hook is correct

---

## 8. Anti-Patterns
- ❌ Hardcoding power effects
- ❌ Replacing Cobblemon logic wholesale
- ❌ Global static buffs
- ❌ Effects without expiration handling

---

## 9. Guiding Principle
> **WTMI enhances the game loop without redefining it.**  
> If a Sandwich Power cannot be cleanly expressed as a modifier, the design must be reconsidered.
