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
  - Endo-01 uses the shared front-window queue; he must not appear if another animatronic currently occupies the window.

### Withered Foxy

- **First appearance:** Five Nights at Freddy's 2 (2014)
- **Categories:** Window, Office, Flashlight
- **Status:** Planned
- **AI difficulty affects:** Appearance frequency.
- **Mechanics:**
  1. Withered Foxy appears in the front office window.
  2. The player must shine the flashlight on him continuously for several seconds.
  3. If the player completes the required flashlight exposure, Withered Foxy leaves.
  4. If the player does not drive him away in time, he kills the player.
- **Implementation notes:**
  - Withered Foxy uses the shared front-window queue.
  - The flashlight must be aimed at Withered Foxy for the required duration; merely turning the flashlight on is not sufficient.
  - Exact required exposure duration and failure timeout are not yet specified.

### Withered Bonnie

- **First appearance:** Five Nights at Freddy's 2 (2014)
- **Categories:** Office, Mask-based
- **Status:** Planned
- **AI difficulty affects:** Appearance frequency.
- **Mechanics:**
  1. Withered Bonnie appears directly in front of the player in the office.
  2. The player must quickly equip the mask.
  3. During the encounter, the office light flickers.
  4. Withered Bonnie does not disappear immediately; the encounter takes several seconds.
  5. After the encounter, Withered Bonnie disappears.
- **Implementation notes:**
  - This is an office encounter, not a front-window appearance; it does not use the front-window queue.
  - The mask response and delayed disappearance should be handled as a timed encounter.
  - The exact encounter duration and the consequence of failing to equip the mask are not yet specified.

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
- **Scope:** Shared by all animatronics whose mechanics use the front window, including Endo-01 and Withered Foxy.
- **Implementation notes:**
  - The queue is a shared window mechanic, not a separate animatronic.
  - It must prevent two window animatronics from occupying the window simultaneously.
  - Queue ordering, duplicate requests, cancellation, and priority rules have not yet been specified.

---

## Design decisions still open

- Golden Freddy's exact appearance chance for each AI level.
- Endo-01's exact appearance chance for each AI level.
- Endo-01's exact time before automatic disappearance.
- Withered Foxy's exact required flashlight exposure duration.
- Withered Foxy's exact failure timeout before he attacks.
- Withered Bonnie's exact encounter duration.
- Withered Bonnie's exact consequence for failing to equip the mask.
- Front-window queue ordering and whether any animatronic can have priority.
- Whether window requests should expire or be cancelled when their requesting animatronic is no longer eligible to appear.
