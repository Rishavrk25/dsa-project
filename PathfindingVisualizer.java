import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Queue;
import java.util.Stack;
import java.util.*;

/**
 * A complete Pathfinding Visualizer application in a single Java file.
 * This application demonstrates various pathfinding algorithms on an interactive grid.
 *
 * It includes:
 * 1. A main frame (PathfindingVisualizer) to hold the application.
 * 2. A custom panel (GridPanel) for drawing the grid and handling user interaction.
 * 3. A Node class to represent each cell in the grid.
 * 4. Implementations of A*, Dijkstra's, BFS, and DFS algorithms using SwingWorker for smooth animation.
 * 5. A control panel for selecting algorithms, tools, speed, and actions.
 */
public class PathfindingVisualizer extends JFrame {

    // Main components
    private final GridPanel gridPanel;
    private final JPanel controlPanel;

    // Constants from the report
    private static final int GRID_ROWS = 25;
    private static final int GRID_COLS = 40;
    private static final int CELL_SIZE = 24;
    private static final int CONTROL_PANEL_WIDTH = 280;
    private static final int WINDOW_WIDTH = GRID_COLS * CELL_SIZE + CONTROL_PANEL_WIDTH;
    private static final int WINDOW_HEIGHT = GRID_ROWS * CELL_SIZE;

    // State variables
    private Tool currentTool = Tool.ADD_WALL;
    private volatile int animationDelay = 5; // ms delay
    private SwingWorker<Void, Node> algorithmWorker;


    public PathfindingVisualizer() {
        // --- Main Window Setup ---
        setTitle("Pathfinding Visualizer");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        setResizable(false);

        // --- Grid Panel (Center) ---
        gridPanel = new GridPanel(GRID_ROWS, GRID_COLS, CELL_SIZE);
        add(gridPanel, BorderLayout.CENTER);

        // --- Control Panel (East) ---
        controlPanel = createControlPanel();
        add(controlPanel, BorderLayout.EAST);

        // Finalize window
        pack(); // Sizes the window to fit its components
        setLocationRelativeTo(null); // Center on screen
        setVisible(true);
    }

    /**
     * Creates and configures the control panel with all the UI elements.
     */
    private JPanel createControlPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setPreferredSize(new Dimension(CONTROL_PANEL_WIDTH, WINDOW_HEIGHT));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        // --- Tool Selection ---
        panel.add(createTitledPanel("Tools", createToolButtons()));

        // --- Algorithm Selection ---
        panel.add(createTitledPanel("Algorithm", createAlgorithmDropdown()));
        
        // --- Speed Control ---
        panel.add(createTitledPanel("Animation Speed (ms delay)", createSpeedSlider()));

        panel.add(Box.createRigidArea(new Dimension(0, 15)));

        // --- Action Buttons ---
        panel.add(createRunButton());
        panel.add(Box.createRigidArea(new Dimension(0, 5)));
        panel.add(createClearPathButton());
        panel.add(Box.createRigidArea(new Dimension(0, 5)));
        panel.add(createGenerateWallsButton());
        panel.add(Box.createRigidArea(new Dimension(0, 5)));
        panel.add(createFullResetButton());

        panel.add(Box.createVerticalGlue()); // Pushes components to the top

        return panel;
    }
    
    private JComponent createTitledPanel(String title, JComponent content) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));
        panel.add(content, BorderLayout.CENTER);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, content.getPreferredSize().height + 40));
        return panel;
    }

    private JComponent createToolButtons() {
        JPanel toolPanel = new JPanel();
        toolPanel.setLayout(new BoxLayout(toolPanel, BoxLayout.Y_AXIS));
        ButtonGroup toolGroup = new ButtonGroup();
        
        JRadioButton setStartButton = new JRadioButton("Set Start");
        setStartButton.addActionListener(e -> currentTool = Tool.SET_START);

        JRadioButton setEndButton = new JRadioButton("Set End");
        setEndButton.addActionListener(e -> currentTool = Tool.SET_END);
        
        JRadioButton addWallButton = new JRadioButton("Add Wall", true);
        addWallButton.addActionListener(e -> currentTool = Tool.ADD_WALL);
        
        JRadioButton eraseButton = new JRadioButton("Erase");
        eraseButton.addActionListener(e -> currentTool = Tool.ERASE);

        toolGroup.add(setStartButton);
        toolGroup.add(setEndButton);
        toolGroup.add(addWallButton);
        toolGroup.add(eraseButton);
        
        toolPanel.add(setStartButton);
        toolPanel.add(setEndButton);
        toolPanel.add(addWallButton);
        toolPanel.add(eraseButton);
        
        return toolPanel;
    }

    private JComponent createAlgorithmDropdown() {
        String[] algorithms = {"A* Search", "Dijkstra", "Breadth-First Search (BFS)", "Depth-First Search (DFS)"};
        JComboBox<String> algoDropdown = new JComboBox<>(algorithms);
        algoDropdown.setAlignmentX(Component.CENTER_ALIGNMENT);
        return algoDropdown;
    }

    private JComponent createSpeedSlider() {
        JSlider speedSlider = new JSlider(0, 100, animationDelay);
        speedSlider.setMajorTickSpacing(25);
        speedSlider.setPaintTicks(true);
        speedSlider.setPaintLabels(true);
        speedSlider.setInverted(true); // Higher value means slower animation
        speedSlider.addChangeListener(e -> animationDelay = speedSlider.getValue());
        return speedSlider;
    }

    private JButton createRunButton() {
        JButton runButton = new JButton("Run Visualization");
        runButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        runButton.addActionListener(e -> {
            JComboBox<String> cb = (JComboBox<String>) ((JPanel) controlPanel.getComponent(1)).getComponent(0);
            String selectedAlgorithm = (String) cb.getSelectedItem();
            runAlgorithm(selectedAlgorithm);
        });
        return runButton;
    }

    private JButton createClearPathButton() {
        JButton clearPathButton = new JButton("Clear Path & Visited");
        clearPathButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        clearPathButton.addActionListener(e -> gridPanel.clearPath());
        return clearPathButton;
    }

    private JButton createGenerateWallsButton() {
         JButton generateWallsButton = new JButton("Generate Random Walls");
        generateWallsButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        generateWallsButton.addActionListener(e -> gridPanel.generateRandomWalls());
        return generateWallsButton;
    }

    private JButton createFullResetButton() {
        JButton fullResetButton = new JButton("Full Reset");
        fullResetButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        fullResetButton.addActionListener(e -> gridPanel.resetGrid());
        return fullResetButton;
    }

    /**
     * Executes the selected pathfinding algorithm in the background.
     */
    private void runAlgorithm(String algorithmName) {
        if (algorithmWorker != null && !algorithmWorker.isDone()) {
            algorithmWorker.cancel(true); // Cancel previous run if it's still going
        }
        
        gridPanel.clearPath(); // Clear previous path before running

        algorithmWorker = new SwingWorker<Void, Node>() {
            @Override
            protected Void doInBackground() throws Exception {
                // Get start and end nodes, return if they don't exist
                Node startNode = gridPanel.getStartNode();
                Node endNode = gridPanel.getEndNode();
                if (startNode == null || endNode == null) {
                    JOptionPane.showMessageDialog(PathfindingVisualizer.this,
                     "Please set a Start and End node.", "Error", JOptionPane.ERROR_MESSAGE);
                    return null;
                }

                List<Node> path = null;
                switch (algorithmName) {
                    case "A* Search":
                        path = aStarSearch(startNode, endNode);
                        break;
                    case "Dijkstra":
                        path = dijkstra(startNode, endNode);
                        break;
                    case "Breadth-First Search (BFS)":
                        path = bfs(startNode, endNode);
                        break;
                    case "Depth-First Search (DFS)":
                        path = dfs(startNode, endNode);
                        break;
                }

                if (path != null) {
                    drawFinalPath(path);
                } else {
                     JOptionPane.showMessageDialog(PathfindingVisualizer.this,
                     "No path found.", "Result", JOptionPane.INFORMATION_MESSAGE);
                }
                return null;
            }

            @Override
            protected void process(List<Node> chunks) {
                // This method runs on the Event Dispatch Thread (EDT)
                // We update the node state and repaint the grid for animation
                for (Node node : chunks) {
                    gridPanel.repaintNode(node.row, node.col);
                }
            }
            
            // --- Algorithm Implementations ---

            private List<Node> aStarSearch(Node start, Node end) throws InterruptedException {
                PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingDouble(n -> n.fScore));
                Set<Node> closedSet = new HashSet<>();

                start.gScore = 0;
                start.hScore = getHeuristic(start, end);
                start.fScore = start.gScore + start.hScore;
                openSet.add(start);

                while (!openSet.isEmpty()) {
                    Node current = openSet.poll();

                    if (current.equals(end)) {
                        return reconstructPath(current);
                    }

                    closedSet.add(current);
                    if (current.state != NodeState.START) {
                        current.state = NodeState.VISITED;
                        publish(current); // For animation
                        Thread.sleep(animationDelay);
                    }

                    for (Node neighbor : gridPanel.getNeighbors(current)) {
                        if (closedSet.contains(neighbor) || neighbor.state == NodeState.WALL) {
                            continue;
                        }

                        double tentativeGScore = current.gScore + 1; // All edges have weight 1

                        if (tentativeGScore < neighbor.gScore) {
                            neighbor.parent = current;
                            neighbor.gScore = tentativeGScore;
                            neighbor.hScore = getHeuristic(neighbor, end);
                            neighbor.fScore = neighbor.gScore + neighbor.hScore;

                            if (!openSet.contains(neighbor)) {
                                openSet.add(neighbor);
                                if(neighbor.state != NodeState.END) {
                                  neighbor.state = NodeState.VISITING;
                                  publish(neighbor); // For animation
                                }
                            }
                        }
                    }
                }
                return null; // No path found
            }

            private List<Node> dijkstra(Node start, Node end) throws InterruptedException {
                PriorityQueue<Node> pq = new PriorityQueue<>(Comparator.comparingDouble(n -> n.gScore));
                Set<Node> visited = new HashSet<>();
                
                start.gScore = 0;
                pq.add(start);

                while(!pq.isEmpty()){
                    Node current = pq.poll();

                    if(visited.contains(current)) continue;

                    visited.add(current);
                    if(current.state != NodeState.START){
                        current.state = NodeState.VISITED;
                        publish(current);
                        Thread.sleep(animationDelay);
                    }

                    if(current.equals(end)) {
                        return reconstructPath(current);
                    }
                    
                    for(Node neighbor : gridPanel.getNeighbors(current)){
                        if(!visited.contains(neighbor) && neighbor.state != NodeState.WALL){
                            double newDist = current.gScore + 1;
                            if(newDist < neighbor.gScore){
                                neighbor.gScore = newDist;
                                neighbor.parent = current;
                                pq.add(neighbor);
                                if(neighbor.state != NodeState.END){
                                    neighbor.state = NodeState.VISITING;
                                    publish(neighbor);
                                }
                            }
                        }
                    }
                }
                return null;
            }

            private List<Node> bfs(Node start, Node end) throws InterruptedException {
                Queue<Node> queue = new LinkedList<>();
                Set<Node> visited = new HashSet<>();

                queue.add(start);
                visited.add(start);
                
                while(!queue.isEmpty()){
                    Node current = queue.poll();

                    if(current.equals(end)){
                        return reconstructPath(current);
                    }

                    if(current.state != NodeState.START){
                        current.state = NodeState.VISITED;
                        publish(current);
                        Thread.sleep(animationDelay);
                    }

                    for(Node neighbor : gridPanel.getNeighbors(current)){
                        if(!visited.contains(neighbor) && neighbor.state != NodeState.WALL){
                            visited.add(neighbor);
                            neighbor.parent = current;
                            queue.add(neighbor);
                             if(neighbor.state != NodeState.END){
                                neighbor.state = NodeState.VISITING;
                                publish(neighbor);
                            }
                        }
                    }
                }
                return null;
            }
            
            private List<Node> dfs(Node start, Node end) throws InterruptedException {
                Stack<Node> stack = new Stack<>();
                Set<Node> visited = new HashSet<>();

                stack.push(start);
                
                while(!stack.isEmpty()){
                    Node current = stack.pop();

                    if(visited.contains(current)) continue;

                    visited.add(current);

                    if(current.equals(end)){
                        return reconstructPath(current);
                    }
                    
                    if(current.state != NodeState.START){
                        current.state = NodeState.VISITED;
                        publish(current);
                        Thread.sleep(animationDelay);
                    }

                    List<Node> neighbors = gridPanel.getNeighbors(current);
                    // We reverse to explore in a more intuitive order (e.g., up, left, down, right)
                    Collections.reverse(neighbors); 

                    for(Node neighbor : neighbors){
                        if(!visited.contains(neighbor) && neighbor.state != NodeState.WALL){
                           neighbor.parent = current;
                           stack.push(neighbor);
                           if(neighbor.state != NodeState.END){
                                neighbor.state = NodeState.VISITING;
                                publish(neighbor);
                            }
                        }
                    }
                }
                return null;
            }
            
            private double getHeuristic(Node a, Node b) {
                // Manhattan distance
                return Math.abs(a.row - b.row) + Math.abs(a.col - b.col);
            }

            private List<Node> reconstructPath(Node endNode) {
                List<Node> path = new ArrayList<>();
                Node current = endNode;
                while (current != null) {
                    path.add(current);
                    current = current.parent;
                }
                Collections.reverse(path);
                return path;
            }

             private void drawFinalPath(List<Node> path) throws InterruptedException {
                for (Node node : path) {
                    if (node.state != NodeState.START && node.state != NodeState.END) {
                        node.state = NodeState.PATH;
                        publish(node);
                        Thread.sleep(animationDelay + 20); // Slower animation for the path
                    }
                }
            }

        };

        algorithmWorker.execute();
    }


    /**
     * Enum for the different tools the user can select.
     */
    private enum Tool {
        SET_START, SET_END, ADD_WALL, ERASE
    }


    /**
     * Inner class representing a single node/cell in the grid.
     */
    private static class Node {
        NodeState state;
        final int row;
        final int col;

        // Pathfinding properties
        Node parent;
        double gScore; // Cost from start to this node
        double hScore; // Heuristic cost from this node to end
        double fScore; // gScore + hScore

        Node(int row, int col) {
            this.row = row;
            this.col = col;
            reset();
        }

        void reset() {
            this.state = NodeState.EMPTY;
            resetScores();
        }
        
        void resetScores() {
            this.parent = null;
            this.gScore = Double.POSITIVE_INFINITY;
            this.hScore = 0;
            this.fScore = Double.POSITIVE_INFINITY;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Node node = (Node) o;
            return row == node.row && col == node.col;
        }

        @Override
        public int hashCode() {
            return Objects.hash(row, col);
        }
    }


    /**
     * Enum for the state of a node.
     */
    private enum NodeState {
        EMPTY, START, END, WALL, VISITED, VISITING, PATH
    }
    
    /**
     * Class for color constants, based on the report.
     */
    private static class Colors {
        static final Color COLOR_BG = Color.WHITE;
        static final Color COLOR_GRID_LINE = new Color(224, 224, 224); // Light Grey
        static final Color COLOR_START = new Color(46, 204, 113);    // Emerald Green
        static final Color COLOR_END = new Color(231, 76, 60);       // Alizarin Red
        static final Color COLOR_WALL = new Color(52, 73, 94);       // Wet Asphalt
        static final Color COLOR_VISITED = new Color(52, 152, 219);  // Peter River Blue
        static final Color COLOR_VISITING = new Color(133, 193, 233); // Lighter Blue
        static final Color COLOR_PATH = new Color(241, 196, 15);     // Sunflower Yellow

        static Color getColor(NodeState state) {
            switch (state) {
                case START: return COLOR_START;
                case END: return COLOR_END;
                case WALL: return COLOR_WALL;
                case VISITED: return COLOR_VISITED;
                case VISITING: return COLOR_VISITING;
                case PATH: return COLOR_PATH;
                case EMPTY:
                default:
                    return COLOR_BG;
            }
        }
    }


    /**
     * Custom JPanel for rendering the grid and handling mouse input.
     */
    private class GridPanel extends JPanel {
        private final Node[][] grid;
        private final int rows;
        private final int cols;
        private final int cellSize;

        private Node startNode;
        private Node endNode;


        GridPanel(int rows, int cols, int cellSize) {
            this.rows = rows;
            this.cols = cols;
            this.cellSize = cellSize;
            this.grid = new Node[rows][cols];

            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    grid[r][c] = new Node(r, c);
                }
            }

            setPreferredSize(new Dimension(cols * cellSize, rows * cellSize));
            setBackground(Colors.COLOR_BG);
            
            // Add mouse listeners for user interaction
            MouseHandler mouseHandler = new MouseHandler();
            addMouseListener(mouseHandler);
            addMouseMotionListener(mouseHandler);
        }

        public Node getStartNode() { return startNode; }
        public Node getEndNode() { return endNode; }

        public void repaintNode(int row, int col) {
            repaint(col * cellSize, row * cellSize, cellSize, cellSize);
        }
        
        public void resetGrid() {
            startNode = null;
            endNode = null;
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    grid[r][c].reset();
                }
            }
            repaint();
        }

        public void clearPath() {
             for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    if (grid[r][c].state == NodeState.VISITED || 
                        grid[r][c].state == NodeState.VISITING || 
                        grid[r][c].state == NodeState.PATH) {
                        grid[r][c].state = NodeState.EMPTY;
                    }
                    grid[r][c].resetScores();
                }
            }
            repaint();
        }
        
        public void generateRandomWalls(){
            resetGrid();
            Random rand = new Random();
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                   if (rand.nextDouble() < 0.25) { // 25% chance of being a wall
                       grid[r][c].state = NodeState.WALL;
                   }
                }
            }
            repaint();
        }
        
        public List<Node> getNeighbors(Node node) {
            List<Node> neighbors = new ArrayList<>();
            int[] dr = {-1, 1, 0, 0}; // delta row
            int[] dc = {0, 0, 1, -1}; // delta col

            for (int i = 0; i < 4; i++) {
                int newRow = node.row + dr[i];
                int newCol = node.col + dc[i];

                if (newRow >= 0 && newRow < rows && newCol >= 0 && newCol < cols) {
                    neighbors.add(grid[newRow][newCol]);
                }
            }
            return neighbors;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    // Draw node fill
                    g.setColor(Colors.getColor(grid[r][c].state));
                    g.fillRect(c * cellSize, r * cellSize, cellSize, cellSize);

                    // Draw grid lines
                    g.setColor(Colors.COLOR_GRID_LINE);
                    g.drawRect(c * cellSize, r * cellSize, cellSize, cellSize);
                }
            }
        }

        private class MouseHandler extends MouseAdapter {
            @Override
            public void mousePressed(MouseEvent e) {
                handleMouseEvent(e);
            }
            
            @Override
            public void mouseDragged(MouseEvent e) {
                handleMouseEvent(e);
            }
            
            private void handleMouseEvent(MouseEvent e){
                int col = e.getX() / cellSize;
                int row = e.getY() / cellSize;

                if (row >= 0 && row < rows && col >= 0 && col < cols) {
                    Node selectedNode = grid[row][col];
                    
                    switch (currentTool) {
                        case SET_START:
                            if(startNode != null) startNode.state = NodeState.EMPTY;
                            startNode = selectedNode;
                            startNode.state = NodeState.START;
                            break;
                        case SET_END:
                            if(endNode != null) endNode.state = NodeState.EMPTY;
                            endNode = selectedNode;
                            endNode.state = NodeState.END;
                            break;
                        case ADD_WALL:
                            if (selectedNode.state == NodeState.EMPTY) {
                                selectedNode.state = NodeState.WALL;
                            }
                            break;
                        case ERASE:
                            if (selectedNode == startNode) startNode = null;
                            if (selectedNode == endNode) endNode = null;
                            selectedNode.state = NodeState.EMPTY;
                            break;
                    }
                    repaint();
                }
            }
        }
    }


    /**
     * Main method to run the application.
     */
    public static void main(String[] args) {
        // Run the GUI construction on the Event Dispatch Thread
        SwingUtilities.invokeLater(PathfindingVisualizer::new);
    }
}
