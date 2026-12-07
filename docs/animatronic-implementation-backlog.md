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
- **Status:** Implemented (in-game testing required)
- **AI difficulty affects:** Appearance frequency.
- **Mechanics:**
  1. Every time the player closes the tablet, roll a chance of AI / 40.
  2. On success, Golden Freddy appears in the office.
  3. The player has 3 seconds to react.
  4. Equipping the mask makes Golden Freddy disappear immediately.
  5. Opening the tablet while Golden Freddy is present or allowing the 3-second timer to expire kills the player immediately.
  6. AI 0 disables the encounter.
- **Implementation notes:**
  - Golden Freddy is encounter-based and does not require a movement route.
  - The encounter is removed immediately by the mask; it is lethal if the tablet is opened or the timer expires.
  - Uses the office position in front of the guard.

### Endo-01

- **First appearance:** Five Nights at Freddy's (2014)
- **Categories:** Office, Flashlight, Front Window
- **Status:** Implemented (in-game testing required)
- **AI difficulty affects:** Appearance frequency.
- **Mechanics:**
  1. Every 10 seconds, roll a chance of AI / 30.
  2. On success, Endo-01 requests the shared front-window slot. If the window is occupied, he waits in the FIFO queue instead of cancelling the appearance.
  3. When the slot becomes available, Endo-01 appears with his head lowered.
  4. After 2 seconds, he raises his head toward the player and remains for 5 seconds.
  5. If the flashlight is aimed at the front window while his head is raised, he kills the player immediately.
  6. If not illuminated, he leaves after the 5-second raised-head phase.
  7. AI 0 disables the encounter.
- **Implementation notes:**
  - Waiting in the front-window queue does not consume the 2+5 second encounter timer.
  - The flashlight target must resolve to the front window; simply having the flashlight enabled while aimed elsewhere is safe.
  - Uses the configured `/fnaf window set` spawn point.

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

### Withered Chica

- **First appearance:** Five Nights at Freddy's 2 (2014)
- **Categories:** Ventilation, Office, Mask-based
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:**
  1. Withered Chica crawls through the ventilation network toward the office.
  2. The player can influence her movement with the audio lure.
  3. When she enters the office, the player has a limited amount of time to put on the mask.
  4. If the player puts on the mask in time, Withered Chica leaves.
- **Implementation notes:**
  - Uses the shared ventilation network and office ventilation entrances.
  - The audio lure can attract or repel her; the exact response direction and effectiveness are not yet specified.
  - The exact office response timer is not yet specified.

### Toy Bonnie

- **First appearance:** Five Nights at Freddy's 2 (2014)
- **Categories:** Ventilation, Office, Mask-based, Audio
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:**
  1. Toy Bonnie crawls through the ventilation network toward the office.
  2. The audio lure has less influence on him than it has on Withered Chica.
  3. When he enters the office, the player has less time to put on the mask than with Withered Chica.
  4. Toy Bonnie is louder than Withered Chica.
  5. Toy Bonnie speaks phrases that are displayed to the player as subtitles.
- **Implementation notes:**
  - Uses the shared ventilation network and office ventilation entrances.
  - His reduced susceptibility to the audio lure and shorter mask-response timer distinguish him from Withered Chica.
  - The exact audio-lure effectiveness, office response timer, voice lines, and subtitle presentation are not yet specified.

### Shadow Freddy

- **First appearance:** Five Nights at Freddy's 2 (2014)
- **Categories:** Office, Blackout
- **Status:** Planned
- **AI difficulty affects:** Duration of the blackout.
- **Mechanics:**
  1. When the player closes the tablet, there is a chance for Shadow Freddy to appear directly in front of the player.
  2. The chance of appearance increases with each in-game hour, reaching 100%.
  3. When Shadow Freddy appears, he completely shuts off the office lighting.
  4. The flashlight remains available as the only source of illumination.
  5. Shadow Freddy can trigger this event only once per night.
  6. Higher AI difficulty increases the duration of the complete blackout.
- **Implementation notes:**
  - The appearance check is triggered by tablet closure.
  - Track whether Shadow Freddy has already triggered during the current night; do not allow a second appearance.
  - The blackout must disable office lighting without disabling the player's flashlight.
  - The exact chance progression per hour, blackout duration by AI level, and what happens to Shadow Freddy when the blackout ends are not yet specified.

### Shadow Bonnie (RWQFSFASXC)

- **First appearance:** Five Nights at Freddy's 2 (2014)
- **Categories:** Office, Flashlight
- **Status:** Planned
- **AI difficulty affects:** Manifestation speed.
- **Mechanics:**
  1. Shadow Bonnie appears in the office and gradually becomes brighter/more visible.
  2. If he becomes sufficiently visible, he kills the player.
  3. Shining the flashlight on Shadow Bonnie makes him disappear.
  4. Shadow Bonnie cannot begin appearing while the flashlight is shining.
  5. Higher AI difficulty makes him become fully visible faster.
- **Implementation notes:**
  - The encounter is controlled by a gradual visibility/manifestation value.
  - Flashlight illumination must remove him, while active flashlight use must prevent a new appearance from starting.
  - The exact appearance conditions, manifestation duration by AI level, visibility threshold for the lethal outcome, and required flashlight targeting/illumination behavior are not yet specified.

### Withered Freddy

- **First appearance:** Five Nights at Freddy's 2 (2014)
- **Categories:** Door-based, Office
- **Status:** Planned
- **AI difficulty affects:** Movement speed.
- **Mechanics:**
  1. Withered Freddy moves very slowly from the right office door toward the left office door.
  2. If the next door he reaches is closed, he turns around and walks toward the opposite door.
  3. He continues moving between the two doors, changing direction whenever he encounters a closed door.
  4. Higher AI difficulty makes him move faster.
- **Implementation notes:**
  - This is a door-route animatronic; his movement is governed by the state of the two office doors.
  - A closed door makes him reverse direction rather than attempt to pass through it.
  - Exact movement speeds for each AI level and the behavior when both doors are open or both are closed are not yet specified.

### Toy Chica

- **First appearance:** Five Nights at Freddy's 2 (2014)
- **Categories:** Office, Point-and-click
- **Status:** Planned
- **AI difficulty affects:** Chance/frequency of triggering the cupcake encounter.
- **Mechanics:**
  1. When the player closes the tablet, there is a chance for a cupcake to appear at one of the designated points.
  2. The cupcake makes sounds to draw the player's attention.
  3. The player must click the cupcake to make it disappear.
  4. If the player does not click it before the allotted time expires, Toy Chica kills the player.
- **Implementation notes:**
  - The cupcake is the clickable target for the encounter; Toy Chica is the animatronic responsible for the lethal consequence.
  - The encounter uses a point-and-click interaction rather than the mask, flashlight, doors, or ventilation tools.
  - Use one of the configured interaction points for the cupcake's appearance.
  - AI 0 should disable Toy Chica; exact appearance probabilities by AI level are not yet specified.
  - The number and locations of cupcake spawn points, sound behavior, and response timer are not yet specified.

---

### Mangle

- **First appearance:** Five Nights at Freddy's 2 (2014)
- **Categories:** Cameras, Tablet, Office (lethal camera-staring encounter)
- **Status:** Planned
- **AI difficulty affects:** Appearance frequency and kill timer.
- **Mechanics:**
  1. When the player opens the tablet, Mangle may appear on one of the cameras and obstruct the camera view.
  2. If the player keeps watching the camera occupied by Mangle for too long, Mangle kills the player.
  3. Closing the tablet or switching to another camera resets the kill timer.
  4. Higher AI difficulty increases Mangle's appearance frequency and changes the time required to kill the player.
- **Implementation notes:**
  - The kill timer is specific to the currently viewed camera encounter and must reset when the player closes the tablet or changes cameras.
  - The exact appearance probabilities by AI level and kill-timer durations by AI level are not yet specified.

### Balloon Boy

- **First appearance:** Five Nights at Freddy's 2 (2014)
- **Categories:** Ventilation, Office, Mask-based, Flashlight, Audio immunity
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:**
  1. Balloon Boy crawls through the ventilation network toward the office.
  2. He is not affected by the audio lure.
  3. If Balloon Boy enters the office while the player is wearing the mask, he retreats.
  4. If the player is not wearing the mask, Balloon Boy disables the player's ability to use the flashlight and laughs at the player.
- **Implementation notes:**
  - Uses the shared ventilation network and office ventilation entrances.
  - Audio lure effects must not alter Balloon Boy's movement.
  - The exact AI scaling and duration/conditions for restoring flashlight use are not yet specified.

### JJ

- **First appearance:** Five Nights at Freddy's 2 (2014)
- **Categories:** Door-based, Flashlight
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:**
  1. JJ appears at one of the office doors.
  2. If the door she appears at is closed, she disappears.
  3. If the door is open, JJ disables the player's ability to use the flashlight.
- **Implementation notes:**
  - The door state determines whether JJ's encounter is immediately avoided or applies the flashlight-disable effect.
  - The exact AI scaling, appearance conditions, and duration/conditions for restoring flashlight use are not yet specified.

### Puppet (Marionette)

- **First appearance:** Five Nights at Freddy's 2 (2014)
- **Categories:** Cameras, Tablet, Timer, Camera interaction
- **Status:** Planned
- **AI difficulty affects:** Music-box charge depletion rate.
- **Mechanics:**
  1. The Puppet's box is visible on one of the cameras.
  2. A music box charge meter is displayed on that camera and gradually depletes.
  3. If the charge runs out, the Puppet kills the player.
  4. The player can press a button on the camera displaying the music box to restore its charge to maximum.
  5. Higher AI difficulty increases the rate at which the music-box charge depletes.
- **Implementation notes:**
  - The music-box charge is a persistent timed threat that the player must periodically replenish through the designated camera interaction.
  - The exact maximum charge duration and depletion rate for each AI level are not yet specified.


### Endo-02

- **First appearance:** Five Nights at Freddy's 2 (2014)
- **Categories:** Ventilation, Office, Audio
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:**
  1. Endo-02 crawls through the ventilation network toward the office.
  2. Endo-02 is guaranteed to react to the audio lure (100% response chance) and moves toward its source.
  3. If Endo-02 reaches the office, nothing can stop it and the player is killed.
- **Implementation notes:**
  - Uses the shared ventilation network and office ventilation entrances.
  - Audio-lure response chance is fixed at 100%; unlike animatronics that ignore or are less affected by the lure, Endo-02 always responds to it.
  - Reaching the office is an unavoidable lethal outcome; no mask, door, flashlight, or other defensive action can stop Endo-02 at that point.
  - AI scaling, movement speed, and the exact behavior when the audio lure is activated are not yet specified.


### Springtrap

- **First appearance:** Five Nights at Freddy's 3 (2015)
- **Categories:** Free-route, Cameras, Audio, Office
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:**
  1. Springtrap follows a free route from a designated starting point toward the office.
  2. A special lure button appears on the camera interface. Activating it produces a sound that attracts Springtrap.
  3. Springtrap moves toward the source of the sound.
  4. After reaching the camera/location associated with the sound, he stays there for a while.
  5. Once that time expires, Springtrap resumes his route toward the office.
  6. Springtrap moves slowly, but if he reaches the office, nothing can stop him and the player is killed.
- **Implementation notes:**
  - Springtrap uses a free-route movement system rather than the shared ventilation network or front-window queue.
  - The camera lure temporarily changes his movement target; it does not permanently remove him from his route to the office.
  - Reaching the office is an unavoidable lethal outcome; no defensive action can stop Springtrap at that point.
  - The exact route/pathfinding rules, lure availability and cooldown, time spent at the lure location, and AI scaling are not yet specified.


### Phantom Animatronics

- **First appearance:** Five Nights at Freddy's 3 (2015)
- **Categories:** Cameras, Tablet, Camera light, Non-lethal
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:**
  1. A phantom can appear on a camera while the player is using the camera system.
  2. If the player watches the phantom for too long, it attacks and forcibly pulls the player out of the camera interface.
  3. The player can make the phantom disappear by turning on the light on that camera and shining it on the phantom.
  4. Phantom attacks cannot kill the player.
- **Implementation notes:**
  - All FNaF 3 phantom characters are represented by this single combined animatronic entry; they are not separate roster entries.
  - The attack is a non-lethal camera-disruption effect that forcibly exits the camera interface.
  - The camera light must be directed at the phantom to make it disappear.
  - The exact appearance conditions, time required before an attack, AI scaling, and camera-light duration/effect rules are not yet specified.


### Nightmare Freddy

- **First appearance:** Five Nights at Freddy's 4 (2015)
- **Categories:** Office, Flashlight, Accumulating threat, Audio
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:**
  1. Freddles appear at locations around the office.
  2. The player must shine the flashlight on Freddles to make them disappear.
  3. Freddles make loud screaming sounds.
  4. If enough Freddles accumulate and a timer expires, Nightmare Freddy appears and kills the player.
- **Implementation notes:**
  - Freddles are subordinate entities belonging to Nightmare Freddy, not separate animatronics in the roster.
  - The threat depends on both the number of Freddles accumulated and an encounter timer.
  - The exact Freddle spawn locations, accumulation threshold, timer duration, and AI scaling are not yet specified.

### Nightmare Bonnie

- **First appearance:** Five Nights at Freddy's 4 (2015)
- **Categories:** Door-based, Audio, Flashlight
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:**
  1. A sound is heard from either the left or right side, indicating Nightmare Bonnie's approach.
  2. The player must shine the flashlight down the passage on the side where the sound was heard.
  3. If the player closes the door in front of Nightmare Bonnie, he waits until that door is opened.
- **Implementation notes:**
  - The sound cue determines which passage the player must check with the flashlight.
  - A closed door delays Nightmare Bonnie; it does not make him leave.
  - The exact sound cue, timing, and AI scaling are not yet specified.

### Nightmare Chica

- **First appearance:** Five Nights at Freddy's 4 (2015)
- **Categories:** Window, Office, Mask-based
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:**
  1. Nightmare Chica moves along the window from its left edge toward its right edge.
  2. Around the middle of the window, she turns her head toward the player.
  3. The player must put on the mask.
  4. After the mask is equipped, Nightmare Chica turns her head away and continues to the end of the window.
- **Implementation notes:**
  - The encounter is a staged window traversal with a mask-response checkpoint around the midpoint.
  - The exact traversal speed, time allowed to equip the mask, and AI scaling are not yet specified.

### Nightmare Foxy

- **First appearance:** Five Nights at Freddy's 4 (2015)
- **Categories:** Window, Office, Mask-based, Timer
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:**
  1. A timer appears.
  2. When the timer expires, Nightmare Foxy appears in the window.
  3. The player must put on the mask in time to avoid being killed.
- **Implementation notes:**
  - The encounter is initiated by a visible countdown that precedes his window appearance.
  - The exact countdown duration, mask-response window, and AI scaling are not yet specified.

### Nightmare Fredbear

- **First appearance:** Five Nights at Freddy's 4 (2015)
- **Categories:** Office, Player movement / looking direction
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:**
  1. Nightmare Fredbear begins slowly closing his jaw around the player's face.
  2. The player must repeatedly turn their view back and forth.
  3. Turning the view back and forth makes Fredbear's jaw open back up.
- **Implementation notes:**
  - The defensive action is repeated player view rotation, rather than using the mask, flashlight, or doors.
  - The exact required rotation pattern, amount of jaw recovery per turn, failure condition, and AI scaling are not yet specified.

### Plushtrap

- **First appearance:** Five Nights at Freddy's 4 (2015)
- **Categories:** Window, Flashlight, Door-based
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:**
  1. Plushtrap appears behind the window and moves toward either the left or right side.
  2. The player must shine the flashlight on the side he moves toward to make him leave.
  3. If the door on that side is closed, Plushtrap waits until it is opened.
- **Implementation notes:**
  - The player's flashlight response depends on correctly identifying Plushtrap's current side.
  - A closed door delays Plushtrap rather than making him leave.
  - The exact movement route, timing, and AI scaling are not yet specified.

### Nightmarionne

- **First appearance:** Five Nights at Freddy's 4 Halloween Edition (2015)
- **Categories:** Office, Looking-direction / Gaze avoidance
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:**
  1. Nightmarionne appears near either the left or right door.
  2. The player must avoid looking at Nightmarionne so that it leaves.
  3. If the player looks at it for several seconds, it kills the player.
- **Implementation notes:**
  - The encounter is based on gaze avoidance: looking directly at Nightmarionne is dangerous.
  - The exact gaze detection rules, time threshold, departure behavior, and AI scaling are not yet specified.


### Toy Freddy

- **First appearance:** Five Nights at Freddy's 2 (2014)
- **Categories:** Not yet specified.
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:** Not yet specified.
- **Implementation notes:**
  - Reserved for future design; mechanics and gameplay category have not yet been defined.

### Nightmare

- **First appearance:** Five Nights at Freddy's 4 (2015)
- **Categories:** Not yet specified.
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:** Not yet specified.
- **Implementation notes:**
  - Reserved for future design; mechanics and gameplay category have not yet been defined.

### Jack-O-Bonnie

- **First appearance:** Five Nights at Freddy's 4 Halloween Edition (2015)
- **Categories:** Not yet specified.
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:** Not yet specified.
- **Implementation notes:**
  - Reserved for future design; mechanics and gameplay category have not yet been defined.

### Jack-O-Chica

- **First appearance:** Five Nights at Freddy's 4 Halloween Edition (2015)
- **Categories:** Not yet specified.
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:** Not yet specified.
- **Implementation notes:**
  - Reserved for future design; mechanics and gameplay category have not yet been defined.

### Nightmare Mangle

- **First appearance:** Five Nights at Freddy's 4 Halloween Edition (2015)
- **Categories:** Not yet specified.
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:** Not yet specified.
- **Implementation notes:**
  - Reserved for future design; mechanics and gameplay category have not yet been defined.

### Nightmare Balloon Boy

- **First appearance:** Five Nights at Freddy's 4 Halloween Edition (2015)
- **Categories:** Not yet specified.
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:** Not yet specified.
- **Implementation notes:**
  - Reserved for future design; mechanics and gameplay category have not yet been defined.

### Fredbear

- **First appearance:** Five Nights at Freddy's 4 (2015) minigames
- **Categories:** Not yet specified.
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:** Not yet specified.
- **Implementation notes:**
  - Reserved for future design; mechanics and gameplay category have not yet been defined.

### Spring Bonnie

- **First appearance:** Five Nights at Freddy's 3 (2015) minigames
- **Categories:** Not yet specified.
- **Status:** Planned
- **AI difficulty affects:** Not yet specified.
- **Mechanics:** Not yet specified.
- **Implementation notes:**
  - Reserved for future design; mechanics and gameplay category have not yet been defined.

## Shared mechanics

### Front-window queue

- **Status:** Shared FIFO reservation implemented; integration with individual window animatronics and in-game testing pending
- **Rule:** Only one animatronic may occupy the front office window at a time.
- **Expected behavior:**
  1. An animatronic requests permission to appear at the window.
  2. If the window is empty, it may appear.
  3. If the window is occupied, the request waits in a queue.
  4. When the current occupant leaves or disappears, the next queued request may be processed.
- **Scope:** Shared by all animatronics whose mechanics use the front window, including Endo-01 and Withered Foxy.
- **Implementation notes:**
  - Implemented in `SharedMechanics` as one reserved window slot and a FIFO wait queue.
  - `AnimatronicEntity` exposes request/release methods; a window-based animatronic must request the slot before appearing and check whether it owns the slot.
  - Duplicate requests are ignored, removal cancels a queued request, and the next waiter receives the slot when the current occupant releases it.
  - Priority is not supported; arrival order is FIFO.

### Point-and-click threats

- **Status:** Deferred to Toy Chica's individual implementation (not a shared mechanic)
- **Purpose:** Toy Chica-specific cupcake interaction; this is not a general-purpose shared threat system.
- **Expected behavior:**
  1. A threat event can spawn an interactable object at one of the configured points.
  2. The object can use an audio cue to alert the player to its presence.
  3. The player must click the correct object to resolve the event.
  4. If the timer expires before the object is clicked, the responsible animatronic applies its failure consequence, such as killing the player.
- **Initial and only use:** Toy Chica's cupcake encounter.
- **Implementation notes:**
  - Implement directly as part of Toy Chica; do not build a reusable threat framework.
  - The cupcake is interacted with directly in the world using the normal interact action.
  - Spawn points, audio behavior, and timer values will be finalized with Toy Chica's implementation.

### Virtual ventilation network and individual exit behavior

- **Status:** Virtual 5×3 grid, fixed start at 1-3, two shortest-path routes, FIFO cell occupancy, tablet display, and configurable physical exit spawn points implemented; individual character behavior at the exits and in-game testing pending
- **Purpose:** A separate virtual movement route for animatronics whose individual mechanics use ventilation.
- **Tablet interface:**
  - **S** opens/closes the tablet.
  - While it is open, **Q** selects ventilation and **E** selects cameras.
  - The ventilation page displays the complete virtual 5×3 top-down map; occupied cells display the occupying animatronic's initial.
  - Animatronics are represented by icons showing their current grid cells.
- **Network layout (coordinates are row-column, 1-based):**
  - The map is a grid of **5 columns × 3 rows** (15 cells total).
  - Every animatronic using this network starts at the single central top cell **1-3**.
  - The two logical exit cells are **3-1** (bottom-left) and **3-5** (bottom-right). Each maps to a separately configured empty world block where the animatronic appears in the crawling (`SWIMMING`) pose.
  - The animatronic's own behavior chooses which exit it uses. The shared network only calculates the route and moves its logical cell reservation.
- **Exit separation:**
  - Reaching 3-1 or 3-5 sets a ventilation-exit state; it does **not** set the ordinary office-arrival state.
  - Ventilation exits are not office doors. Door open/closed state and door-blocking mechanics do not control ventilation movement or its exits.
  - The shared network does not decide how the guard responds. The individual animatronic handles its own exit encounter and calls `leaveVentilation()` when its own behavior resolves the encounter.
- **No physical tunnel construction:** The 15 logical cells have no world coordinates or tunnel blocks. Only the two exit spawn positions are physical empty world blocks; configure them with `/fnaf vent left set` and `/fnaf vent right set` while standing in the intended air blocks. `/fnaf vent info` displays both positions; `/fnaf vent left clear` and `/fnaf vent right clear` remove them.
- **No shutters:** The ventilation openings do not have closing shutters or doors.
- **Ventilation tools:**
  - The ventilation audio lure is placed on one of the 15 grid cells by left-clicking that cell on the tablet's ventilation page.
  - Exactly one lure may exist at a time; placing another immediately replaces the previous one.
  - The lure affects a square 3×3 area centered on its selected cell. The center cell has strong sound; the eight surrounding cells have weaker sound; all other cells are unaffected.
  - The lure remains until replaced or the night ends.
  - The response is animatronic-specific: an animatronic may approach the sound, move away from it, or ignore it. The shared network does not impose a universal reaction.
- **Implementation notes:**
  - `VentNetwork` defines the 5×3 logical grid, fixed start cell 1-3, and exit cells 3-1 and 3-5. No ventilation cell is stored in `FnafData`.
  - `AnimatronicEntity.startVentRoute(leftExit)` starts an individual route from 1-3. The caller chooses the exit; the path advances only virtual cell reservations and never moves the Minecraft entity through world coordinates.
  - `hasReachedVentExit()`, `getVentExitCell()`, `isAtLeftVentExit()`, and `isAtRightVentExit()` expose the reached logical exit. `NightManager` moves the entity to the configured world block and `AnimatronicEntity.materializeAtVentExit()` makes it visible in the crawling pose. Individual behavior at that position remains unimplemented.
  - `isAtOffice()` remains reserved for the ordinary physical office route and returns false while the entity is in ventilation.

### Ventilation passage queue

- **Status:** FIFO cell occupancy and waiting implemented; in-game testing and character hookup pending
- **Purpose:** Prevent multiple animatronics from occupying or passing through the same narrow ventilation passage at the same time.
- **Expected behavior:**
  1. An animatronic attempts to enter or pass through a ventilation passage.
  2. If the passage is occupied by another animatronic, the incoming animatronic waits.
  3. Once the occupying animatronic leaves the passage, the next waiting animatronic may proceed.
- **Scope:** Shared by animatronics that travel through the ventilation network.
- **Implementation notes:**
  - Each grid cell has one owner and a FIFO waiting queue.
  - A waiting entity retains its current cell while waiting for the next one, preventing it from being overtaken or overlapping another occupant.
  - Entity removal cancels queued requests and releases its current cell.
  - Queue advancement is server-side; the tablet receives the current occupancy mask.

### Selective door-opening obstruction

- **Status:** Shared blocking API and path obstruction check implemented; per-character assignment and in-game testing pending
- **Purpose:** Allow selected animatronics to occupy or block a doorway, preventing other animatronics from using that door while it is blocked.
- **Expected behavior:**
  1. An animatronic with a door-blocking behavior occupies or blocks a designated door.
  2. Other animatronics that need to pass through that door cannot pass while it is blocked.
  3. They wait until the door becomes available, or follow their own specified alternative behavior.
- **Scope:** Only animatronics explicitly assigned this behavior can block door openings. It is not a default property of every animatronic. This is a lightweight occupancy/blocking rule, not a full door queue equivalent to the front-window or ventilation queues.
- **Implementation notes:**
  - `Animatronic.canBlockDoor` is an explicit per-character capability flag; it defaults to false. Only entries configured true can reserve a doorway through `AnimatronicEntity.tryOccupyDoor`.
  - The shared reservation is checked by route movement, so other animatronics treat an occupied opening as obstructed even if the physical door block is open.
  - Reservations are released when the owning entity releases the opening or is removed.
  - No current roster entry has been assigned this ability yet; the flag is intentionally not enabled for everyone.

### Guard protection interval after an attack

- **Status:** 60-tick protection timer and lethal office-check guard implemented; attack trigger hookup and in-game testing pending
- **Purpose:** Give the guard a short recovery interval after a dangerous encounter so separate threats do not hit back-to-back with no reaction window.
- **Expected behavior:**
  1. When a qualifying dangerous encounter/attack is resolved, a temporary protection interval begins.
  2. During the interval, a new threat must not immediately kill the guard.
  3. When the interval ends, normal threat consequences apply again.
- **Initial target duration:** Approximately **3 seconds**; this is a proposed starting value and may be adjusted during balancing.
- **Implementation notes:**
  - `SharedMechanics.beginGuardProtection()` starts or refreshes a shared 60-tick timer (3 seconds at 20 TPS).
  - The current lethal office-arrival check respects the timer; an entity does not kill the guard during the protected interval.
  - The timer starts only when a qualifying non-lethal encounter calls `SharedMechanics.beginGuardProtection()`; no current roster encounter calls it yet.
  - The timer does not pause or freeze animatronic movement.
  - The specific non-lethal encounter events that call `beginGuardProtection()` will be connected as individual attack mechanics are implemented.

### Debug movement-path visualization

- **Status:** Implemented (in-game testing required)
- **Purpose:** Make animatronic movement easier to inspect while spectating and debugging.
- **Expected behavior:**
  1. The spectator holds the movement debug wand in either hand.
  2. The wand's selected animatronic is used as the visualization target.
  3. Only the player holding the wand sees the selected animatronic's configured route highlighted in the world.
  4. The visualization updates when route points are added or removed.
  5. The visualization stops when the player is no longer holding the wand or has no selected animatronic.
- **Implementation notes:**
  - Implemented with server-sent particles addressed only to the player holding the wand; other players do not receive the visualization.
  - Waypoints and the connections between consecutive points are displayed.
  - The route is refreshed periodically to limit particle traffic.
  - This currently visualizes the configured waypoint route, not a separately calculated navigation/pathfinding route.
  - Confirm the visual appearance and performance in an in-game test before marking this feature Tested.

---

- Nightmare Freddy's Freddle spawn locations, accumulation threshold, timer duration, and AI scaling.
- Nightmare Bonnie's exact audio cue, timing, and AI scaling.
- Nightmare Chica's window traversal speed, mask-response time, and AI scaling.
- Nightmare Foxy's countdown duration, mask-response window, and AI scaling.
- Nightmare Fredbear's required view-rotation pattern, jaw recovery amount, failure condition, and AI scaling.
- Plushtrap's exact movement route, timing, and AI scaling.
- Nightmarionne's gaze detection rules, lethal time threshold, departure behavior, and AI scaling.

## Design decisions still open

- Golden Freddy's exact appearance chance for each AI level.
- Endo-01's exact appearance chance for each AI level.
- Endo-01's exact time before automatic disappearance.
- Withered Foxy's exact required flashlight exposure duration.
- Withered Foxy's exact failure timeout before he attacks.
- Withered Bonnie's exact encounter duration.
- Withered Bonnie's exact consequence for failing to equip the mask.
- Toy Chica's exact appearance chance for each AI level.
- Toy Chica's exact response timer before the lethal consequence.
- Toy Chica's cupcake spawn-point count and exact locations.
- Toy Chica's cupcake audio behavior (continuous or intermittent, volume/range).
- Point-and-click input handling and whether clicking is done directly on a world object or through a designated interaction.
- Front-window queue ordering and whether any animatronic can have priority.
- Whether window requests should expire or be cancelled when their requesting animatronic is no longer eligible to appear.
- Ventilation movement speed and route-selection/pathfinding rules.
- Which animatronics are attracted to, repelled by, or unaffected by the audio lure.
- Withered Chica's exact audio-lure response and office mask-response timer.
- Toy Bonnie's exact audio-lure effectiveness, office mask-response timer, voice lines, and subtitle presentation.
- Shadow Bonnie's exact appearance conditions, manifestation duration by AI level, lethal visibility threshold, and flashlight targeting/illumination requirements.
- Mangle's exact appearance probabilities by AI level and kill-timer durations by AI level.
- Balloon Boy's AI scaling and the duration/conditions for restoring flashlight use after his encounter.
- JJ's AI scaling, appearance conditions, and the duration/conditions for restoring flashlight use after her encounter.
- The Puppet's maximum music-box charge duration and depletion rate for each AI level.
- Endo-02's AI scaling, ventilation movement speed, and exact audio-lure response behavior.
- What happens when an animatronic reaches an office ventilation opening, including how long it remains there and what player response is required.
