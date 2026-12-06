# Animatronic & Mechanics Implementation Backlog

This document tracks animatronics and shared gameplay mechanics planned for FnaR. Entries here are design specifications, not implemented features, unless their status explicitly says otherwise.

## Franchise scope

The planned source pool is the official Five Nights at Freddy's game series, starting with **Five Nights at Freddy's (2014)** and currently extending through **Five Nights at Freddy's: Secret of the Mimic (2025)**. Spin-offs and DLC can be considered separately; they are not automatically included in the main-game roster.

## Status legend

- **Planned** — concept recorded; not implemented.
- **In development** — implementation has started.
- **Implemented** — code is present; in-game testing may still be required.
- **Tested** — confirmed working in-game.

---

## Animatronics

### Golden Freddy

- **First appearance:** Five Nights at Freddy's (2014)
- **Categories:** Mask-based, Office
- **Status:** Planned
- **AI difficulty affects:** Appearance frequency.
- **Mechanics:**
  1. When the player closes the tablet, there is a chance for Golden Freddy to appear.
  2. If he appears, the player must quickly put on the mask.
  3. Equipping the mask makes Golden Freddy disappear immediately.
- **Implementation notes:**
  - Use the player-action event for tablet closure to trigger the appearance chance.
  - Use the mask-equipped event to remove Golden Freddy immediately.
  - AI 0 should disable him; exact appearance probabilities by AI level are not yet specified.
  - Golden Freddy is an Office animatronic, not a window occupant.

### Endo-01

- **First appearance:** Five Nights at Freddy's (2014)
- **Categories:** Office, Flashlight
- **Status:** Planned
- **AI difficulty affects:** Appearance frequency.
- **Mechanics:**
  1. Endo-01 appears at the front office window.
  2. If the player shines the flashlight on him, the player is killed.
  3. Endo-01 disappears automatically after several seconds.
- **Implementation notes:**
  - Use the configured front-window spawn point.
  - The flashlight interaction must detect Endo-01 as its target and trigger the lethal outcome.
  - Exact appearance probabilities and the duration before disappearing are not yet specified.
  - Endo-01 uses the shared window queue; he must not appear if another animatronic currently occupies the window.

---

## Shared mechanics

### Front-window queue

- **Status:** Planned
- **Rule:** Only one animatronic may occupy the front office window at a time.
- **Expected behavior:**
  1. An animatronic requests permission to appear at the window.
  2. If the window is empty, it may appear.
  3. If the window is occupied, the request waits in a queue.
  4. When the current occupant leaves or disappears, the next queued request may be processed.
- **Scope:** Shared by all animatronics whose mechanics use the front window.
- **Implementation notes:**
  - The queue is a shared window mechanic, not a separate animatronic.
  - It must prevent two window animatronics from occupying the window simultaneously.
  - Queue ordering, duplicate requests, cancellation, and priority rules have not yet been specified.

---

## Design decisions still open

- Golden Freddy's exact appearance chance for each AI level.
- Endo-01's exact appearance chance for each AI level.
- Endo-01's exact time before automatic disappearance.
- Front-window queue ordering and whether any animatronic can have priority.
- Whether window requests should expire or be cancelled when their requesting animatronic is no longer eligible to appear.
