package visualizer;

import visualizer.model.ClassNode;
import visualizer.model.RelationshipEdge;
import visualizer.parser.CodeParser;
import visualizer.ui.GraphPanel;
import visualizer.ui.RepeatableMenuItem;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

/**
 * Main class for Java Code Visualizer.
 * Visualizes class diagrams and analyzes relationships between classes.
 */
public class CodeVisualizer extends JFrame {

    // --- Design Color Palette ---
    public static final Color TEXT_COLOR = new Color(40, 44, 52);
    public static final Color ACCENT_COLOR = new Color(0, 122, 255); // Blue button color
    public static final Color BORDER_COLOR = new Color(200, 200, 200);
    public static final Color GRID_COLOR = new Color(230, 230, 230);
    public static final Color DIALOG_BG_COLOR = new Color(245, 247, 250); // Dialog background color

    public static final Color COLOR_EXTENDS = new Color(220, 53, 69);
    public static final Color COLOR_IMPLEMENTS = new Color(40, 167, 69);
    public static final Color COLOR_HAS_A = new Color(255, 193, 7);
    public static final Color COLOR_USES = new Color(23, 162, 184);

    private JTree fileTree;
    private JTabbedPane centerTabbedPane;
    private GraphPanel mainGraphPanel;
    private DefaultMutableTreeNode treeRoot;
    private JCheckBox checkExtends, checkImplements, checkHasA, checkUses, checkImpactMode;
    private Map<String, ClassNode> nodeMap = new HashMap<>();

    public CodeVisualizer() {
        try {
            boolean isMac = System.getProperty("os.name").toLowerCase().contains("mac");
            if (isMac) {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } else {
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());
                        UIManager.put("control", new Color(240, 240, 240));
                        UIManager.put("nimbusBase", new Color(51, 98, 140));
                        UIManager.put("nimbusBlueGrey", new Color(180, 190, 200));
                        UIManager.put("nimbusFocus", ACCENT_COLOR);
                        UIManager.put("nimbusSelectionBackground", ACCENT_COLOR);
                        break;
                    }
                }
            }
        } catch (Exception ignored) {
        }

        setTitle("Java Code Visualizer Pro");
        setSize(1400, 900);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        setJMenuBar(createMenuBar());

        JPanel leftPanel = new JPanel(new BorderLayout());
        treeRoot = new DefaultMutableTreeNode("Project Root");
        fileTree = new JTree(treeRoot);
        addTreeClickListener();

        JScrollPane treeView = new JScrollPane(fileTree);
        treeView.setBorder(new javax.swing.border.TitledBorder("Project Explorer"));

        leftPanel.add(treeView, BorderLayout.CENTER);
        leftPanel.add(createFilterPanel(), BorderLayout.SOUTH);

        centerTabbedPane = new JTabbedPane();
        centerTabbedPane.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);

        mainGraphPanel = new GraphPanel(this, false, createDefaultFilterSet());
        centerTabbedPane.addTab("Main Graph", mainGraphPanel);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, centerTabbedPane);
        splitPane.setDividerLocation(300);
        add(splitPane, BorderLayout.CENTER);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CodeVisualizer().setVisible(true));
    }

    public void showModernDialog(String title, String message, int type) {
        JDialog dialog = new JDialog(this, title, true);
        dialog.setUndecorated(true);
        dialog.setLayout(new BorderLayout());

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBackground(DIALOG_BG_COLOR);
        mainPanel.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1), new EmptyBorder(30, 40, 30, 40)));
        mainPanel.setPreferredSize(new Dimension(400, 220));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 22));
        titleLabel.setForeground(TEXT_COLOR);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(titleLabel);
        mainPanel.add(Box.createVerticalStrut(25));

        String htmlMessage = "<html><div style='text-align: center; width: 250px;'>" + message.replace("\n", "<br>")
                + "</div></html>";
        JLabel msgLabel = new JLabel(htmlMessage);
        msgLabel.setFont(new Font("SansSerif", Font.PLAIN, 15));
        msgLabel.setForeground(new Color(80, 80, 80));
        msgLabel.setHorizontalAlignment(SwingConstants.CENTER);
        msgLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(msgLabel);
        mainPanel.add(Box.createVerticalGlue());

        JButton okButton = new JButton("OK") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isPressed())
                    g2d.setColor(ACCENT_COLOR.darker());
                else if (getModel().isRollover())
                    g2d.setColor(ACCENT_COLOR.brighter());
                else
                    g2d.setColor(ACCENT_COLOR);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                super.paintComponent(g);
            }
        };
        okButton.setForeground(Color.WHITE);
        okButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        okButton.setFocusPainted(false);
        okButton.setBorderPainted(false);
        okButton.setContentAreaFilled(false);
        okButton.setPreferredSize(new Dimension(90, 36));
        okButton.setMaximumSize(new Dimension(90, 36));
        okButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        okButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        okButton.addActionListener(e -> dialog.dispose());
        mainPanel.add(okButton);

        dialog.add(mainPanel);
        dialog.pack();
        dialog.setLocationRelativeTo(this);

        dialog.getRootPane().setDefaultButton(okButton);

        dialog.setVisible(true);
    }

    public void addClosableTab(String title, JComponent component) {
        for (int i = 0; i < centerTabbedPane.getTabCount(); i++) {
            if (centerTabbedPane.getTitleAt(i).equals(title)) {
                centerTabbedPane.setSelectedIndex(i);
                return;
            }
        }
        centerTabbedPane.addTab(title, component);
        int index = centerTabbedPane.indexOfComponent(component);

        JPanel pnlTab = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnlTab.setOpaque(false);
        JLabel lblTitle = new JLabel(title);

        JButton btnClose = new JButton("x");
        btnClose.setPreferredSize(new Dimension(16, 16));
        btnClose.setBorder(BorderFactory.createEmptyBorder());
        btnClose.setFocusable(false);
        btnClose.setContentAreaFilled(false);

        btnClose.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                btnClose.setForeground(Color.RED);
            }

            public void mouseExited(MouseEvent e) {
                btnClose.setForeground(UIManager.getColor("Label.foreground"));
            }
        });
        btnClose.addActionListener(e -> centerTabbedPane.remove(component));

        pnlTab.add(lblTitle);
        pnlTab.add(Box.createHorizontalStrut(5));
        pnlTab.add(btnClose);
        centerTabbedPane.setTabComponentAt(index, pnlTab);
        centerTabbedPane.setSelectedIndex(index);
    }

    private void saveCurrentGraphAsImage() {
        if (nodeMap.isEmpty()) {
            showModernDialog("Warning", "No project loaded.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Component selectedComponent = centerTabbedPane.getSelectedComponent();
        if (!(selectedComponent instanceof GraphPanel)) {
            showModernDialog("Warning", "Select a graph tab first.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        GraphPanel panelToSave = (GraphPanel) selectedComponent;

        FileDialog fd = new FileDialog(this, "Save as PNG", FileDialog.SAVE);
        fd.setFile("class_diagram.png");
        fd.setVisible(true);

        if (fd.getDirectory() != null && fd.getFile() != null) {
            File file = new File(fd.getDirectory(), fd.getFile());
            if (!file.getName().toLowerCase().endsWith(".png")) {
                file = new File(file.getParentFile(), file.getName() + ".png");
            }
            try {
                BufferedImage image = new BufferedImage(panelToSave.getWidth(), panelToSave.getHeight(),
                        BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2d = image.createGraphics();
                g2d.setColor(Color.WHITE);
                g2d.fillRect(0, 0, image.getWidth(), image.getHeight());
                panelToSave.paint(g2d);
                g2d.dispose();
                ImageIO.write(image, "png", file);
                showModernDialog("Success", "Saved successfully.", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                showModernDialog("Error", "Failed to save: " + ex.getMessage(), JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void addTreeClickListener() {
        fileTree.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    TreePath path = fileTree.getPathForLocation(e.getX(), e.getY());
                    if (path == null)
                        return;
                    DefaultMutableTreeNode node = (DefaultMutableTreeNode) path.getLastPathComponent();
                    if (node.isLeaf() && node.getUserObject() instanceof String) {
                        String fileName = (String) node.getUserObject();
                        if (fileName.endsWith(".java")) {
                            ClassNode classNode = nodeMap.get(fileName.replace(".java", ""));
                            if (classNode != null && classNode.file != null) {
                                mainGraphPanel.openCodeViewerTab(classNode);
                            }
                        }
                    }
                }
            }
        });
    }

    private JPanel createFilterPanel() {
        JPanel panel = new JPanel(new GridLayout(0, 1));
        panel.setBorder(new javax.swing.border.TitledBorder("Filters & Tools"));

        checkExtends = new JCheckBox("extends", true);
        checkImplements = new JCheckBox("implements", true);
        checkHasA = new JCheckBox("has-a", true);
        checkUses = new JCheckBox("uses", true);

        checkExtends.setForeground(COLOR_EXTENDS);
        checkImplements.setForeground(COLOR_IMPLEMENTS);
        checkHasA.setForeground(COLOR_HAS_A);
        checkUses.setForeground(COLOR_USES);

        Font boldFont = checkExtends.getFont().deriveFont(Font.BOLD);
        checkExtends.setFont(boldFont);
        checkImplements.setFont(boldFont);
        checkHasA.setFont(boldFont);
        checkUses.setFont(boldFont);

        ActionListener filterListener = e -> updateFilters();
        checkExtends.addActionListener(filterListener);
        checkImplements.addActionListener(filterListener);
        checkHasA.addActionListener(filterListener);
        checkUses.addActionListener(filterListener);

        panel.add(checkExtends);
        panel.add(checkImplements);
        panel.add(checkHasA);
        panel.add(checkUses);

        panel.add(new JSeparator());
        checkImpactMode = new JCheckBox("Impact Analysis");
        checkImpactMode.setToolTipText("Highlights upstream dependencies in red.");
        checkImpactMode.addActionListener(e -> {
            for (int i = 0; i < centerTabbedPane.getTabCount(); i++) {
                Component comp = centerTabbedPane.getComponentAt(i);
                if (comp instanceof GraphPanel) {
                    ((GraphPanel) comp).setImpactMode(checkImpactMode.isSelected());
                }
            }
        });
        panel.add(checkImpactMode);

        return panel;
    }

    private void updateFilters() {
        Set<String> filters = createDefaultFilterSet();
        for (int i = 0; i < centerTabbedPane.getTabCount(); i++) {
            Component comp = centerTabbedPane.getComponentAt(i);
            if (comp instanceof GraphPanel) {
                ((GraphPanel) comp).setVisibleEdgeTypes(filters);
            }
        }
    }

    private Set<String> createDefaultFilterSet() {
        Set<String> types = new HashSet<>();
        if (checkExtends.isSelected())
            types.add("extends");
        if (checkImplements.isSelected())
            types.add("implements");
        if (checkHasA.isSelected())
            types.add("has-a");
        if (checkUses.isSelected())
            types.add("uses");
        return types;
    }

    private JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu fileMenu = new JMenu("File");
        JMenuItem openItem = new JMenuItem("Open Project...");
        JMenuItem saveImageItem = new JMenuItem("Save as PNG...");
        JMenuItem clearItem = new JMenuItem("Clear Project");

        openItem.addActionListener(e -> openProject());
        saveImageItem.addActionListener(e -> saveCurrentGraphAsImage());
        clearItem.addActionListener(e -> clearProject());

        fileMenu.add(openItem);
        fileMenu.add(saveImageItem);
        fileMenu.addSeparator();
        fileMenu.add(clearItem);
        menuBar.add(fileMenu);

        JMenu viewMenu = new JMenu("View");
        JMenuItem zoomInItem = new RepeatableMenuItem("Zoom In (+)");
        JMenuItem zoomOutItem = new RepeatableMenuItem("Zoom Out (-)");
        JMenuItem zoomResetItem = new RepeatableMenuItem("Reset View");

        ActionListener zoomAction = e -> {
            Component comp = centerTabbedPane.getSelectedComponent();
            if (comp instanceof GraphPanel) {
                GraphPanel gp = (GraphPanel) comp;
                if (e.getSource() == zoomInItem)
                    gp.zoom(1.2);
                else if (e.getSource() == zoomOutItem)
                    gp.zoom(0.8);
                else if (e.getSource() == zoomResetItem)
                    gp.fitViewToNodes();
            }
        };
        zoomInItem.addActionListener(zoomAction);
        zoomOutItem.addActionListener(zoomAction);
        zoomResetItem.addActionListener(zoomAction);

        viewMenu.add(zoomInItem);
        viewMenu.add(zoomOutItem);
        viewMenu.add(zoomResetItem);
        menuBar.add(viewMenu);
        return menuBar;
    }

    private void clearProject() {
        treeRoot = new DefaultMutableTreeNode("Project Root");
        fileTree.setModel(new DefaultTreeModel(treeRoot));
        centerTabbedPane.removeAll();
        mainGraphPanel = new GraphPanel(this, false, createDefaultFilterSet());
        centerTabbedPane.addTab("Main Graph", mainGraphPanel);
        nodeMap.clear();
        if (checkExtends != null) {
            checkExtends.setSelected(true);
            checkImplements.setSelected(true);
            checkHasA.setSelected(true);
            checkUses.setSelected(true);
            checkImpactMode.setSelected(false);
        }
    }

    private void openProject() {
        File selectedFolder = null;
        boolean isMac = System.getProperty("os.name").toLowerCase().contains("mac");

        if (isMac) {
            System.setProperty("apple.awt.fileDialogForDirectories", "true");
            FileDialog fd = new FileDialog(this, "Open Project", FileDialog.LOAD);
            fd.setVisible(true);
            System.setProperty("apple.awt.fileDialogForDirectories", "false");
            if (fd.getDirectory() != null && fd.getFile() != null) {
                selectedFolder = new File(fd.getDirectory(), fd.getFile());
            }
        } else {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                selectedFolder = chooser.getSelectedFile();
            }
        }

        if (selectedFolder != null) {
            try {
                CodeParser parser = new CodeParser();
                int w = Math.max(800, mainGraphPanel.getWidth());
                int h = Math.max(600, mainGraphPanel.getHeight());
                CodeParser.ParseResult parseResult = parser.parseDirectory(selectedFolder, w, h);
                if (parseResult.nodes.isEmpty()) {
                    showModernDialog("Warning", "No Java files found.", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                clearProject();
                treeRoot = createTreeNodes(selectedFolder);
                fileTree.setModel(new DefaultTreeModel(treeRoot));
                this.nodeMap = parseResult.nodeMap;
                mainGraphPanel.setData(parseResult.nodes, parseResult.edges);
                SwingUtilities.invokeLater(() -> {
                    mainGraphPanel.revalidate();
                    mainGraphPanel.fitViewToNodes();
                    mainGraphPanel.repaint();
                });
            } catch (Exception ex) {
                showModernDialog("Error", "Analysis Failed:\n" + ex.getMessage(), JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private DefaultMutableTreeNode createTreeNodes(File dir) {
        DefaultMutableTreeNode node = new DefaultMutableTreeNode(dir.getName());
        File[] files = dir.listFiles();
        if (files == null)
            return node;
        Arrays.sort(files, (f1, f2) -> {
            if (f1.isDirectory() && !f2.isDirectory())
                return -1;
            if (!f1.isDirectory() && f2.isDirectory())
                return 1;
            return f1.getName().compareToIgnoreCase(f2.getName());
        });
        for (File file : files) {
            if (file.isDirectory()) {
                node.add(createTreeNodes(file));
            } else if (file.getName().endsWith(".java")) {
                node.add(new DefaultMutableTreeNode(file.getName()));
            }
        }
        return node;
    }
}
