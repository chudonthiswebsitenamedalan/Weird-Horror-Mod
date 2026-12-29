# Weird Horror (Minecraft Java 1.20.1, Forge 47)

## Build the .jar
This project has NOT been compiled or played yet.

**On your PC:** install JDK 17 and Gradle 8.8, open a terminal in this folder:

    gradle build        (jar appears in build/libs/)
    gradle runClient    (starts a test game)

**Without installing anything:** upload this folder (including `.github`) to a GitHub
repository. Open the Actions tab, wait for "Build mod", download `weirdhorror-jar`.

Then put the jar in your `mods` folder with Forge 1.20.1 installed.

## Playing
- Spawn eggs, notes and the heart are in the "Weird Horror" creative tab.
- Mr.Rabbit first appears after about 2 minutes, then every 2 to 5 minutes (Overworld).
- Stage 2 starts after 3 sightings, stage 3 after 6.
  1: watches from far away, vanishes when you come within 16 blocks.
  2: walks to you, leaves footprints, vanishes at a door. Catching you shows the message.
  3: hallucinations, fast walking, catching you does 5 hearts of damage.
- The Heart is 150 to 350 blocks from world spawn, between Y -20 and 10. You hear it
  beating within 48 blocks. Break it to kill Mr.Rabbit for good.
- Notes drop (glowing) while you are in a forest or village, 5 per world.

## Commands (cheats needed)
    /weirdhorror stage 1|2|3|auto
    /weirdhorror rabbit on|off|spawn|status|reset
    /weirdhorror heart locate
    /weirdhorror note 1-5

## Changing things
- Note text: src/main/resources/assets/weirdhorror/lang/en_us.json (note.weirdhorror.1-5).
  More notes: add lines and change NoteItem.COUNT.
- Hallucination picture: assets/weirdhorror/textures/gui/hallucination.png (512x512).
