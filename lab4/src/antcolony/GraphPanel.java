package antcolony;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;

/** Панель отрисовки графа и муравьёв. */
public class GraphPanel extends JPanel {
    private static final Color[] ANT_COLORS = {
            new Color(220, 60, 60),
            new Color(40, 120, 200),
            new Color(230, 150, 40),
            new Color(130, 80, 180),
            new Color(30, 150, 120),
            new Color(200, 80, 140)
    };

    private Graph graph;
    private AntColony colony;

    public GraphPanel(Graph graph, AntColony colony) {
        this.graph = graph;
        this.colony = colony;
        setBackground(new Color(248, 250, 252));
    }

    public void setColony(AntColony colony) {
        this.colony = colony;
    }

    public void setGraph(Graph graph) {
        this.graph = graph;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int margin = 55;

        double maxPheromone = 0.1;
        for (Edge e : graph.getEdges()) {
            maxPheromone = Math.max(maxPheromone, e.getPheromone());
        }

        List<Node> best = colony.getBestTour();

        // Рёбра (их мало — можно рисовать спокойно)
        for (Edge e : graph.getEdges()) {
            if (isEdgeOnBest(e, best)) continue;

            int x1 = margin + (int) (e.getA().getX() * (w - 2 * margin));
            int y1 = margin + (int) (e.getA().getY() * (h - 2 * margin));
            int x2 = margin + (int) (e.getB().getX() * (w - 2 * margin));
            int y2 = margin + (int) (e.getB().getY() * (h - 2 * margin));

            float pher = (float) (e.getPheromone() / maxPheromone);
            int alpha = (int) (70 + 100 * pher);
            g2.setColor(new Color(90, 130, 175, Math.min(180, alpha)));
            g2.setStroke(new BasicStroke(1.8f + 2.0f * pher));
            g2.drawLine(x1, y1, x2, y2);
        }

        // Лучший путь
        if (best.size() > 1) {
            g2.setColor(new Color(46, 160, 67, 230));
            g2.setStroke(new BasicStroke(4.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < best.size() - 1; i++) {
                Node a = best.get(i);
                Node b = best.get(i + 1);
                int x1 = margin + (int) (a.getX() * (w - 2 * margin));
                int y1 = margin + (int) (a.getY() * (h - 2 * margin));
                int x2 = margin + (int) (b.getX() * (w - 2 * margin));
                int y2 = margin + (int) (b.getY() * (h - 2 * margin));
                g2.drawLine(x1, y1, x2, y2);
            }
        }

        // Подписи длин всех существующих дорог
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        FontMetrics fm = g2.getFontMetrics();
        for (Edge e : graph.getEdges()) {
            boolean onBest = isEdgeOnBest(e, best);

            int x1 = margin + (int) (e.getA().getX() * (w - 2 * margin));
            int y1 = margin + (int) (e.getA().getY() * (h - 2 * margin));
            int x2 = margin + (int) (e.getB().getX() * (w - 2 * margin));
            int y2 = margin + (int) (e.getB().getY() * (h - 2 * margin));

            int mx = (x1 + x2) / 2;
            int my = (y1 + y2) / 2;
            double len = Math.hypot(x2 - x1, y2 - y1);
            if (len > 1) {
                mx += (int) (-(y2 - y1) / len * 12);
                my += (int) ((x2 - x1) / len * 12);
            }

            String label = formatDist(e.getDistance());
            int tw = fm.stringWidth(label);
            int th = fm.getAscent();

            g2.setColor(new Color(255, 255, 255, 230));
            g2.fillRoundRect(mx - tw / 2 - 3, my - th / 2 - 2, tw + 6, th + 4, 6, 6);

            g2.setColor(onBest ? new Color(20, 110, 45) : new Color(50, 60, 70));
            if (onBest) g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            else g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
            FontMetrics fm2 = g2.getFontMetrics();
            g2.drawString(label, mx - fm2.stringWidth(label) / 2, my + fm2.getAscent() / 2 - 2);
        }

        // Города
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        for (Node n : graph.getNodes()) {
            int x = margin + (int) (n.getX() * (w - 2 * margin));
            int y = margin + (int) (n.getY() * (h - 2 * margin));

            g2.setColor(new Color(255, 255, 255, 240));
            g2.fillOval(x - 17, y - 17, 34, 34);
            g2.setColor(new Color(35, 55, 85));
            g2.fillOval(x - 14, y - 14, 28, 28);
            g2.setColor(Color.WHITE);
            String name = n.getName();
            FontMetrics nfm = g2.getFontMetrics();
            g2.drawString(name, x - nfm.stringWidth(name) / 2, y + 5);
        }

        // Муравьи
        List<Ant> ants = colony.getAnts();
        for (int i = 0; i < ants.size(); i++) {
            Ant ant = ants.get(i);
            int x = margin + (int) (ant.getDisplayX() * (w - 2 * margin));
            int y = margin + (int) (ant.getDisplayY() * (h - 2 * margin));
            Color c = ANT_COLORS[i % ANT_COLORS.length];
            g2.setColor(c);
            g2.fillOval(x - 7, y - 7, 14, 14);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawOval(x - 7, y - 7, 14, 14);
        }
    }

    private boolean isEdgeOnBest(Edge e, List<Node> best) {
        if (best == null || best.size() < 2) return false;
        for (int i = 0; i < best.size() - 1; i++) {
            if (e.connects(best.get(i), best.get(i + 1))) return true;
        }
        return false;
    }

    private String formatDist(double d) {
        if (Math.abs(d - Math.round(d)) < 0.05) {
            return String.valueOf((int) Math.round(d));
        }
        return String.format("%.1f", d).replace('.', ',');
    }
}
