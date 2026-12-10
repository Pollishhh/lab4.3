package antcolony;

/** Город (узел графа). */
public class Node {
    private final int id;
    private final String name;
    private final double x; // 0..1
    private final double y; // 0..1

    public Node(int id, String name, double x, double y) {
        this.id = id;
        this.name = name;
        this.x = x;
        this.y = y;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public double getX() { return x; }
    public double getY() { return y; }

    @Override
    public String toString() {
        return name;
    }
}
