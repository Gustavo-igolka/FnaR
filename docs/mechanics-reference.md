# FnaR — Mechanics Reference

This document is the consolidated reference for gameplay mechanics discussed and specified for FnaR. It separates features confirmed in the code/in-game from mechanics that have only been designed. A mechanic being documented does not automatically mean it is implemented.

## Status legend

- **Tested** — implemented and confirmed working in Minecraft.
- **Implemented / testing status unknown** — code exists, but current in-game confirmation is not recorded here.
- **Designed** — mechanic has been specified, but implementation is not confirmed.
- **Partially specified** — core idea is known; important timings, values, or edge cases remain open.
- **Reserved** — character/system is listed for future design; no mechanic has been specified.

---

# 1. Main game modes

## Main menu and game mode selection
**Status: Designed**

The main menu offers:
- **Story Mode** — a sequence of nights/rounds with a gradually increasing roster of active animatronics.
- **Free Play** — the player configures the AI level of each animatronic individually.

## Free Play
**Status: Designed**

- The player chooses the AI/intelligence level for every animatronic.
- AI level **0** means that the animatronic is disabled.
- The player can choose which threats to enable and how difficult each one should be.

## Story Mode
**Status: Designed; implementation intentionally postponed until the roster is large enough**

- Story Mode consists of sequential rounds.
- Animatronics selected in earlier rounds remain active in later rounds.
- Each new round offers a new selection of animatronics; already selected animatronics must not appear again as new candidates.
- First round: **5 candidates**.
- Later rounds: **4 new candidates**.
- Every selected animatronic uses **AI 7** in Story Mode.
- Nights are shorter than in Free Play.

### Difficulty selection

| Difficulty | First round: choose from 5 | Each later round: choose from 4 |
|---|---:|---:|
| Easy | 2 | 1 |
| Normal | 3 | 2 |
| Hard | 4 | 3 |

The more animatronics the player selects, the harder the run becomes.

### Story Mode economy
**Status: Designed**

- The player earns money for surviving against selected animatronics.
- Harder animatronics give a larger reward.
- The agreed reward formula is **original animatronic price / 100**.
- The minimum original price used for the reward calculation is **$500**.
- The exact final payout algorithm and whether a payout is also shown after victory remain undecided.

---

# 2. Office and player equipment

## Office doors
**Status: Implemented; door behavior was tested**

- The office has left and right doors.
- Door-based animatronics use the door state to determine whether they can enter or must change behavior.
- A closed door is treated as an actual obstacle by the door-route movement logic; animatronics should not simply walk around it.
- Exact behavior is animatronic-specific: some turn around, while others wait until the door opens.

## Flashlight
**Status: Tested**

- Press **Z** to toggle the flashlight.
- The flashlight produces dynamic light at approximately level 12.
- The light is projected along the player's view ray, up to approximately 12 blocks.
- Solid obstacles stop the light; unloaded chunks are not traversed.
- Occasional END_ROD particles provide a visual indication of the beam.
- Flashlight use drains office power by **0.8% per second**.
- Temporary light blocks are tracked and removed when the flashlight is disabled or the game stops/resets.
- Animatronics may have different flashlight interactions: some are repelled, some must be illuminated for a duration, and some punish the player for shining the flashlight on them.

## Mask
**Status: Implemented; basic overlay/state exists, full encounter behavior is animatronic-specific**

- The player can equip the mask.
- The mask has a first-person overlay with darkened edges and a narrow viewing opening.
- The mask state is synchronized to the client.
- Mask use and camera mode are mutually exclusive.
- Several animatronics require the player to equip the mask as a defensive response.
- The exact mask controls and timing windows are not globally defined; each encounter specifies its own response.

## Cameras / tablet
**Status: Camera system implemented; individual threats and some camera interactions are designed**

- The player can open the tablet and view configured camera points.
- Pressing **S** toggles camera mode.
- Arrow keys switch between configured camera points.
- Camera positions are saved in persistent NBT data as position and view direction.
- The `/fnaf camera add` command saves the player's current position and facing as a camera point.
- The `/fnaf camera list` command lists configured camera points.
- The `/fnaf camera clear` command clears configured camera points.
- Camera anchors are invisible, invulnerable, no-gravity ArmorStands.
- Camera mode drains office power by **0.35% per second**.
- Camera mode and mask use are mutually exclusive.
- The flashlight can still be used while viewing cameras.
- The camera system can host animatronic-specific interactions, such as the Puppet's music box, Mangle's camera encounter, Phantoms, and Springtrap's audio lure.

## Power system
**Status: Tested**

- The night begins with **100% power**.
- Flashlight: **0.8% per second**.
- Cameras: **0.35% per second**.
- Each closed office door: **0.15% per second**.
- When power reaches **0%**:
  - the flashlight switches off;
  - camera mode is disabled;
  - the mask is removed;
  - both office doors open;
  - the player receives a notification.
- At 0% power, the player cannot close the doors or turn on the flashlight/cameras.
- Power is a shared resource; the listed equipment drains it while active.

## Guard positioning and camera presentation
**Status: Tested**

- The guard's sitting position is lowered by **0.35 blocks**.
- The mask state and overlay are synchronized to the client.
- Camera points persist in NBT, including position and yaw/pitch.
- Camera mode switches the player's view to the selected camera anchor and restores the player's normal camera when exited.
- Camera anchors are cleaned up when the relevant game/session stops.

---

# 3. Shared animatronic systems

## Front office window queue
**Status: Designed**

Only one animatronic may occupy the front office window at a time.

1. An animatronic requests access to the window.
2. If the window is empty, it may appear.
3. If another animatronic occupies the window, the request waits.
4. When the current occupant leaves, the next eligible request may be processed.

Known users of this system:
- Endo-01.
- Withered Foxy.

Queue ordering, priority, duplicate requests, and cancellation rules are not yet specified.

## Ventilation network
**Status: Designed**

The ventilation system is a separate movement network shown on the tablet.

- Press **Q** while the tablet is open to switch to the ventilation panel.
- The ventilation map is a top-down grid of **5 columns × 3 rows**.
- Animatronics are shown as icons in their current cells.
- Animatronics enter from the top edge.
- Two exits at the bottom correspond to the left and right physical office vents.
- The two physical office openings have no shutters or closing doors.
- An animatronic's grid position and its physical office presence must remain synchronized.
- The player can use tools on the ventilation map.
- One planned tool is an audio lure that affects animatronics within a radius.
- The lure may attract or repel an animatronic; its response depends on the character.
- The lure influences movement; it does not teleport animatronics.

## Audio lure
**Status: Designed; behavior varies by animatronic**

Known character-specific responses:
- **Withered Chica:** affected by the lure; exact direction/effectiveness still to be specified.
- **Toy Bonnie:** affected less than Withered Chica.
- **Balloon Boy:** completely ignores the lure.
- **Endo-02:** responds with a guaranteed **100%** chance and moves toward the sound.
- **Springtrap:** a special camera-interface lure produces a sound that attracts him; after reaching the lure location he waits for a while, then resumes moving toward the office.

The lure's radius, duration, cooldown, resource cost, and general pathfinding rules remain unspecified.

## Point-and-click threat interaction
**Status: Designed**

A threat can spawn a clickable object at a designated point. The player must click the correct object before a timer expires. The object may use sound to draw attention. If the timer expires, the responsible animatronic applies its failure consequence.

Initial use: Toy Chica's cupcake.

---

# 4. Animatronic mechanics

The following entries record the mechanics described for the project. Unless explicitly marked otherwise in the office/equipment sections, their implementation is **designed**, not confirmed.

## FNaF 1

### Freddy
- Classic Freddy animatronic.
- The basic classic animatronic movement/office framework exists in the project.
- Character-specific route, timing, and AI scaling are not fully recorded in this reference.

### Bonnie
- Classic Bonnie animatronic.
- Uses the classic animatronic framework.
- Character-specific route, timing, and AI scaling are not fully recorded in this reference.

### Chica
- Classic Chica animatronic.
- Uses the classic animatronic framework.
- Character-specific route, timing, and AI scaling are not fully recorded in this reference.

### Foxy
- Classic Foxy animatronic.
- Uses the classic animatronic framework.
- Character-specific route, timing, and AI scaling are not fully recorded in this reference.

### Golden Freddy
**Status: Designed**
- When the player closes the tablet, Golden Freddy has a chance to appear in the office.
- The player must quickly equip the mask.
- Equipping the mask makes him disappear immediately.
- AI level affects appearance frequency.
- He is an office encounter and does not occupy the front window.

### Endo-01
**Status: Designed**
- Appears at the front office window.
- Shining the flashlight on Endo-01 kills the player.
- He disappears automatically after several seconds.
- AI level affects appearance frequency.
- Uses the shared front-window queue.

---

## FNaF 2

### Withered Freddy (Old Freddy)
**Status: Designed**
- Moves very slowly from the right office door toward the left door.
- If the next door is closed, he turns around and walks toward the opposite door.
- Continues moving between the doors, reversing direction when blocked.
- AI level affects movement speed.
- The mechanic requires sustained player attention.

### Withered Bonnie
**Status: Designed**
- Appears directly in front of the player in the office.
- The player must quickly equip the mask.
- The office light flickers during the encounter.
- He does not disappear immediately; the encounter lasts several seconds.
- After the encounter, he disappears.
- AI affects appearance frequency.
- The exact failure consequence for not equipping the mask is not specified.

### Withered Chica
**Status: Designed**
- Crawls through the ventilation network toward the office.
- The audio lure can influence her movement.
- When she enters the office, the player has a limited time to equip the mask.
- If the mask is equipped in time, she leaves.
- Exact AI scaling and timer values are not specified.

### Withered Foxy
**Status: Designed**
- Appears at the front office window.
- The player must continuously shine the flashlight on him for several seconds.
- If the required exposure is completed, he leaves.
- If the player fails to drive him away in time, he kills the player.
- AI affects appearance frequency.
- Uses the shared front-window queue.

### Toy Freddy
**Status: Reserved**
- Added to the planned roster.
- Mechanics and AI behavior have not yet been specified.

### Toy Bonnie
**Status: Designed**
- Crawls through the ventilation network.
- The audio lure affects him less than it affects Withered Chica.
- When he enters the office, the player has less time to equip the mask than with Withered Chica.
- He is louder than Withered Chica.
- His spoken phrases appear as subtitles.
- Exact AI scaling and timing values are not specified.

### Toy Chica
**Status: Designed**
- When the player closes the tablet, a cupcake may appear at one of the designated points.
- The cupcake makes sounds to draw attention.
- The player must click the cupcake to remove it.
- If the player does not click it before the timer expires, Toy Chica kills the player.
- AI affects the chance/frequency of triggering the encounter.

### Mangle
**Status: Designed**
- When the player opens the tablet, Mangle may appear on one camera and obstruct its view.
- Watching the camera occupied by Mangle for too long kills the player.
- Closing the tablet or switching to another camera resets the kill timer.
- AI affects appearance frequency and the kill timer.

### Balloon Boy
**Status: Designed**
- Crawls through the ventilation network.
- Ignores the audio lure.
- If he enters the office while the player is wearing the mask, he retreats.
- If the player is not wearing the mask, he disables the flashlight and laughs.
- AI scaling and flashlight recovery conditions are not specified.

### JJ
**Status: Designed**
- Appears at one of the office doors.
- If that door is closed, she disappears.
- If the door is open, she disables the flashlight.
- AI scaling and flashlight recovery conditions are not specified.

### Puppet (Marionette)
**Status: Designed**
- One camera shows the Puppet's box and a music-box charge meter.
- The charge gradually depletes.
- If it reaches zero, the Puppet kills the player.
- A button on the same camera restores the charge to maximum.
- AI level increases the depletion rate.

### Shadow Freddy
**Status: Designed**
- After the tablet is closed, he may appear directly in front of the player.
- The chance increases with each in-game hour, reaching 100%.
- When he appears, office lighting is completely disabled.
- The flashlight remains the only available light source.
- The event can happen only once per night.
- Higher AI increases the blackout duration.

### Shadow Bonnie (RWQFSFASXC)
**Status: Designed**
- Appears in the office and gradually becomes visible.
- If he becomes fully visible, he kills the player.
- Shining the flashlight on him makes him disappear.
- He cannot begin appearing while the flashlight is shining.
- Higher AI makes him become visible faster.

### Endo-02
**Status: Designed**
- Crawls through the ventilation network.
- Responds to the audio lure with a guaranteed 100% chance.
- Moves toward the sound source.
- If it reaches the office, nothing can stop it and the player dies.
- AI scaling is not specified.

---

## FNaF 3

### Springtrap
**Status: Designed**
- Follows a free route from a designated starting point toward the office.
- A special lure button appears in the camera interface.
- Activating the button creates a sound that attracts Springtrap.
- He moves toward the sound source.
- After reaching the associated location, he waits there for a while.
- When the wait ends, he resumes moving toward the office.
- He moves slowly.
- If he reaches the office, the player dies; no defensive action can stop him at that point.
- AI scaling, lure cooldown, and exact waiting duration are not specified.

### Phantom Animatronics (one combined roster entry)
**Status: Designed**
- Any phantom may appear on a camera while the player is viewing the camera system.
- Watching a phantom for too long triggers an attack that forcibly exits the camera interface.
- Turning on the camera light and shining it on the phantom makes it disappear.
- Phantom attacks cannot kill the player.
- All FNaF 3 phantoms count as one combined animatronic entry, not separate entries.

### Spring Bonnie
**Status: Reserved**
- Listed as a future roster entry.
- Mechanics have not yet been specified.

---

## FNaF 4

### Nightmare Freddy
**Status: Designed**
- Freddles appear at locations around the office.
- Shining the flashlight on Freddles makes them disappear.
- Freddles scream.
- If enough Freddles accumulate and a timer expires, Nightmare Freddy appears and kills the player.
- Freddles are subordinate entities, not separate roster animatronics.

### Nightmare Bonnie
**Status: Designed**
- A sound from the left or right side indicates his approach.
- The player must shine the flashlight down the passage on the side where the sound was heard.
- If the door in front of him is closed, he waits until it opens.
- A closed door delays him; it does not make him leave.

### Nightmare Chica
**Status: Designed**
- Moves along the window from left to right.
- Around the middle of the window, she turns her head toward the player.
- The player must equip the mask.
- After the mask is equipped, she turns away and continues to the end of the window.

### Nightmare Foxy
**Status: Designed**
- A timer appears.
- When the timer expires, Nightmare Foxy appears in the window.
- The player must equip the mask in time to avoid being killed.

### Nightmare Fredbear
**Status: Designed**
- Slowly closes his jaw around the player's face.
- The player must repeatedly turn their view back and forth.
- Repeated view rotation makes his jaw open again.

### Plushtrap
**Status: Designed**
- Appears behind the window and moves toward either the left or right side.
- The player must shine the flashlight on the side he moves toward to make him leave.
- If the door on that side is closed, he waits until it opens.

### Nightmarionne
**Status: Designed**
- Appears near either the left or right door.
- The player must avoid looking at it so that it leaves.
- Looking at it for several seconds kills the player.

### Nightmare
**Status: Reserved**
- Mechanics have not yet been specified.

### Jack-O-Bonnie
**Status: Reserved**
- Mechanics have not yet been specified.

### Jack-O-Chica
**Status: Reserved**
- Mechanics have not yet been specified.

### Nightmare Mangle
**Status: Reserved**
- Mechanics have not yet been specified.

### Nightmare Balloon Boy
**Status: Reserved**
- Mechanics have not yet been specified.

### Fredbear
**Status: Reserved**
- Mechanics have not yet been specified.

---

# 5. Implementation notes and unresolved values

Many animatronic concepts are specified at the behavior level, but their exact numbers and edge cases remain open. Do not invent values during implementation. Confirm these with the project owner before finalizing behavior:

- AI appearance probabilities and movement speeds where not explicitly defined.
- Exact encounter timers and mask-response windows.
- Exact flashlight exposure duration for Withered Foxy.
- Exact time before Endo-01 disappears.
- Withered Bonnie's failure consequence if the mask is not equipped.
- Ventilation pathfinding, movement speed, lure radius/duration/cooldown, and lure resource cost.
- Front-window queue ordering, priorities, request cancellation, and duplicate handling.
- Exact power recovery/refill behavior, if any.
- Exact office entry behavior for each animatronic.
- Exact AI scaling for characters where it is marked unspecified.
- Story Mode total round count, victory condition, night duration, payout timing, and final payout calculation.

## Related design document

The detailed animatronic backlog remains the source document for per-character implementation notes and open design questions:
`docs/animatronic-implementation-backlog.md`.

This consolidated reference is intended to make the project's mechanics easy to review in one place. When a mechanic changes, update this file and the detailed backlog together.
