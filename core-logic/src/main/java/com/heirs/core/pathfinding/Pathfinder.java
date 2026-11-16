package com.heirs.core.pathfinding;

import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Поиск кратчайшего пути по 4 соседям (ТЗ, FR-AI-04). Эвристика — манхэттенское расстояние,
 * поэтому A* возвращает путь той же длины, что и BFS, но исследует меньше клеток.
 *
 * <p>Путь не содержит стартовую клетку и содержит цель; для совпадающих точек возвращается
 * пустой список. Если цель недостижима, путь не существует ({@link Optional#empty()}).
 * Порядок соседей фиксирован (вверх, вправо, вниз, влево), а очередь упорядочена по f, h и
 * координатам — результат детерминирован и пригоден для replay.
 */
public final class Pathfinder {

    private Pathfinder() {
    }

    /** Кратчайший путь от {@code from} до {@code to} или пустой Optional, если пути нет. */
    public static Optional<List<Point>> findPath(Grid grid, Point from, Point to) {
        Objects.requireNonNull(grid, "grid");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (!grid.isWalkable(from) || !grid.isWalkable(to)) {
            return Optional.empty();
        }
        if (from.equals(to)) {
            return Optional.of(List.of());
        }

        Map<Point, Integer> gScore = new HashMap<>();
        Map<Point, Point> cameFrom = new HashMap<>();
        Set<Point> closed = new HashSet<>();
        PriorityQueue<Node> open = new PriorityQueue<>(NODE_ORDER);

        gScore.put(from, 0);
        open.add(new Node(from, 0, heuristic(from, to), heuristic(from, to)));

        while (!open.isEmpty()) {
            Node current = open.poll();
            if (!closed.add(current.point())) {
                continue;
            }
            if (current.point().equals(to)) {
                return Optional.of(reconstruct(cameFrom, from, to));
            }
            int nextG = current.g() + 1;
            for (Point neighbour : current.point().neighbors4()) {
                if (!grid.isWalkable(neighbour) || closed.contains(neighbour)) {
                    continue;
                }
                Integer known = gScore.get(neighbour);
                if (known != null && known <= nextG) {
                    continue;
                }
                gScore.put(neighbour, nextG);
                cameFrom.put(neighbour, current.point());
                int h = heuristic(neighbour, to);
                open.add(new Node(neighbour, nextG, nextG + h, h));
            }
        }
        return Optional.empty();
    }

    private static List<Point> reconstruct(
            Map<Point, Point> cameFrom, Point from, Point to) {
        List<Point> reversed = new ArrayList<>();
        Point current = to;
        while (!current.equals(from)) {
            reversed.add(current);
            current = cameFrom.get(current);
        }
        Collections.reverse(reversed);
        return List.copyOf(reversed);
    }

    private static int heuristic(Point from, Point to) {
        return from.manhattan(to);
    }

    private record Node(Point point, int g, int f, int h) {
    }

    private static final Comparator<Node> NODE_ORDER = Comparator
            .comparingInt(Node::f)
            .thenComparingInt(Node::h)
            .thenComparingInt(node -> node.point().y())
            .thenComparingInt(node -> node.point().x());
}
