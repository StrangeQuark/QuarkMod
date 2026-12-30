package com.strangequark.netherexpansion.world.pyramid;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

record PyramidLayout(List<Floor> floors) {
    static final int WIDTH = 220;
    static final int HEIGHT = 110;
    static final int CENTER = WIDTH / 2;
    static final int ROOM_RADIUS = 9;
    static final int ROOM_HEIGHT = 9;
    private static final int ROOM_SPACING = 24;
    static final int FLOOR_SPACING = 16;
    static final int PORTAL_FRAME_HEIGHT = 3;
    private static final int FLOOR_COUNT = 5;
    private static final Room CENTER_ROOM = new Room(0, 0);
    static final List<Room> ROOMS = List.of(CENTER_ROOM,
            new Room(-1, -1), new Room(0, -1), new Room(1, -1), new Room(-1, 0),
            new Room(1, 0), new Room(-1, 1), new Room(0, 1), new Room(1, 1));
    private static final List<Room> SIDE_ROOMS = ROOMS.stream().filter(room -> !room.equals(CENTER_ROOM)).toList();
    private static final List<Direction> HORIZONTAL = List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);
    private static final List<Direction> EAST_AND_SOUTH = List.of(Direction.EAST, Direction.SOUTH);

    record Room(int column, int row) {
        int x() {
            return CENTER + column * ROOM_SPACING;
        }

        int z() {
            return CENTER + row * ROOM_SPACING;
        }

        Room neighbor(Direction direction) {
            return new Room(column + direction.getStepX(), row + direction.getStepZ());
        }
    }

    record Passage(Room from, Direction direction) {
        Room to() {
            return from.neighbor(direction);
        }

        Passage reverse() {
            return new Passage(to(), direction.getOpposite());
        }
    }

    record Staircase(Room room, Direction direction) {}
    record Portal(Room room, Direction entrance) {}
    record Floor(int y, List<Passage> passages, @Nullable Staircase staircase, @Nullable Portal portal) {}

    static PyramidLayout generate(long seed) {
        RandomSource random = RandomSource.create(seed);
        List<Room> stairRooms = new ArrayList<>(SIDE_ROOMS);
        List<Staircase> staircases = new ArrayList<>();
        for (int i = 0; i < FLOOR_COUNT - 1; i++) {
            Room room = stairRooms.remove(random.nextInt(stairRooms.size()));
            staircases.add(new Staircase(room, HORIZONTAL.get(random.nextInt(HORIZONTAL.size()))));
        }

        int highestPortalFloor = (HEIGHT / 2 - 1 - PORTAL_FRAME_HEIGHT) / FLOOR_SPACING;
        int portalFloor = random.nextInt(highestPortalFloor + 1);
        List<Room> portalRooms = new ArrayList<>(SIDE_ROOMS);
        if (portalFloor > 0) {
            portalRooms.remove(staircases.get(portalFloor - 1).room());
        }
        portalRooms.remove(staircases.get(portalFloor).room());
        Room portalRoom = portalRooms.get(random.nextInt(portalRooms.size()));
        List<Direction> entrances = HORIZONTAL.stream().filter(dir -> ROOMS.contains(portalRoom.neighbor(dir))).toList();
        Portal portal = new Portal(portalRoom, entrances.get(random.nextInt(entrances.size())));

        List<Floor> floors = new ArrayList<>(FLOOR_COUNT);
        for (int i = 0; i < FLOOR_COUNT; i++) {
            Room arrival = i == 0 ? CENTER_ROOM : staircases.get(i - 1).room();
            Staircase ascent = i < staircases.size() ? staircases.get(i) : null;
            Portal chamber = i == portalFloor ? portal : null;
            floors.add(new Floor(i * FLOOR_SPACING, passages(random, arrival, chamber), ascent, chamber));
        }
        return new PyramidLayout(List.copyOf(floors));
    }

    private static List<Passage> passages(RandomSource random, Room arrival, @Nullable Portal portal) {
        Set<Room> visited = new HashSet<>();
        Room portalRoom = portal == null ? null : portal.room();
        if (portalRoom != null) {
            visited.add(portalRoom);
        }
        visited.add(arrival);
        List<Passage> frontier = new ArrayList<>();
        addNeighbors(arrival, visited, frontier);
        List<Passage> passages = new ArrayList<>();

        // Grow from the arrival room so every staircase can be reached. The portal gets one approach.
        while (!frontier.isEmpty()) {
            Passage passage = frontier.remove(random.nextInt(frontier.size()));
            if (visited.add(passage.to())) {
                passages.add(passage);
                addNeighbors(passage.to(), visited, frontier);
            }
        }
        for (Room room : ROOMS) {
            for (Direction direction : EAST_AND_SOUTH) {
                Passage passage = new Passage(room, direction);
                if (!room.equals(portalRoom) && !passage.to().equals(portalRoom) && ROOMS.contains(passage.to())
                        && !passages.contains(passage) && !passages.contains(passage.reverse()) && random.nextInt(4) == 0) {
                    passages.add(passage);
                }
            }
        }
        if (portal != null) {
            passages.add(new Passage(portal.room(), portal.entrance()));
        }
        return List.copyOf(passages);
    }

    private static void addNeighbors(Room room, Set<Room> visited, List<Passage> frontier) {
        for (Direction direction : HORIZONTAL) {
            Passage passage = new Passage(room, direction);
            if (ROOMS.contains(passage.to()) && !visited.contains(passage.to())) {
                frontier.add(passage);
            }
        }
    }

    static int roof(int x, int z) {
        int inset = Math.min(Math.min(x, WIDTH - 1 - x), Math.min(z, WIDTH - 1 - z));
        return Math.min(HEIGHT - 1, inset + 2);
    }
}
