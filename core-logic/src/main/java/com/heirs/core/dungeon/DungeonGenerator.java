package com.heirs.core.dungeon;

import com.heirs.core.pathfinding.Pathfinder;
import com.heirs.core.rng.GameRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Генератор этажа: случайные непересекающиеся комнаты, соединённые Г-образными коридорами.
 *
 * <p>Гарантии (проверяются тестами): результат полностью определяется (seed, params, шаблоны);
 * все комнаты в границах карты и не пересекаются (зазор 1 клетка); все проходимые клетки связны;
 * старт и лестница — разные проходимые клетки; лестница ровно одна; внешняя рамка карты — стены.
 *
 * <p>С этапа 13 генератор умеет с вероятностью {@code templateChance} заменять комнату шаблоном
 * из Tiled. Коридоры подводятся к дверям шаблона, а не к центру комнаты; для базового режима
 * (без шаблонов) сохраняется прежний алгоритм.
 *
 * <p>Босс-этаж ({@link DungeonParams#bossRoom()}) использует отдельную арену
 * {@value #BOSS_ROOM_WIDTH}×{@value #BOSS_ROOM_HEIGHT}; она больше обычной комнаты
 * и всегда содержит лестницу.
 */
public final class DungeonGenerator {

    public static final double DEFAULT_TEMPLATE_CHANCE = 0.35;
    /** Размер отдельной босс-комнаты на каждом пятом этаже. */
    public static final int BOSS_ROOM_WIDTH = 17;
    public static final int BOSS_ROOM_HEIGHT = 13;
    public static final int BOSS_FLOOR_INTERVAL = 5;

    private static final int ROOM_MARGIN = 1;
    private static final int ATTEMPTS_PER_ROOM = 30;
    private static final int MAX_RESTARTS = 8;

    private final List<RoomTemplate> templates;
    private final double templateChance;
    private final boolean variedShapes;

    /** Базовый генератор без шаблонов; поведение этапов 1–12 не меняется. */
    public DungeonGenerator() {
        this(List.of(), 0.0, false);
    }

    /**
     * @param templates шаблоны Tiled; каждый должен проходить {@link RoomTemplateValidator}
     * @param templateChance вероятность использовать подходящий шаблон вместо обычной комнаты
     */
    public DungeonGenerator(List<RoomTemplate> templates, double templateChance) {
        this(templates, templateChance, false);
    }

    /**
     * @param variedShapes включать ли не прямоугольные формы обычных комнат
     */
    public DungeonGenerator(
            List<RoomTemplate> templates, double templateChance, boolean variedShapes) {
        this.templates = List.copyOf(Objects.requireNonNull(templates, "templates"));
        if (templateChance < 0.0 || templateChance > 1.0) {
            throw new IllegalArgumentException(
                    "templateChance must be in [0, 1]: " + templateChance);
        }
        for (RoomTemplate template : this.templates) {
            RoomTemplateValidator.validate(template, Integer.MAX_VALUE);
        }
        this.templateChance = templateChance;
        this.variedShapes = variedShapes;
    }

    /** Генератор с встроенными шаблонами из {@code assets/rooms}. */
    public static DungeonGenerator withBundledTemplates(double templateChance) {
        return new DungeonGenerator(RoomTemplateLoader.loadBundled(), templateChance, false);
    }

    /** Генератор с шаблонами и разнообразными формами обычных комнат. */
    public static DungeonGenerator withBundledTemplates(
            double templateChance, boolean variedShapes) {
        return new DungeonGenerator(
                RoomTemplateLoader.loadBundled(), templateChance, variedShapes);
    }

    public DungeonLevel generate(long seed, DungeonParams params) {
        Objects.requireNonNull(params, "params");
        GameRandom rnd = new GameRandom(seed);
        for (int restart = 0; restart < MAX_RESTARTS; restart++) {
            DungeonLevel level = params.bossRoom()
                    ? tryGenerateBossFloor(seed, rnd, params)
                    : variedShapes || (!templates.isEmpty() && templateChance > 0.0)
                            ? tryGenerateTemplated(seed, rnd, params)
                            : tryGenerateClassic(seed, rnd, params);
            if (level != null) {
                return level;
            }
        }
        throw new IllegalStateException("could not place two rooms for seed " + seed + ", " + params);
    }

    /**
     * Босс-этаж: фиксированная большая комната справа, обычные комнаты строятся вокруг,
     * последняя соединяется с ареной. Лестница стоит у нижней стены арены.
     */
    private DungeonLevel tryGenerateBossFloor(long seed, GameRandom rnd, DungeonParams p) {
        Grid grid = new Grid(p.width(), p.height());
        Room bossRoom = bossRoom(p);
        carveRoom(grid, bossRoom);

        List<Room> rooms = new ArrayList<>();
        int attempts = p.maxRooms() * ATTEMPTS_PER_ROOM;
        for (int i = 0; i < attempts && rooms.size() < p.maxRooms() - 1; i++) {
            int rw = rnd.nextInt(p.minRoomSize(), p.maxRoomSize());
            int rh = rnd.nextInt(p.minRoomSize(), p.maxRoomSize());
            int rx = rnd.nextInt(1, p.width() - rw - 1);
            int ry = rnd.nextInt(1, p.height() - rh - 1);
            RoomShape shape = variedShapes ? chooseShape(rnd, rw, rh) : RoomShape.RECTANGLE;
            Room room = new Room(rx, ry, rw, rh, shape);
            if (overlaps(room, rooms) || room.intersects(bossRoom, ROOM_MARGIN)) {
                continue;
            }
            carveRoom(grid, room);
            if (!rooms.isEmpty()) {
                carveCorridor(grid, rooms.get(rooms.size() - 1).center(), room.center(), rnd);
            }
            rooms.add(room);
        }
        if (rooms.isEmpty()) {
            return null;
        }
        carveCorridor(grid, rooms.get(rooms.size() - 1).center(), bossRoom.center(), rnd);
        rooms.add(bossRoom);

        Point start = rooms.get(0).center();
        Point stairs = new Point(
                bossRoom.center().x(), bossRoom.y() + bossRoom.h() - 3);
        if (start.equals(stairs) || !grid.isWalkable(start) || !grid.isWalkable(stairs)) {
            return null;
        }
        grid.set(stairs, Tile.STAIRS_DOWN);
        return new DungeonLevel(seed, grid, rooms, start, stairs);
    }

    private static Room bossRoom(DungeonParams p) {
        int w = Math.min(BOSS_ROOM_WIDTH, p.width() - 4);
        int h = Math.min(BOSS_ROOM_HEIGHT, p.height() - 4);
        int x = p.width() - w - 2;
        int y = (p.height() - h) / 2;
        return new Room(x, y, w, h);
    }

    private DungeonLevel tryGenerateClassic(long seed, GameRandom rnd, DungeonParams p) {
        Grid grid = new Grid(p.width(), p.height());
        List<Room> rooms = new ArrayList<>();

        int attempts = p.maxRooms() * ATTEMPTS_PER_ROOM;
        for (int i = 0; i < attempts && rooms.size() < p.maxRooms(); i++) {
            int rw = rnd.nextInt(p.minRoomSize(), p.maxRoomSize());
            int rh = rnd.nextInt(p.minRoomSize(), p.maxRoomSize());
            int rx = rnd.nextInt(1, p.width() - rw - 1);
            int ry = rnd.nextInt(1, p.height() - rh - 1);
            RoomShape shape = variedShapes ? chooseShape(rnd, rw, rh) : RoomShape.RECTANGLE;
            Room room = new Room(rx, ry, rw, rh, shape);

            if (overlaps(room, rooms)) {
                continue;
            }

            carveRoom(grid, room);
            if (!rooms.isEmpty()) {
                carveCorridor(grid, rooms.get(rooms.size() - 1).center(), room.center(), rnd);
            }
            rooms.add(room);
        }

        if (rooms.size() < 2) {
            return null;
        }

        Point start = rooms.get(0).center();
        Point stairs = rooms.get(rooms.size() - 1).center();
        grid.set(stairs, Tile.STAIRS_DOWN);
        return new DungeonLevel(seed, grid, rooms, start, stairs);
    }

    private DungeonLevel tryGenerateTemplated(long seed, GameRandom rnd, DungeonParams p) {
        Grid grid = new Grid(p.width(), p.height());
        List<PlacedRoom> placed = new ArrayList<>();

        int templateAttempts = p.maxRooms() * ATTEMPTS_PER_ROOM * 2;
        int attempts = p.maxRooms() * ATTEMPTS_PER_ROOM * 6;
        for (int i = 0; i < attempts && placed.size() < p.maxRooms(); i++) {
            RoomTemplate template = i < templateAttempts ? chooseTemplate(p, rnd) : null;
            int rw = template == null
                    ? rnd.nextInt(p.minRoomSize(), p.maxRoomSize())
                    : template.width();
            int rh = template == null
                    ? rnd.nextInt(p.minRoomSize(), p.maxRoomSize())
                    : template.height();
            int rx = rnd.nextInt(1, p.width() - rw - 1);
            int ry = rnd.nextInt(1, p.height() - rh - 1);
            RoomShape shape = template == null && variedShapes
                    ? chooseShape(rnd, rw, rh)
                    : RoomShape.RECTANGLE;
            Room room = new Room(rx, ry, rw, rh, shape);

            List<Room> rooms = roomsOf(placed);
            if (overlaps(room, rooms)) {
                continue;
            }
            placed.add(new PlacedRoom(room, template));
        }
        if (placed.size() < 2) {
            return null;
        }

        boolean[] roomCells = new boolean[p.width() * p.height()];
        for (PlacedRoom room : placed) {
            carveRoom(grid, room);
            if (room.template() != null) {
                markRoom(roomCells, p.width(), room.room());
            } else {
                markShapeWalls(roomCells, p.width(), room.room());
            }
        }

        for (int i = 1; i < placed.size(); i++) {
            if (!connect(grid, placed, i, p, roomCells)) {
                return null;
            }
        }

        Point start = representative(placed.get(0));
        Point stairs = representative(placed.get(placed.size() - 1));
        if (start.equals(stairs) || !grid.isWalkable(start) || !grid.isWalkable(stairs)) {
            return null;
        }
        grid.set(stairs, Tile.STAIRS_DOWN);

        List<Room> rooms = roomsOf(placed);
        List<RoomTemplatePlacement> templateRooms = new ArrayList<>();
        for (PlacedRoom room : placed) {
            if (room.template() != null) {
                templateRooms.add(new RoomTemplatePlacement(room.room(), room.template()));
            }
        }
        return new DungeonLevel(seed, grid, rooms, start, stairs, templateRooms);
    }

    private RoomTemplate chooseTemplate(DungeonParams p, GameRandom rnd) {
        if (!rnd.chance(templateChance)) {
            return null;
        }
        List<RoomTemplate> fitting = new ArrayList<>();
        for (RoomTemplate template : templates) {
            if (template.width() >= p.minRoomSize()
                    && template.height() >= p.minRoomSize()
                    && template.width() <= p.maxRoomSize()
                    && template.height() <= p.maxRoomSize()
                    && template.width() <= p.width() - 2
                    && template.height() <= p.height() - 2) {
                fitting.add(template);
            }
        }
        return fitting.isEmpty() ? null : rnd.pick(fitting);
    }

    private boolean connect(
            Grid grid, List<PlacedRoom> placed, int index, DungeonParams p, boolean[] roomCells) {
        PlacedRoom previous = placed.get(index - 1);
        PlacedRoom next = placed.get(index);
        Link from = link(previous, next.room().center(), p, roomCells);
        Link to = link(next, previous.room().center(), p, roomCells);
        if (from == null || to == null) {
            return false;
        }
        Grid mask = routingMask(p, roomCells);
        Optional<List<Point>> path = Pathfinder.findPath(mask, from.outside(), to.outside());
        if (path.isEmpty()) {
            return false;
        }
        grid.set(from.outside(), Tile.FLOOR);
        grid.set(to.outside(), Tile.FLOOR);
        for (Point cell : path.get()) {
            grid.set(cell, Tile.FLOOR);
        }
        return true;
    }

    private static Grid routingMask(DungeonParams p, boolean[] roomCells) {
        Grid mask = new Grid(p.width(), p.height());
        for (int y = 1; y < p.height() - 1; y++) {
            for (int x = 1; x < p.width() - 1; x++) {
                if (!roomCells[y * p.width() + x]) {
                    mask.set(x, y, Tile.FLOOR);
                }
            }
        }
        return mask;
    }

    private Link link(PlacedRoom placed, Point target, DungeonParams p, boolean[] roomCells) {
        Room room = placed.room();
        if (placed.template() == null) {
            Point center = room.center();
            return new Link(center, center);
        }
        List<Point> insideCandidates = new ArrayList<>();
        for (Point local : placed.template().doors()) {
            insideCandidates.add(placed.world(local));
        }

        Link best = null;
        for (Point inside : insideCandidates) {
            for (Point direction : outwardDirections(room, inside)) {
                Point outside = new Point(inside.x() + direction.x(), inside.y() + direction.y());
                if (!validOutside(outside, p, roomCells)) {
                    continue;
                }
                Link candidate = new Link(inside, outside);
                if (best == null || candidate.outside().manhattan(target)
                        < best.outside().manhattan(target)) {
                    best = candidate;
                }
            }
        }
        return best;
    }

    private static List<Point> outwardDirections(Room room, Point inside) {
        List<Point> directions = new ArrayList<>(2);
        if (inside.x() == room.x()) {
            directions.add(new Point(-1, 0));
        }
        if (inside.x() == room.x() + room.w() - 1) {
            directions.add(new Point(1, 0));
        }
        if (inside.y() == room.y()) {
            directions.add(new Point(0, -1));
        }
        if (inside.y() == room.y() + room.h() - 1) {
            directions.add(new Point(0, 1));
        }
        return directions;
    }

    private static boolean validOutside(Point point, DungeonParams p, boolean[] roomCells) {
        if (point.x() < 1 || point.y() < 1
                || point.x() >= p.width() - 1 || point.y() >= p.height() - 1) {
            return false;
        }
        return !roomCells[point.y() * p.width() + point.x()];
    }

    private static Point representative(PlacedRoom placed) {
        if (placed.template() == null) {
            return placed.room().center();
        }
        RoomTemplate template = placed.template();
        Point center = new Point(template.width() / 2, template.height() / 2);
        Point bestAny = null;
        Point bestInterior = null;
        long bestAnyDistance = Long.MAX_VALUE;
        long bestInteriorDistance = Long.MAX_VALUE;
        for (int y = 0; y < template.height(); y++) {
            for (int x = 0; x < template.width(); x++) {
                if (!template.isWalkable(x, y)) {
                    continue;
                }
                Point local = new Point(x, y);
                long distance = local.manhattan(center);
                boolean door = template.doors().contains(local);
                if (!door && distance < bestInteriorDistance) {
                    bestInteriorDistance = distance;
                    bestInterior = local;
                }
                if (distance < bestAnyDistance) {
                    bestAnyDistance = distance;
                    bestAny = local;
                }
            }
        }
        Point chosen = bestInterior != null ? bestInterior : bestAny;
        if (chosen == null) {
            throw new IllegalStateException("template '" + template.name() + "' has no walkable cells");
        }
        return placed.world(chosen);
    }

    private static void markRoom(boolean[] roomCells, int width, Room room) {
        for (int y = room.y(); y < room.y() + room.h(); y++) {
            for (int x = room.x(); x < room.x() + room.w(); x++) {
                roomCells[y * width + x] = true;
            }
        }
    }

    private static void markShapeWalls(boolean[] roomCells, int width, Room room) {
        for (int y = room.y(); y < room.y() + room.h(); y++) {
            for (int x = room.x(); x < room.x() + room.w(); x++) {
                if (!room.containsShapeCell(x, y)) {
                    roomCells[y * width + x] = true;
                }
            }
        }
    }

    private static List<Room> roomsOf(List<PlacedRoom> placed) {
        List<Room> rooms = new ArrayList<>(placed.size());
        for (PlacedRoom room : placed) {
            rooms.add(room.room());
        }
        return rooms;
    }

    private static boolean overlaps(Room room, List<Room> rooms) {
        for (Room other : rooms) {
            if (room.intersects(other, ROOM_MARGIN)) {
                return true;
            }
        }
        return false;
    }

    private static RoomShape chooseShape(GameRandom rnd, int width, int height) {
        if (width < 5 || height < 5) {
            return RoomShape.RECTANGLE;
        }
        int roll = rnd.nextInt(100);
        if (roll < 55) {
            return RoomShape.RECTANGLE;
        }
        return switch ((roll - 55) % 4) {
            case 0 -> RoomShape.L_SHAPE;
            case 1 -> RoomShape.CROSS;
            case 2 -> RoomShape.ROUND;
            default -> RoomShape.PILLARED;
        };
    }

    private static void carveRoom(Grid grid, Room room) {
        for (int y = room.y(); y < room.y() + room.h(); y++) {
            for (int x = room.x(); x < room.x() + room.w(); x++) {
                if (room.containsShapeCell(x, y)) {
                    grid.set(x, y, Tile.FLOOR);
                }
            }
        }
    }

    private static void carveRoom(Grid grid, PlacedRoom placed) {
        Room room = placed.room();
        RoomTemplate template = placed.template();
        if (template == null) {
            carveRoom(grid, room);
            return;
        }
        for (int y = 0; y < room.h(); y++) {
            for (int x = 0; x < room.w(); x++) {
                grid.set(room.x() + x, room.y() + y,
                        template.isWalkable(x, y) ? Tile.FLOOR : Tile.WALL);
            }
        }
    }

    /** Г-образный коридор: порядок «горизонталь → вертикаль» или наоборот выбирается случайно. */
    private static void carveCorridor(Grid grid, Point from, Point to, GameRandom rnd) {
        if (rnd.nextBoolean()) {
            carveHorizontal(grid, from.x(), to.x(), from.y());
            carveVertical(grid, from.y(), to.y(), to.x());
        } else {
            carveVertical(grid, from.y(), to.y(), from.x());
            carveHorizontal(grid, from.x(), to.x(), to.y());
        }
    }

    private static void carveHorizontal(Grid grid, int x1, int x2, int y) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            grid.set(x, y, Tile.FLOOR);
        }
    }

    private static void carveVertical(Grid grid, int y1, int y2, int x) {
        for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
            grid.set(x, y, Tile.FLOOR);
        }
    }

    private record PlacedRoom(Room room, RoomTemplate template) {

        private Point world(Point local) {
            return new Point(room.x() + local.x(), room.y() + local.y());
        }
    }

    private record Link(Point inside, Point outside) {
    }
}
