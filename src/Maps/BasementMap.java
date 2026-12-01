package Maps;

import GameObject.Knife;
import Level.*;
import NPCs.MsValeNPC;
import Puzzles.PuzzleDifficulty;
import Puzzles.PuzzleId;
import Scripts.DoorScript;
import Tilesets.BasementTileset;
import Utils.Direction;
import java.util.ArrayList;


public class BasementMap extends Map {
    public BasementMap() {
        super("BasementMap.txt", new BasementTileset());
        this.playerStartPosition = getMapTile(6, 4).getLocation();
    }

    @Override
    public ArrayList<EnhancedMapTile> loadEnhancedMapTiles() {
        ArrayList<EnhancedMapTile> enhancedMapTiles = new ArrayList<>();

        // Knife
        enhancedMapTiles.add(new Knife(getMapTile(8, 4).getLocation()));

        // the relics (eye, ear, crucifix) aren't lying around anymore -- ghosts in the dungeon carry them (see the dungeon room maps)
        

        // first page of the journal's story -- the other four story notes are spread through the dungeon rooms
        enhancedMapTiles.add(DungeonRoomSetup.storyNote(this, 6, 6, 1));



        // tutorial puzzle -- solving it unlocks the stairs up to the dungeon
        // the other puzzles are spread through the dungeon rooms (see DungeonRoomSetup)
        enhancedMapTiles.add(DungeonRoomSetup.puzzle(this, 10, 2, DungeonRoomSetup.BASEMENT_PUZZLE, PuzzleId.SYMBOL_LOCK, PuzzleDifficulty.MEDIUM));

        // TEMPORARY, for testing: one Jukebox Circles puzzle per difficulty along the bottom of the room (easy, medium, hard
        // from left to right). They don't unlock anything. Remove these when the puzzle moves to Chapter 2.
        enhancedMapTiles.add(DungeonRoomSetup.puzzle(this, 8, 6, "test_jukebox_circles_easy", PuzzleId.JUKEBOX_CIRCLES, PuzzleDifficulty.EASY));
        enhancedMapTiles.add(DungeonRoomSetup.puzzle(this, 9, 6, "test_jukebox_circles_medium", PuzzleId.JUKEBOX_CIRCLES, PuzzleDifficulty.MEDIUM));
        enhancedMapTiles.add(DungeonRoomSetup.puzzle(this, 10, 6, "test_jukebox_circles_hard", PuzzleId.JUKEBOX_CIRCLES, PuzzleDifficulty.HARD));

        // TEMPORARY, for testing: one Puppet Dances puzzle per difficulty along the top of the room (easy, medium, hard
        // from left to right; stand below one and face up). They don't unlock anything. Remove these when the puzzle moves to Chapter 2.
        enhancedMapTiles.add(DungeonRoomSetup.puzzle(this, 5, 2, "test_puppet_dances_easy", PuzzleId.PUPPET_DANCES, PuzzleDifficulty.EASY));
        enhancedMapTiles.add(DungeonRoomSetup.puzzle(this, 6, 2, "test_puppet_dances_medium", PuzzleId.PUPPET_DANCES, PuzzleDifficulty.MEDIUM));
        enhancedMapTiles.add(DungeonRoomSetup.puzzle(this, 7, 2, "test_puppet_dances_hard", PuzzleId.PUPPET_DANCES, PuzzleDifficulty.HARD));

        return enhancedMapTiles;
    }

    @Override
    public ArrayList<NPC> loadNPCs() {
        ArrayList<NPC> npcs = new ArrayList<>();

        // Mrs. Vale stands by the desk on the left wall, facing the player's start position
        MsValeNPC msVale = new MsValeNPC(1, getMapTile(5, 4).getLocation());
        npcs.add(msVale);

        return npcs;
    }

    @Override
    public void loadScripts() {
        // the stairs on the right wall: stand on them at (12, 4), face right, and press E
        // they lead up to the hallway, which shows the secret door once every puzzle is solved
        getMapTile(13, 4).setInteractScript(new DoorScript(DungeonRoomSetup::hallway, 1, 2, Direction.RIGHT)
                .lockedUntilSolved(DungeonRoomSetup.BASEMENT_PUZZLE,
                        "The stairs are sealed.\nSolve the puzzle in the basement first."));

    }

}
