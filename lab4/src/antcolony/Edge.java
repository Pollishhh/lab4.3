package antcolony;

/** Дорога между двумя городами. */
public class Edge {
    private final Node a;
    private final Node b;
    private final double distance;
    private double pheromone;

    public Edge(Node a, Node b, double distance, double initialPheromone) {
        this.a = a;
        this.b = b;
        this.distance = distance;
        this.pheromone = initialPheromone;
    }

    public Node getA() { return a; }
    public Node getB() { return b; }
    public double getDistance() { return distance; }
    public double getPheromone() { return pheromone; }

    public boolean connects(Node x, Node y) {
        return (a == x && b == y) || (a == y && b == x);
    }

    public Node getOther(Node node) {
        if (node == a) return b;
        if (node == b) return a;
        throw new IllegalArgumentException("Узел не принадлежит ребру");
    }

    public void evaporate(double rho) {
        pheromone = Math.max(0.0001, pheromone * (1.0 - rho));
    }

    public void addPheromone(double amount) {
        if (amount > 0) {
            pheromone += amount;
        }
    }

    public void reset(double initial) {
        pheromone = initial;
    }
}
