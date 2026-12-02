# Sleeping Hollow

## What is this?
**Sleeping Hollow** is a top-down horror adventure made for Quinnipiac's SER225 Agile Development class, built on top of the class's Java RPG engine.

**Chapter 1:** Dean wakes up on Mrs. Vale's porch after a storm, with only his journal and a name he can't stop thinking about: Mara. Beneath the house is a dungeon of locked doors, haunted puzzles, and things that hunt in the dark. Solve its puzzles, piece together the code to the Final Seal, and face the Necromancer waiting at the bottom.

**Chapter 2:** The house isn't finished yet. Play as Grace, holding on to her crucifix, as she works through the rooms of the house toward the front doors.

## How to run this project?

### Playing the release
1. Install Java 8 or newer.
2. Download and unzip the release. Keep the JAR, the `Resources` folder, and the `MapFiles` folder **together in the same folder**. The game loads its art, sounds, and rooms from those folders.
3. Double-click the JAR, or run `java -jar SleepingHollow.jar` from that folder.

### Running from source
No external libraries are used, so the repo runs out of the box with Java 8+. Open it in IntelliJ or VS Code and run:
- The game: `Game` package > `Game.java`
- The map editor: `MapEditor` package > `MapEditor.java`

Run from the repo's root folder, so the `Resources` and `MapFiles` folders can be found.

### Building the executable JAR
In IntelliJ:
1. **File > Project Structure > Artifacts > + > JAR > From modules with dependencies**.
2. Main class: `Game.Game`. For the manifest location, choose the `src` folder. The project already has `src/META-INF/MANIFEST.MF`.
3. **Build > Build Artifacts > Build**. The JAR is written to `out/artifacts/...`.
4. For the release, put the JAR in a new folder, copy `Resources` and `MapFiles` next to it, and zip that folder.

The game first looks for `Resources` in the folder it was started from, then next to the JAR. Double-clicking the JAR therefore works on Windows and macOS.

## How to play
Your goal is to escape what lies beneath Mrs. Vale's house. Explore each room, read the notes you find, solve the puzzles to unlock new areas, and fight off or avoid the creatures that hunt you. Defeat the Necromancer to finish Chapter 1, then continue as Grace in Chapter 2.

| Action | Keys |
| --- | --- |
| Move | Arrow keys or W A S D (WASD can be rebound in **Settings**) |
| Interact (doors, notes, puzzles, items) | E |
| Talk / advance dialogue | SPACE |
| Attack with the equipped weapon | SPACE or left click |
| Switch weapon | 1 - 6, or click a hotbar slot |
| Open / close journal | C or TAB (arrow keys turn the pages) |
| Pause menu | ESC |

- **Puzzles** are played with the mouse. If you're stuck, open the puzzle's hint (the **?** / hint panel) for a nudge.
- **Hearts** are your health. Enemies take a heart per hit. If you run out, you can restart from your last checkpoint.
- **Weapons:** pick up the knife for close combat and the bow to fight from a distance.
- **Chapter 1:** solving the dungeon's five puzzles opens the way forward. Notes hidden around the dungeon each hold one digit of the five-digit code for the **Final Seal** keypad. Breaking the seal reveals the great door to the Necromancer. Every enemy in that room has to be banished before it opens.
- **Chapter 2:** Grace has five puzzles to solve in the house, in any order. Once all five are solved, head for the front doors.

## Notes
- **Checkpoints:** the game saves a checkpoint every time you solve a puzzle for the first time, when the great door rises, and when its chains break. Dying lets you restart from the latest one (or restart the chapter).
- **Read everything.** Notes and the journal carry the story and the Final Seal code. If you lose track of the digits, check the journal.
- **Watch the floor.** A faint stain on the floor is a trap: stepping on it wakes a creature that creeps up behind you and kills in one touch. It only moves while your back is turned, so face it and back away.
- **In the house, something hunts you.** It always knows where you are and sprints from far away, but slows to a crawl up close. Keep moving to slip away, or stand your ground: it can be destroyed for good.
- **Grace's story** reacts to how many puzzles you've solved, not which ones, so tackle them in whatever order you like.
- **Jumpscares:** the game has loud, sudden full-screen jumpscares (on death and in some puzzles). Turn your volume down if you need to.
- **Credits:** the **Credits** option on the main menu lists the team and the 3D-model artists.

## Documentation
This project is built on the SER225 class engine, whose documentation is in the `docs` folder and online at [https://a-r-t.github.io/SER-225-Game-RPG/](https://a-r-t.github.io/SER-225-Game-RPG/).

## Credits
**Developed by:** Griffin, Hernest, Lauren, and Roberto

**Story by:** Paul and Griffin

**Original game engine:** Alex Thimineur (SER225 RPG engine), with the engine's original art.

**3D models used in the jumpscares** (all licensed under [CC-BY-4.0](http://creativecommons.org/licenses/by/4.0/)):
- "[Specimen 11 Rig](https://sketchfab.com/3d-models/specimen-11-rig-d4543214b37e4c6e9ef5526844c377de)" by NO DONT EAT ME CASEOH (Ferris wheel)
- "[tall figure in dark](https://sketchfab.com/3d-models/tall-figure-in-dark-93cee5d144e14e5babbdafd5dcf0a411)" by nano nova
- "[Slasher (The LAST thing you'd SEE.)](https://sketchfab.com/3d-models/slasher-the-last-thing-youd-see-31cb3c3865234ecf9f8e1bf28ca227ab)" by The WarVet
- "[Wendigo - inspired by Until Dawn](https://sketchfab.com/3d-models/wendigo-inspired-by-until-dawn-d46093a707a24444af1ed7d10aa7198f)" by marc3_C
- "[Black Demon](https://sketchfab.com/3d-models/black-demon-46e2b97deeb7471696c66274eea7e824)" by simonemaccari
