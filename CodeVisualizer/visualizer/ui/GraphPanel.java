package visualizer.ui;

import visualizer.CodeVisualizer;
import visualizer.model.ClassNode;
import visualizer.model.RelationshipEdge;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.io.*;
import java.util.*;
import java.util.List;

public class GraphPanel extends JPanel {

    private CodeVisualizer parentFrame;
    private List<ClassNode> nodes = new ArrayList<>();
    private List<RelationshipEdge> edges = new ArrayList<>();
    private Set<ClassNode> selectedNodes = new HashSet<>();
    private Set<ClassNode> impactedNodes = new HashSet<>();
    private boolean isImpactMode = false;
    private ClassNode dragAnchorNode = null, centralNode = null;
    private Point dragOffset = null, lastPanPoint = null;
    private double scaleFactor = 1.0, viewTranslateX = 0, viewTranslateY = 0;
    private boolean isFocusPanel;
    private Set<String> visibleEdgeTypes;
    private JTextField searchField;
    private String lastSearchQuery = "";
    private List<ClassNode> currentSearchResults = new ArrayList<>();
    private int currentSearchIndex = -1;
    private static final Map<String, Integer> EDGE_IMPORTANCE = Map.of(
            "extends", 3, "implements", 2, "has-a", 1, "uses", 0);
    private ClassNode hoveredNode = null;

    public GraphPanel(CodeVisualizer parent, boolean isFocusPanel, Set<String> initialFilters) {
        this.parentFrame = parent;
        this.isFocusPanel = isFocusPanel;
        this.visibleEdgeTypes = initialFilters;
        setBackground(Color.WHITE);
        setFocusable(true);
        setLayout(new BorderLayout());
        add(createEmbeddedSearchPanel(), BorderLayout.NORTH);
        setupKeyBindings();
        ToolTipManager.sharedInstance().registerComponent(this);

        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                Point p = viewToModel(e.getPoint());

                if (SwingUtilities.isLeftMouseButton(e)) {
                    ClassNode clicked = null;
                    for (ClassNode n : getVisibleNodes()) {
                        if (n.contains(p)) {
                            clicked = n;
                            break;
                        }
                    }

                    if (clicked != null) {
                        dragAnchorNode = clicked;
                        dragOffset = new Point(p.x - clicked.x, p.y - clicked.y);

                        if (isImpactMode) {
                            selectedNodes.clear();
                            selectedNodes.add(clicked);
                            calculateImpact(clicked);
                        } else {
                            if (e.isShiftDown()) {
                                if (selectedNodes.contains(clicked))
                                    selectedNodes.remove(clicked);
                                else
                                    selectedNodes.add(clicked);
                            } else if (!selectedNodes.contains(clicked)) {
                                selectedNodes.clear();
                                selectedNodes.add(clicked);
                            }
                            impactedNodes.clear();
                        }
                        repaint();
                        return;
                    }

                    if (!e.isShiftDown() && !isImpactMode) {
                        List<RelationshipEdge> clickedEdges = new ArrayList<>();
                        for (RelationshipEdge edge : edges) {
                            if (!visibleEdgeTypes.contains(edge.type))
                                continue;
                            if (!getVisibleNodes().contains(edge.from) || !getVisibleNodes().contains(edge.to))
                                continue;
                            Point p1 = modelToView(new Point(edge.from.x, edge.from.y));
                            Point p2 = modelToView(new Point(edge.to.x, edge.to.y));
                            if (Line2D.ptSegDist(p1.x, p1.y, p2.x, p2.y, e.getX(), e.getY()) < 8) {
                                clickedEdges.add(edge);
                            }
                        }

                        if (!clickedEdges.isEmpty()) {
                            RelationshipEdge edge = Collections.max(clickedEdges,
                                    Comparator.comparingInt(e2 -> EDGE_IMPORTANCE.getOrDefault(e2.type, -1)));
                            parentFrame.showModernDialog("Relationship Info",
                                    edge.from.name + " -> " + edge.type + " -> " + edge.to.name,
                                    JOptionPane.INFORMATION_MESSAGE);
                            selectedNodes.clear();
                            impactedNodes.clear();
                            repaint();
                            return;
                        }
                    }

                    if (!e.isShiftDown()) {
                        selectedNodes.clear();
                        impactedNodes.clear();
                        repaint();
                    }
                    lastPanPoint = e.getPoint();
                } else if (SwingUtilities.isRightMouseButton(e) || SwingUtilities.isMiddleMouseButton(e)) {
                    lastPanPoint = e.getPoint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragAnchorNode = null;
                lastPanPoint = null;
                setCursor(Cursor.getDefaultCursor());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragAnchorNode != null && SwingUtilities.isLeftMouseButton(e)) {
                    Point p = viewToModel(e.getPoint());
                    int dx = p.x - dragOffset.x - dragAnchorNode.x;
                    int dy = p.y - dragOffset.y - dragAnchorNode.y;
                    for (ClassNode n : selectedNodes) {
                        n.x += dx;
                        n.y += dy;
                    }
                } else if (lastPanPoint != null) {
                    setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                    viewTranslateX += (e.getX() - lastPanPoint.x) / scaleFactor;
                    viewTranslateY += (e.getY() - lastPanPoint.y) / scaleFactor;
                    lastPanPoint = e.getPoint();
                }
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    Point p = viewToModel(e.getPoint());
                    for (ClassNode n : getVisibleNodes()) {
                        if (n.contains(p)) {
                            if (isFocusPanel)
                                openCodeViewerTab(n);
                            else
                                openFocusTab(n);
                            return;
                        }
                    }
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                Point p = viewToModel(e.getPoint());
                ClassNode prevHover = hoveredNode;
                hoveredNode = null;
                for (ClassNode n : getVisibleNodes()) {
                    if (n.contains(p)) {
                        hoveredNode = n;
                        break;
                    }
                }
                if (prevHover != hoveredNode)
                    repaint();
            }
        };

        addMouseListener(adapter);
        addMouseMotionListener(adapter);
        addMouseWheelListener(e -> zoomToPoint((e.getPreciseWheelRotation() < 0) ? 1.1 : 0.9, e.getPoint()));
    }

    public void setImpactMode(boolean enabled) {
        this.isImpactMode = enabled;
        if (!enabled)
            impactedNodes.clear();
        else if (!selectedNodes.isEmpty())
            calculateImpact(selectedNodes.iterator().next());
        repaint();
    }

    private void calculateImpact(ClassNode target) {
        impactedNodes.clear();
        Set<ClassNode> visited = new HashSet<>();
        Stack<ClassNode> stack = new Stack<>();
        stack.push(target);
        visited.add(target);

        while (!stack.isEmpty()) {
            ClassNode current = stack.pop();
            for (RelationshipEdge edge : edges) {
                if (edge.to == current && visibleEdgeTypes.contains(edge.type)) {
                    if (!visited.contains(edge.from)) {
                        visited.add(edge.from);
                        impactedNodes.add(edge.from);
                        stack.push(edge.from);
                    }
                }
            }
        }
    }

    private JPanel createEmbeddedSearchPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        panel.setOpaque(false);
        searchField = new JTextField(15);
        searchField.putClientProperty("JTextField.placeholderText", "Find Class...");

        searchField.addKeyListener(new KeyAdapter() {

            @Override
            public void keyPressed(KeyEvent e) {
                if (e.isShiftDown()) {
                    if (e.getKeyCode() == KeyEvent.VK_EQUALS || e.getKeyCode() == KeyEvent.VK_PLUS) {
                        e.consume();
                        zoom(1.2);
                    } else if (e.getKeyCode() == KeyEvent.VK_MINUS) {
                        e.consume();
                        zoom(0.8);
                    }
                }
            }

            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();

                if (c == '+' || c == '_') {
                    e.consume();
                }
            }
        });

        JButton searchButton = new JButton("Find");
        searchButton.setBackground(Color.WHITE);

        ActionListener action = e -> {
            String query = searchField.getText().trim();
            if (!query.isEmpty()) {
                if (!searchAndCycle(query)) {
                    parentFrame.showModernDialog("Result", "'" + query + "' Not found.",
                            JOptionPane.INFORMATION_MESSAGE);
                }
                SwingUtilities.invokeLater(() -> searchField.requestFocusInWindow());
            }
        };

        searchField.addActionListener(action);
        searchButton.addActionListener(action);
        panel.add(searchField);
        panel.add(searchButton);
        return panel;
    }

    private Collection<ClassNode> getVisibleNodes() {
        if (!isFocusPanel || centralNode == null)
            return nodes;
        Set<ClassNode> visible = new HashSet<>();
        visible.add(centralNode);
        for (RelationshipEdge e : edges) {
            if (visibleEdgeTypes.contains(e.type)) {
                if (e.from == centralNode)
                    visible.add(e.to);
                if (e.to == centralNode)
                    visible.add(e.from);
            }
        }
        return visible;
    }

    private void openFocusTab(ClassNode targetOriginal) {
        GraphPanel focusPanel = new GraphPanel(parentFrame, true, this.visibleEdgeTypes);
        Map<ClassNode, ClassNode> clonedNodes = new HashMap<>();
        java.util.function.Function<ClassNode, ClassNode> getClone = original -> clonedNodes
                .computeIfAbsent(original, ClassNode::copy);
        focusPanel.centralNode = getClone.apply(targetOriginal);
        List<RelationshipEdge> clonedEdges = new ArrayList<>();

        for (RelationshipEdge e : edges) {
            if (e.from == targetOriginal || e.to == targetOriginal) {
                clonedEdges.add(new RelationshipEdge(getClone.apply(e.from), getClone.apply(e.to), e.type));
            }
        }

        focusPanel.setData(new ArrayList<>(clonedNodes.values()), clonedEdges, false);
        SwingUtilities.invokeLater(focusPanel::fitViewToNodes);
        parentFrame.addClosableTab("Focus: " + targetOriginal.name, focusPanel);
    }

    public void openCodeViewerTab(ClassNode target) {
        JTextArea textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        try (BufferedReader br = new BufferedReader(new FileReader(target.file))) {
            textArea.read(br, null);
        } catch (Exception ex) {
            textArea.setText("Error reading file: " + ex.getMessage());
        }
        parentFrame.addClosableTab(target.name + ".java", new JScrollPane(textArea));
    }

    public boolean searchAndCycle(String query) {
        String normalizedQuery = query.toLowerCase();
        if (!normalizedQuery.equals(lastSearchQuery)) {
            lastSearchQuery = normalizedQuery;
            currentSearchResults.clear();
            for (ClassNode node : getVisibleNodes()) {
                if (node.name.toLowerCase().contains(normalizedQuery))
                    currentSearchResults.add(node);
            }
            currentSearchResults.sort(Comparator.comparing(n -> n.name));
            currentSearchIndex = -1;
        }
        if (currentSearchResults.isEmpty())
            return false;
        currentSearchIndex = (currentSearchIndex + 1) % currentSearchResults.size();
        ClassNode target = currentSearchResults.get(currentSearchIndex);
        selectedNodes.clear();
        selectedNodes.add(target);
        viewTranslateX = (getWidth() / 2.0 / scaleFactor) - target.x;
        viewTranslateY = (getHeight() / 2.0 / scaleFactor) - target.y;
        repaint();
        return true;
    }

    public void fitViewToNodes() {
        Collection<ClassNode> visibleNodes = getVisibleNodes();
        if (visibleNodes.isEmpty()) {
            scaleFactor = 1.0;
            viewTranslateX = 0;
            viewTranslateY = 0;
            repaint();
            return;
        }
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        for (ClassNode n : visibleNodes) {
            int r = n.getModelRadius();
            minX = Math.min(minX, n.x - r);
            maxX = Math.max(maxX, n.x + r);
            minY = Math.min(minY, n.y - r);
            maxY = Math.max(maxY, n.y + r);
        }
        double w = Math.max(100, maxX - minX), h = Math.max(100, maxY - minY);
        double panelW = getWidth() > 0 ? getWidth() : 800, panelH = getHeight() > 0 ? getHeight() : 600;
        scaleFactor = Math.min(panelW / w, panelH / h) * 0.8;
        viewTranslateX = (panelW / (2 * scaleFactor)) - (minX + maxX) / 2.0;
        viewTranslateY = (panelH / (2 * scaleFactor)) - (minY + maxY) / 2.0;
        repaint();
    }

    private void setupKeyBindings() {
        InputMap im = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, InputEvent.SHIFT_DOWN_MASK), "zin");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ADD, 0), "zin");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, InputEvent.SHIFT_DOWN_MASK), "zout");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SUBTRACT, 0), "zout");
        am.put("zin", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                zoom(1.2);
            }
        });
        am.put("zout", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                zoom(0.8);
            }
        });
    }

    public void zoomToPoint(double f, Point mousePoint) {
        double oldScale = scaleFactor;
        scaleFactor *= f;
        double modelCenterX = mousePoint.x / oldScale - viewTranslateX,
                modelCenterY = mousePoint.y / oldScale - viewTranslateY;
        viewTranslateX = mousePoint.x / scaleFactor - modelCenterX;
        viewTranslateY = mousePoint.y / scaleFactor - modelCenterY;
        repaint();
    }

    public void zoom(double f) {
        zoomToPoint(f, new Point(getWidth() / 2, getHeight() / 2));
    }

    private Point viewToModel(Point p) {
        return new Point((int) (p.x / scaleFactor - viewTranslateX), (int) (p.y / scaleFactor - viewTranslateY));
    }

    private Point modelToView(Point p) {
        return new Point((int) ((p.x + viewTranslateX) * scaleFactor),
                (int) ((p.y + viewTranslateY) * scaleFactor));
    }

    public void setVisibleEdgeTypes(Set<String> types) {
        this.visibleEdgeTypes = types;
        if (isImpactMode && !selectedNodes.isEmpty())
            calculateImpact(selectedNodes.iterator().next());
        repaint();
    }

    public void setData(List<ClassNode> n, List<RelationshipEdge> e, boolean fit) {
        nodes = n;
        edges = e;
        selectedNodes.clear();
        dragAnchorNode = null;
        if (fit)
            fitViewToNodes();
        else
            repaint();
    }

    public void setData(List<ClassNode> n, List<RelationshipEdge> e) {
        setData(n, e, true);
    }

    private void drawGrid(Graphics2D g2d) {
        g2d.setColor(CodeVisualizer.GRID_COLOR);
        g2d.setStroke(new BasicStroke(1));
        int gridSize = 50;
        int startX = (int) -viewTranslateX;
        int startY = (int) -viewTranslateY;
        int endX = startX + (int) (getWidth() / scaleFactor);
        int endY = startY + (int) (getHeight() / scaleFactor);
        startX = (startX / gridSize) * gridSize - gridSize;
        startY = (startY / gridSize) * gridSize - gridSize;

        for (int x = startX; x < endX + gridSize; x += gridSize) {
            Point p = modelToView(new Point(x, 0));
            g2d.drawLine(p.x, 0, p.x, getHeight());
        }

        for (int y = startY; y < endY + gridSize; y += gridSize) {
            Point p = modelToView(new Point(0, y));
            g2d.drawLine(0, p.y, getWidth(), p.y);
        }
    }

    private Color getColorForType(String t) {
        return switch (t) {
            case "extends" -> CodeVisualizer.COLOR_EXTENDS;
            case "implements" -> CodeVisualizer.COLOR_IMPLEMENTS;
            case "has-a" -> CodeVisualizer.COLOR_HAS_A;
            case "uses" -> CodeVisualizer.COLOR_USES;
            default -> Color.GRAY;
        };
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHints(Map.of(
                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON,
                RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON,
                RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY));

        drawGrid(g2d);

        FontMetrics fm = g.getFontMetrics();
        Collection<ClassNode> visibleNodes = getVisibleNodes();
        g2d.setStroke(new BasicStroke(Math.max(1.0f, (float) (1.5 * scaleFactor)), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));

        Map<String, List<RelationshipEdge>> groups = new HashMap<>();
        for (RelationshipEdge e : edges) {
            if (!visibleEdgeTypes.contains(e.type))
                continue;
            if (!visibleNodes.contains(e.from) || !visibleNodes.contains(e.to))
                continue;
            String k = e.from.name.compareTo(e.to.name) < 0 ? e.from.name + "-" + e.to.name
                    : e.to.name + "-" + e.from.name;
            groups.computeIfAbsent(k, x -> new ArrayList<>()).add(e);
        }

        for (List<RelationshipEdge> group : groups.values()) {
            group.sort(Comparator.comparingInt(e -> EDGE_IMPORTANCE.getOrDefault(e.type, -1)));
            double offsetAmt = 15.0 * scaleFactor;

            for (int i = 0; i < group.size(); i++) {
                RelationshipEdge e = group.get(i);
                Color baseColor = getColorForType(e.type);
                g2d.setColor(new Color(baseColor.getRed(), baseColor.getGreen(), baseColor.getBlue(), 180));
                Point p1 = modelToView(new Point(e.from.x, e.from.y));
                Point p2 = modelToView(new Point(e.to.x, e.to.y));
                double x1 = p1.x, y1 = p1.y, x2 = p2.x, y2 = p2.y;
                double dx = x2 - x1, dy = y2 - y1;
                double len = Math.sqrt(dx * dx + dy * dy);

                if (group.size() > 1 && len > 0) {
                    double off = (i - (group.size() - 1) / 2.0) * offsetAmt;
                    double nx = -dy / len;
                    double ny = dx / len;
                    x1 += off * nx;
                    y1 += off * ny;
                    x2 += off * nx;
                    y2 += off * ny;
                }

                drawFancyArrow(g2d, (int) x1, (int) y1, (int) x2, (int) y2, e.from, e.to);
            }
        }

        for (ClassNode n : visibleNodes) {
            Point p = modelToView(new Point(n.x, n.y));
            int r = n.getRadius(scaleFactor);
            int d = r * 2;
            Color fillColor = Color.WHITE;
            Color borderColor = new Color(150, 150, 150);

            if (selectedNodes.contains(n)) {
                fillColor = new Color(230, 240, 255);
                borderColor = CodeVisualizer.ACCENT_COLOR;
                Color ac = CodeVisualizer.ACCENT_COLOR;
                g2d.setColor(new Color(ac.getRed(), ac.getGreen(), ac.getBlue(), 50));
                g2d.fillOval(p.x - r - 5, p.y - r - 5, d + 10, d + 10);
            } else if (impactedNodes.contains(n)) {
                borderColor = CodeVisualizer.COLOR_EXTENDS;
                Color ce = CodeVisualizer.COLOR_EXTENDS;
                g2d.setColor(new Color(ce.getRed(), ce.getGreen(), ce.getBlue(), 50));
                g2d.fillOval(p.x - r - 5, p.y - r - 5, d + 10, d + 10);
            } else if (n == hoveredNode) {
                fillColor = new Color(245, 245, 245);
            }

            g2d.setColor(fillColor);
            g2d.fillOval(p.x - r, p.y - r, d, d);
            g2d.setStroke(new BasicStroke(selectedNodes.contains(n) ? 2.5f : 1.5f));
            g2d.setColor(borderColor);
            g2d.drawOval(p.x - r, p.y - r, d, d);

            if (scaleFactor > 0.4) {
                String txt = n.name;
                g2d.setFont(new Font("SansSerif", Font.BOLD, (int) (12 * scaleFactor)));
                FontMetrics nfm = g2d.getFontMetrics();
                int sw = nfm.stringWidth(txt);
                g2d.setColor(CodeVisualizer.TEXT_COLOR);
                g2d.drawString(txt, p.x - sw / 2, p.y + nfm.getAscent() / 2);
            }
        }
    }

    private void drawFancyArrow(Graphics2D g2d, int x1, int y1, int x2, int y2, ClassNode from, ClassNode to) {
        double angle = Math.atan2(y1 - y2, x1 - x2);
        int size = Math.max(5, (int) (8 * scaleFactor));
        int fromRadius = from.getRadius(scaleFactor);
        int toRadius = to.getRadius(scaleFactor);
        double x_tip = x1 - fromRadius * Math.cos(angle);
        double y_tip = y1 - fromRadius * Math.sin(angle);
        double x_start = x2 + toRadius * Math.cos(angle);
        double y_start = y2 + toRadius * Math.sin(angle);
        g2d.drawLine((int) x_start, (int) y_start, (int) x_tip, (int) y_tip);
        AffineTransform tx = g2d.getTransform();
        g2d.translate(x_tip, y_tip);
        g2d.rotate(angle - Math.PI / 2.0);
        Polygon arrowHead = new Polygon();
        arrowHead.addPoint(0, 0);
        arrowHead.addPoint(-size / 2, -size);
        arrowHead.addPoint(size / 2, -size);
        g2d.fill(arrowHead);
        g2d.setTransform(tx);
    }
}
