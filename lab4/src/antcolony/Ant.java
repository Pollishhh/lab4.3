package antcolony;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Муравей, строящий замкнутый маршрут. */
public class Ant {
    private final int id;
    private Node startNode;
    private Node currentNode;
    private Node targetNode;
    private final List<Node> tour = new ArrayList<>();
    private final Set<Integer> visited = new HashSet<>();
    private double pathLength;
    private double progress; // 0..1 — для анимации
    private boolean finished;
    private double moveDurationMs = 400;

    public Ant(int id, Node start) {
        this.id = id;
        reset(start);
    }

    public void reset(Node start) {
        this.startNode = start;
        this.currentNode = start;
        this.targetNode = null;
        tour.clear();
        tour.add(start);
        visited.clear();
        visited.add(start.getId());
        pathLength = 0;
        progress = 0;
        finished = false;
    }

    public int getId() { return id; }
    public Node getCurrentNode() { return currentNode; }
    public Node getTargetNode() { return targetNode; }
    public List<Node> getTour() { return new ArrayList<>(tour); }
    public Set<Integer> getVisited() { return new HashSet<>(visited); }
    public double getPathLength() { return pathLength; }
    public double getProgress() { return progress; }
    public boolean isFinished() { return finished; }
    public boolean isMoving() { return targetNode != null; }

    /** Начать движение к следующему городу. durationMs — время на этот отрезок. */
    public void startMove(Node next, double durationMs) {
        if (finished || targetNode != null || next == null) return;
        if (next == currentNode) {
            // «ход в себя» — сразу завершаем, без зависания на точке
            finishImmediately();
            return;
        }
        targetNode = next;
        progress = 0;
        this.moveDurationMs = Math.max(120, durationMs);
    }

    public double getMoveDurationMs() {
        return moveDurationMs;
    }

    /** Продвинуть анимацию. Возвращает true, если дошёл до цели. */
    public boolean advance(double elapsedMs, double durationMs) {
        if (targetNode == null || finished) return false;
        progress += elapsedMs / durationMs;
        if (progress >= 1.0) {
            completeMove();
            return true;
        }
        return false;
    }

    private void completeMove() {
        // длина будет добавлена снаружи через Graph
        currentNode = targetNode;
        tour.add(currentNode);
        targetNode = null;
        progress = 0;

        if (currentNode == startNode) {
            // вернулись в начало (полный или неполный тур) — цикл закончен
            finished = true;
        } else {
            visited.add(currentNode.getId());
        }
    }

    /** Принудительно завершить текущий шаг (для пошагового режима). */
    public void forceCompleteMove(Graph graph) {
        if (targetNode == null) return;
        Edge e = graph.getEdge(currentNode, targetNode);
        if (e != null) {
            pathLength += e.getDistance();
        }
        completeMove();
    }

    public void addDistance(double dist) {
        pathLength += dist;
    }

    /** Сразу завершить тур (тупик / уже дома). */
    public void finishImmediately() {
        targetNode = null;
        progress = 0;
        finished = true;
        currentNode = startNode;
    }

    public double getDisplayX() {
        if (targetNode == null) return currentNode.getX();
        return currentNode.getX() + (targetNode.getX() - currentNode.getX()) * progress;
    }

    public double getDisplayY() {
        if (targetNode == null) return currentNode.getY();
        return currentNode.getY() + (targetNode.getY() - currentNode.getY()) * progress;
    }
}
