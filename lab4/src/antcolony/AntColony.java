package antcolony;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Алгоритм муравьиной колонии (Ant System).
 * В начале муравьи ходят почти случайно,
 * после нескольких циклов сходятся к кратчайшему пути
 * и в финале все движутся по нему.
 */
public class AntColony {
    private final Graph graph;
    private final int antCount;
    private final int maxIterations;
    private final double alpha;
    private final double beta;
    private final double rho;
    private final double Q;
    private final Random random;

    private final List<Ant> ants = new ArrayList<>();
    private int iteration;
    private double bestLength = Double.MAX_VALUE;
    private List<Node> bestTour = new ArrayList<>();
    private boolean finished;
    private boolean showcasing;
    private int[] showcaseIndex;

    private double moveDurationMs = 400;

    public AntColony(Graph graph, int antCount, int maxIterations,
                     double alpha, double beta, double rho, double Q) {
        this.graph = graph;
        this.antCount = antCount;
        this.maxIterations = maxIterations;
        this.alpha = alpha;
        this.beta = beta;
        this.rho = rho;
        this.Q = Q;
        this.random = new Random(42);
        reset();
    }

    public void reset() {
        graph.resetPheromones();
        iteration = 0;
        bestLength = Double.MAX_VALUE;
        bestTour.clear();
        finished = false;
        showcasing = false;
        showcaseIndex = null;
        createAnts();
    }

    private void createAnts() {
        ants.clear();
        List<Node> nodes = graph.getNodes();
        for (int i = 0; i < antCount; i++) {
            ants.add(new Ant(i, nodes.get(i % nodes.size())));
        }
    }

    public List<Ant> getAnts() { return ants; }
    public int getIteration() { return iteration; }
    public double getBestLength() { return bestLength; }
    public List<Node> getBestTour() { return bestTour; }
    public boolean isFinished() { return finished; }
    public boolean isShowcasing() { return showcasing; }
    public boolean hasBestTour() {
        return bestTour != null && bestTour.size() >= 2
                && bestLength < Double.MAX_VALUE / 2;
    }
    public Graph getGraph() { return graph; }
    public double getMoveDurationMs() { return moveDurationMs; }

    public void setMoveDurationMs(double ms) {
        this.moveDurationMs = Math.max(50, ms);
    }

    public void tick(double elapsedMs) {
        if (showcasing) {
            tickShowcase(elapsedMs);
            return;
        }
        if (finished) return;

        for (Ant ant : ants) {
            if (ant.isFinished()) continue;

            if (ant.isMoving()) {
                ant.advance(elapsedMs, ant.getMoveDurationMs());
            }

            int guard = 0;
            while (!ant.isFinished() && !ant.isMoving() && guard++ < 3) {
                Node next = chooseNext(ant);
                if (next == null || next == ant.getCurrentNode()) {
                    ant.finishImmediately();
                    break;
                }
                Edge e = graph.getEdge(ant.getCurrentNode(), next);
                if (e == null) {
                    ant.finishImmediately();
                    break;
                }
                ant.addDistance(e.getDistance());
                double duration = moveDurationMs * (e.getDistance() / 20.0);
                duration = Math.max(150, Math.min(900, duration));
                ant.startMove(next, duration);
            }
        }

        if (allFinished()) {
            completeIteration();
        }
    }

    public void step() {
        if (showcasing) {
            tickShowcase(50);
            return;
        }
        if (finished) return;

        for (Ant ant : ants) {
            if (ant.isFinished()) continue;
            if (!ant.isMoving()) {
                Node next = chooseNext(ant);
                if (next != null && next != ant.getCurrentNode()) {
                    Edge e = graph.getEdge(ant.getCurrentNode(), next);
                    if (e != null) {
                        double duration = moveDurationMs * (e.getDistance() / 20.0);
                        duration = Math.max(150, Math.min(900, duration));
                        ant.startMove(next, duration);
                    } else {
                        ant.finishImmediately();
                    }
                } else {
                    ant.finishImmediately();
                }
            }
            ant.forceCompleteMove(graph);
        }

        if (allFinished()) {
            completeIteration();
        }
    }

    private boolean allFinished() {
        for (Ant a : ants) {
            if (!a.isFinished()) return false;
        }
        return !ants.isEmpty();
    }

    private Node chooseNext(Ant ant) {
        int cityCount = graph.getNodes().size();
        if (ant.getVisited().size() >= cityCount) {
            return ant.getTour().get(0);
        }

        List<Node> candidates = new ArrayList<>();
        List<Double> weights = new ArrayList<>();
        double total = 0;

        double progress = Math.min(1.0, iteration / 8.0);
        double effAlpha = alpha * progress;
        double effBeta = beta * progress;

        for (Node cand : graph.getNeighbors(ant.getCurrentNode())) {
            if (ant.getVisited().contains(cand.getId())) continue;

            Edge e = graph.getEdge(ant.getCurrentNode(), cand);
            if (e == null) continue;

            double tau = Math.max(e.getPheromone(), 1e-9);
            double eta = 1.0 / e.getDistance();
            double w = Math.pow(tau, effAlpha) * Math.pow(eta, effBeta);
            if (Double.isNaN(w) || w < 0) w = 0;

            candidates.add(cand);
            weights.add(w);
            total += w;
        }

        if (candidates.isEmpty()) {
            return ant.getTour().get(0);
        }
        if (total <= 0) {
            return candidates.get(random.nextInt(candidates.size()));
        }

        double r = random.nextDouble() * total;
        double sum = 0;
        for (int i = 0; i < candidates.size(); i++) {
            sum += weights.get(i);
            if (r <= sum) return candidates.get(i);
        }
        return candidates.get(candidates.size() - 1);
    }

    private void completeIteration() {
        int cityCount = graph.getNodes().size();

        for (Ant ant : ants) {
            List<Node> tour = ant.getTour();
            int visited = ant.getVisited().size();
            boolean returnedHome = !tour.isEmpty()
                    && tour.get(tour.size() - 1) == tour.get(0);
            // полный тур: все города посещены и возврат домой
            boolean complete = visited >= cityCount && returnedHome && tour.size() >= cityCount + 1;

            if (complete && ant.getPathLength() > 0 && ant.getPathLength() < bestLength) {
                bestLength = ant.getPathLength();
                bestTour = new ArrayList<>(tour);
            }
        }

        for (Edge e : graph.getEdges()) {
            e.evaporate(rho);
        }

        for (Ant ant : ants) {
            if (ant.getPathLength() <= 0) continue;
            double deposit = Q / ant.getPathLength();
            List<Node> tour = ant.getTour();
            for (int i = 0; i < tour.size() - 1; i++) {
                Edge e = graph.getEdge(tour.get(i), tour.get(i + 1));
                if (e != null) {
                    e.addPheromone(deposit);
                }
            }
        }

        iteration++;
        if (iteration >= maxIterations) {
            finished = true;
            if (hasBestTour()) {
                startShowcase();
            }
        } else {
            createAnts();
        }
    }

    private void startShowcase() {
        if (!hasBestTour()) {
            showcasing = false;
            return;
        }

        showcasing = true;
        int segments = bestTour.size() - 1;
        ants.clear();
        showcaseIndex = new int[antCount];

        for (int i = 0; i < antCount; i++) {
            int idx = (segments > 0)
                    ? (i * segments / Math.max(1, antCount)) % segments
                    : 0;
            showcaseIndex[i] = idx;
            Node at = bestTour.get(idx);
            ants.add(new Ant(i, at));
            startShowcaseMove(i);
        }
    }

    private void startShowcaseMove(int antIdx) {
        if (!hasBestTour()) return;
        int segments = bestTour.size() - 1;
        int from = showcaseIndex[antIdx] % segments;
        showcaseIndex[antIdx] = from;
        Node fromNode = bestTour.get(from);
        Node toNode = bestTour.get(from + 1);

        Ant ant = ants.get(antIdx);
        ant.reset(fromNode);

        Edge e = graph.getEdge(fromNode, toNode);
        double dist = (e != null) ? e.getDistance() : 15.0;
        double duration = moveDurationMs * (dist / 20.0);
        duration = Math.max(180, Math.min(800, duration));
        ant.startMove(toNode, duration);
    }

    private void tickShowcase(double elapsedMs) {
        if (!hasBestTour()) return;
        int segments = bestTour.size() - 1;

        for (int i = 0; i < ants.size(); i++) {
            Ant ant = ants.get(i);
            if (ant.isMoving()) {
                boolean arrived = ant.advance(elapsedMs, ant.getMoveDurationMs());
                if (arrived) {
                    showcaseIndex[i] = (showcaseIndex[i] + 1) % segments;
                    startShowcaseMove(i);
                }
            } else {
                startShowcaseMove(i);
            }
        }
    }
}
