package antcolony;

import javax.swing.*;
import java.awt.*;

/** Главное окно. */
public class MainFrame extends JFrame {
    private Graph graph;
    private AntColony colony;
    private final GraphPanel panel;
    private Timer timer;

    private final JLabel iterLabel = new JLabel("Итерация: 0");
    private final JLabel bestLabel = new JLabel("Лучший путь: —");
    private final JLabel statusLabel = new JLabel("Готов к запуску");

    private final JSpinner citySpinner = new JSpinner(new SpinnerNumberModel(9, 3, 18, 1));
    private final JSpinner antSpinner = new JSpinner(new SpinnerNumberModel(9, 1, 30, 1));
    private final JSpinner iterSpinner = new JSpinner(new SpinnerNumberModel(50, 10, 300, 5));

    public MainFrame() {
        super("Алгоритм муравьиной колонии");

        graph = Graph.createTree(9, 1.0);
        colony = new AntColony(graph, 9, 50, 1.0, 2.0, 0.4, 30.0);
        panel = new GraphPanel(graph, colony);
        timer = new Timer(20, e -> onTick());

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        add(panel, BorderLayout.CENTER);
        add(createControlPanel(), BorderLayout.EAST);
        setSize(1150, 720);
        setLocationRelativeTo(null);
        updateLabels();
    }

    private JPanel createControlPanel() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(15, 12, 15, 12));
        p.setPreferredSize(new Dimension(280, 650));

        p.add(title("Состояние"));
        p.add(Box.createVerticalStrut(8));
        p.add(iterLabel);
        p.add(bestLabel);
        p.add(statusLabel);
        p.add(Box.createVerticalStrut(16));

        p.add(title("Карта"));
        p.add(Box.createVerticalStrut(6));
        p.add(labeled("Число городов:", citySpinner));
        p.add(Box.createVerticalStrut(4));
        p.add(labeled("Число муравьёв:", antSpinner));
        p.add(Box.createVerticalStrut(8));

        JButton newMapBtn = new JButton("Новая карта");
        newMapBtn.setAlignmentX(LEFT_ALIGNMENT);
        newMapBtn.setMaximumSize(new Dimension(250, 32));
        newMapBtn.addActionListener(e -> newMap());
        p.add(newMapBtn);
        p.add(Box.createVerticalStrut(16));

        p.add(title("Запуск"));
        p.add(Box.createVerticalStrut(6));
        p.add(labeled("Число итераций:", iterSpinner));
        p.add(Box.createVerticalStrut(10));

        JButton startBtn = new JButton("Старт");
        startBtn.setAlignmentX(LEFT_ALIGNMENT);
        startBtn.setMaximumSize(new Dimension(250, 32));
        startBtn.addActionListener(e -> start());
        p.add(startBtn);
        p.add(Box.createVerticalStrut(4));

        JButton stepBtn = new JButton("Шаг");
        stepBtn.setAlignmentX(LEFT_ALIGNMENT);
        stepBtn.setMaximumSize(new Dimension(250, 32));
        stepBtn.addActionListener(e -> {
            stopTimer();
            colony.step();
            updateLabels();
            panel.repaint();
            if (colony.isShowcasing()) {
                statusLabel.setText("Все муравьи идут по кратчайшему пути");
            } else if (colony.isFinished()) {
                statusLabel.setText("Готово. Найден кратчайший путь.");
            }
        });
        p.add(stepBtn);
        p.add(Box.createVerticalStrut(4));

        JButton resetBtn = new JButton("Сброс");
        resetBtn.setAlignmentX(LEFT_ALIGNMENT);
        resetBtn.setMaximumSize(new Dimension(250, 32));
        resetBtn.addActionListener(e -> resetColony());
        p.add(resetBtn);
        p.add(Box.createVerticalStrut(18));

        p.add(title("Параметры"));
        p.add(Box.createVerticalStrut(4));
        p.add(new JLabel("<html>α = 1.0 (феромон)<br>β = 2.0 (расстояние)<br>ρ = 0.4 (испарение)<br>Q = 30</html>"));
        p.add(Box.createVerticalGlue());
        return p;
    }

    private JPanel labeled(String text, JComponent comp) {
        JPanel row = new JPanel(new BorderLayout(6, 0));
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(250, 30));
        row.add(new JLabel(text), BorderLayout.WEST);
        comp.setPreferredSize(new Dimension(70, 26));
        row.add(comp, BorderLayout.EAST);
        return row;
    }

    private JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 15f));
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private void newMap() {
        stopTimer();
        int n = (Integer) citySpinner.getValue();
        int ants = (Integer) antSpinner.getValue();
        int iters = (Integer) iterSpinner.getValue();
        graph = Graph.createTree(n, 1.0);
        colony = new AntColony(graph, ants, iters, 1.0, 2.0, 0.4, 30.0);
        panel.setGraph(graph);
        panel.setColony(colony);
        statusLabel.setText("Карта: " + n + " городов");
        updateLabels();
        panel.repaint();
    }

    private void start() {
        stopTimer();
        int ants = (Integer) antSpinner.getValue();
        int iters = (Integer) iterSpinner.getValue();
        colony = new AntColony(graph, ants, iters, 1.0, 2.0, 0.4, 30.0);
        panel.setColony(colony);
        statusLabel.setText("Работает...");
        timer.start();
    }

    private void resetColony() {
        stopTimer();
        colony.reset();
        panel.setColony(colony);
        updateLabels();
        statusLabel.setText("Сброшено");
        panel.repaint();
    }

    private void stopTimer() {
        if (timer.isRunning()) timer.stop();
    }

    private void onTick() {
        colony.tick(20);
        updateLabels();
        panel.repaint();
        if (colony.isShowcasing()) {
            statusLabel.setText("Все муравьи идут по кратчайшему пути");
        } else if (colony.isFinished()) {
            timer.stop();
            if (colony.hasBestTour()) {
                statusLabel.setText("Готово. Найден кратчайший путь.");
            } else {
                statusLabel.setText("Готово. Полный путь не найден.");
            }
        }
    }

    private void updateLabels() {
        iterLabel.setText("Итерация: " + colony.getIteration());
        if (colony.getBestLength() < Double.MAX_VALUE / 2) {
            bestLabel.setText(String.format("Лучший путь: %.1f", colony.getBestLength()));
        } else {
            bestLabel.setText("Лучший путь: —");
        }
    }
}
