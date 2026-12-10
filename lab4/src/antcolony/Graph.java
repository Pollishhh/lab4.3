package antcolony;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Неориентированный взвешенный граф. */
public class Graph {
    private final List<Node> nodes = new ArrayList<>();
    private final List<Edge> edges = new ArrayList<>();
    private final double initialPheromone;

    public Graph(double initialPheromone) {
        this.initialPheromone = initialPheromone;
    }

    public void addNode(Node node) {
        nodes.add(node);
    }

    public void addEdge(Node a, Node b, double distance) {
        edges.add(new Edge(a, b, distance, initialPheromone));
    }

    public List<Node> getNodes() {
        return Collections.unmodifiableList(nodes);
    }

    public List<Edge> getEdges() {
        return Collections.unmodifiableList(edges);
    }

    public Edge getEdge(Node a, Node b) {
        for (Edge e : edges) {
            if (e.connects(a, b)) return e;
        }
        return null;
    }

    public List<Node> getNeighbors(Node node) {
        List<Node> result = new ArrayList<>();
        for (Edge e : edges) {
            if (e.getA() == node) result.add(e.getB());
            else if (e.getB() == node) result.add(e.getA());
        }
        return result;
    }

    public void resetPheromones() {
        for (Edge e : edges) {
            e.reset(initialPheromone);
        }
    }

    /**
     * Древовидная карта:
     * - рёбра дерева
     * - связи между «братьями» (дети одного родителя)
     * - несколько мостов для циклов
     * Без полного графа и без густой паутины.
     */
    public static Graph createTree(int n, double initialPheromone) {
        if (n < 3) n = 3;
        if (n > 16) n = 16;

        Graph g = new Graph(initialPheromone);
        Node[] cities = new Node[n];
        Random rnd = new Random(System.currentTimeMillis() ^ (n * 2654435761L));

        int[] levelOf = new int[n];
        int[] parentOf = new int[n];
        int[] childCount = new int[n];
        parentOf[0] = -1;
        levelOf[0] = 0;

        int next = 1;
        int parentIdx = 0;
        while (next < n) {
            int maxChildren = (parentIdx == 0) ? 2 : 3;
            if (childCount[parentIdx] >= maxChildren) {
                parentIdx++;
                if (parentIdx >= next) break;
                continue;
            }
            parentOf[next] = parentIdx;
            levelOf[next] = levelOf[parentIdx] + 1;
            childCount[parentIdx]++;
            next++;
        }

        int maxLevel = 0;
        for (int i = 0; i < n; i++) {
            if (levelOf[i] > maxLevel) maxLevel = levelOf[i];
        }

        int[] onLevel = new int[maxLevel + 1];
        int[] indexOnLevel = new int[n];
        for (int i = 0; i < n; i++) {
            indexOnLevel[i] = onLevel[levelOf[i]];
            onLevel[levelOf[i]]++;
        }

        for (int i = 0; i < n; i++) {
            double y = 0.10 + (maxLevel == 0 ? 0 : (0.78 * levelOf[i] / (double) maxLevel));
            int cnt = onLevel[levelOf[i]];
            double x;
            if (cnt == 1) {
                x = 0.50;
            } else {
                x = 0.10 + 0.80 * indexOnLevel[i] / (double) (cnt - 1);
            }
            x += (rnd.nextDouble() - 0.5) * 0.05;
            y += (rnd.nextDouble() - 0.5) * 0.04;
            x = Math.min(0.92, Math.max(0.08, x));
            y = Math.min(0.92, Math.max(0.08, y));

            cities[i] = new Node(i, String.valueOf(i + 1), x, y);
            g.addNode(cities[i]);
        }

        // 1) Рёбра дерева
        for (int i = 1; i < n; i++) {
            if (parentOf[i] >= 0) {
                addEuclidean(g, cities[parentOf[i]], cities[i]);
            }
        }

        // 2) Связи между братьями (дети одного родителя)
        for (int p = 0; p < n; p++) {
            List<Integer> kids = new ArrayList<>();
            for (int i = 1; i < n; i++) {
                if (parentOf[i] == p) kids.add(i);
            }
            for (int k = 0; k + 1 < kids.size(); k++) {
                addEuclidean(g, cities[kids.get(k)], cities[kids.get(k + 1)]);
            }
        }

        // 2b) Соседи на одном уровне — цепочка (чтобы чаще существовал полный обход)
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                if (levelOf[i] == levelOf[j] && Math.abs(indexOnLevel[i] - indexOnLevel[j]) == 1) {
                    addEuclidean(g, cities[i], cities[j]);
                }
            }
        }

        // 3) Мосты для циклов
        List<Integer> leaves = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (childCount[i] == 0) leaves.add(i);
        }

        if (!leaves.isEmpty()) {
            addEuclidean(g, cities[leaves.get(0)], cities[0]);
        }
        if (leaves.size() >= 2) {
            addEuclidean(g, cities[leaves.get(leaves.size() - 1)], cities[0]);
        }
        // поперечный мост между левой и правой половиной листьев
        if (leaves.size() >= 3) {
            addEuclidean(g, cities[leaves.get(0)], cities[leaves.get(leaves.size() / 2)]);
        }
        if (leaves.size() >= 4) {
            addEuclidean(g, cities[leaves.get(leaves.size() / 2)], cities[leaves.get(leaves.size() - 1)]);
        }
        // связь двух узлов 1-го уровня, если их ещё нет
        if (n >= 3) {
            addEuclidean(g, cities[1], cities[2]);
        }

        return g;
    }

    private static void addEuclidean(Graph g, Node a, Node b) {
        if (a == b) return;
        if (g.getEdge(a, b) != null) return;
        double dx = a.getX() - b.getX();
        double dy = a.getY() - b.getY();
        double dist = Math.round(Math.sqrt(dx * dx + dy * dy) * 50.0 * 10) / 10.0;
        g.addEdge(a, b, Math.max(1.0, dist));
    }
}
