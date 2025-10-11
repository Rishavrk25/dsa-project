import pygame
from queue import PriorityQueue, Queue
import random

# --- Constants & Setup ---

# Screen dimensions
CONTROL_PANEL_WIDTH = 280
GRID_WIDTH = 960
WIDTH = GRID_WIDTH + CONTROL_PANEL_WIDTH
HEIGHT = 600

# Pygame window setup
pygame.init()
pygame.font.init()
WIN = pygame.display.set_mode((WIDTH, HEIGHT))
pygame.display.set_caption("Pathfinding Algorithm Visualizer")

# Fonts
FONT = pygame.font.SysFont('Segoe UI', 20, bold=True)
SMALL_FONT = pygame.font.SysFont('Segoe UI', 16)

# Modern Dark Theme Colors
COLOR_BG = (28, 28, 28)
COLOR_PANEL_BG = (45, 45, 45)
COLOR_GRID_LINE = (40, 40, 40)
COLOR_START = (22, 160, 133)
COLOR_END = (192, 57, 43)
COLOR_WALL = (127, 140, 141)
COLOR_VISITED = (41, 128, 185)
COLOR_VISITING = (93, 173, 226)
COLOR_PATH = (241, 196, 15)
COLOR_TEXT = (230, 230, 230)
COLOR_BUTTON = (60, 60, 60)
COLOR_BUTTON_HOVER = (80, 80, 80)
COLOR_BUTTON_ACTIVE = (22, 160, 133)
COLOR_BUTTON_SHADOW = (20, 20, 20)

# Grid properties
ROWS = 25
COLS = 40
CELL_SIZE = 24


# --- Node Class ---
class Node:
    """Represents a single node/cell in the grid."""
    def __init__(self, row, col):
        self.row = row
        self.col = col
        self.x = col * CELL_SIZE
        self.y = row * CELL_SIZE
        self.state = 'EMPTY'
        self.parent = None
        
        # only for A* algorithm
        self.g_score = float("inf")
        self.f_score = float("inf")

    def get_pos(self):
        return self.row, self.col

    def reset(self):
        self.state = 'EMPTY'
        self.reset_scores()

    def reset_scores(self):
        self.parent = None
        self.g_score = float("inf")
        self.f_score = float("inf")
        
    def get_color(self):
        """Gets the color based on the node's state."""
        color_map = {
            'START': COLOR_START, 'END': COLOR_END, 'WALL': COLOR_WALL,
            'VISITED': COLOR_VISITED, 'VISITING': COLOR_VISITING, 'PATH': COLOR_PATH,
            'EMPTY': COLOR_BG
        }
        return color_map.get(self.state, COLOR_BG)

    # Draw the node as a rectangle
    def draw(self, win):
        pygame.draw.rect(win, self.get_color(), (self.x, self.y, CELL_SIZE, CELL_SIZE))

# --- UI Helper Functions --- Used for buttons and UI elements in the control panel
def draw_rounded_rect_with_shadow(win, rect, color, shadow_color, border_radius, shadow_offset=3):
    shadow_rect = rect.copy()
    shadow_rect.x += shadow_offset
    shadow_rect.y += shadow_offset
    pygame.draw.rect(win, shadow_color, shadow_rect, border_radius=border_radius)
    pygame.draw.rect(win, color, rect, border_radius=border_radius)

# --- UI Classes ---
class Button:
    """A modern, clickable button for the control panel."""
    def __init__(self, x, y, width, height, text):
        self.rect = pygame.Rect(x, y, width, height)
        self.text = text
        self.is_hovered = False
        self.is_active = False

    def draw(self, win):
        color = COLOR_BUTTON
        if self.is_active:
            color = COLOR_BUTTON_ACTIVE
        elif self.is_hovered:
            color = COLOR_BUTTON_HOVER
        
        draw_rounded_rect_with_shadow(win, self.rect, color, COLOR_BUTTON_SHADOW, 8)

        text_surf = SMALL_FONT.render(self.text, True, COLOR_TEXT)
        text_rect = text_surf.get_rect(center=self.rect.center)
        win.blit(text_surf, text_rect)

    def handle_event(self, event):
        if event.type == pygame.MOUSEMOTION:
            self.is_hovered = self.rect.collidepoint(event.pos)
        if event.type == pygame.MOUSEBUTTONDOWN:
            if self.rect.collidepoint(event.pos):
                return True
        return False

class MessageBox:
    """A custom message box drawn within Pygame."""
    def __init__(self):
        self.is_active = False
        self.title = ""
        self.message = ""
        self.box_rect = pygame.Rect(0, 0, 400, 150)
        self.ok_button = Button(0, 0, 100, 35, "OK")
        
    def show(self, title, message):
        self.title = title
        self.message = message
        self.is_active = True
        self.box_rect.center = (GRID_WIDTH // 2, HEIGHT // 2)
        self.ok_button.rect.center = (self.box_rect.centerx, self.box_rect.bottom - 35)

    def draw(self, win):
        if not self.is_active:
            return
        
        # Overlay to dim the background
        overlay = pygame.Surface((GRID_WIDTH, HEIGHT), pygame.SRCALPHA)
        overlay.fill((0, 0, 0, 180))
        win.blit(overlay, (0, 0))

        # Draw the message box
        draw_rounded_rect_with_shadow(win, self.box_rect, COLOR_PANEL_BG, COLOR_BUTTON_SHADOW, 10)
        pygame.draw.rect(win, COLOR_TEXT, self.box_rect, 1, 10) # Border

        title_surf = FONT.render(self.title, True, COLOR_TEXT)
        win.blit(title_surf, (self.box_rect.x + 20, self.box_rect.y + 15))
        
        message_surf = SMALL_FONT.render(self.message, True, COLOR_TEXT)
        win.blit(message_surf, (self.box_rect.x + 20, self.box_rect.y + 55))
        
        self.ok_button.draw(win)

    def handle_event(self, event):
        if not self.is_active:
            return
        self.ok_button.handle_event(event)
        if event.type == pygame.MOUSEBUTTONDOWN:
            if self.ok_button.rect.collidepoint(event.pos):
                self.is_active = False


# --- Algorithm Implementations ---
def heuristic(p1, p2):
    """Calculates the Manhattan distance heuristic."""
    x1, y1 = p1
    x2, y2 = p2
    return abs(x1 - x2) + abs(y1 - y2)

def get_neighbors(node, grid):
    """Gets valid neighbors (up, down, left, right) for a given node."""
    neighbors = []
    row, col = node.get_pos()
    moves = [(-1, 0), (1, 0), (0, -1), (0, 1)] # Up, Down, Left, Right
    for move_row, move_col in moves:
        check_row, check_col = row + move_row, col + move_col
        if 0 <= check_row < ROWS and 0 <= check_col < COLS and grid[check_row][check_col].state != 'WALL':
            neighbors.append(grid[check_row][check_col])
    return neighbors

def reconstruct_path(end_node, draw_func, delay):
    """Draws the final path by backtracking from the end node."""
    current = end_node
    while current.parent:
        current = current.parent
        if current.state != 'START':
            current.state = 'PATH'
        pygame.time.delay(delay)
        draw_func()

def a_star(draw_func, grid, start, end, delay):
    count = 0
    open_set = PriorityQueue()
    open_set.put((0, count, start))
    open_set_hash = {start}

    start.g_score = 0
    start.f_score = heuristic(start.get_pos(), end.get_pos())

    while not open_set.empty():
        for event in pygame.event.get():
            if event.type == pygame.QUIT:
                pygame.quit()
                return False

        current = open_set.get()[2]
        open_set_hash.remove(current)

        if current == end:
            reconstruct_path(end, draw_func, delay)
            return True

        for neighbor in get_neighbors(current, grid):
            temp_g_score = current.g_score + 1
            if temp_g_score < neighbor.g_score:
                neighbor.parent = current
                neighbor.g_score = temp_g_score
                neighbor.f_score = temp_g_score + heuristic(neighbor.get_pos(), end.get_pos())
                if neighbor not in open_set_hash:
                    count += 1
                    open_set.put((neighbor.f_score, count, neighbor))
                    open_set_hash.add(neighbor)
                    if neighbor.state != 'END':
                         neighbor.state = 'VISITING'

        draw_func()
        pygame.time.delay(delay)

        if current != start:
            current.state = 'VISITED'

    return False

def dijkstra(draw_func, grid, start, end, delay):
    count = 0
    pq = PriorityQueue()
    pq.put((0, count, start))
    visited = {start}
    
    start.g_score = 0

    while not pq.empty():
        for event in pygame.event.get():
            if event.type == pygame.QUIT:
                pygame.quit()
                return False

        current = pq.get()[2]

        if current == end:
            reconstruct_path(end, draw_func, delay)
            return True

        for neighbor in get_neighbors(current, grid):
            new_dist = current.g_score + 1
            if new_dist < neighbor.g_score:
                neighbor.g_score = new_dist
                neighbor.parent = current
                if neighbor not in visited:
                    count += 1
                    pq.put((neighbor.g_score, count, neighbor))
                    visited.add(neighbor)
                    if neighbor.state != 'END':
                        neighbor.state = 'VISITING'
        
        draw_func()
        pygame.time.delay(delay)
        
        if current != start:
            current.state = 'VISITED'
            
    return False

def bfs(draw_func, grid, start, end, delay):
    queue = Queue()
    queue.put(start)
    visited = {start}

    while not queue.empty():
        for event in pygame.event.get():
            if event.type == pygame.QUIT:
                pygame.quit()
                return False

        current = queue.get()

        if current == end:
            reconstruct_path(end, draw_func, delay)
            return True
        
        for neighbor in get_neighbors(current, grid):
            if neighbor not in visited:
                visited.add(neighbor)
                neighbor.parent = current
                queue.put(neighbor)
                if neighbor.state != 'END':
                    neighbor.state = 'VISITING'
        
        draw_func()
        pygame.time.delay(delay)

        if current != start:
            current.state = 'VISITED'

    return False

def dfs(draw_func, grid, start, end, delay):
    stack = [start]
    visited = {start}

    while stack:
        for event in pygame.event.get():
            if event.type == pygame.QUIT:
                pygame.quit()
                return False

        current = stack.pop()
        
        if current != start:
             current.state = 'VISITED'

        if current == end:
            reconstruct_path(end, draw_func, delay)
            return True
        
        neighbors = get_neighbors(current, grid)
        # Reverse to get a more natural exploration path (e.g., up before down)
        neighbors.reverse()
        for neighbor in neighbors:
            if neighbor not in visited:
                visited.add(neighbor)
                neighbor.parent = current
                stack.append(neighbor)
                if neighbor.state != 'END':
                    neighbor.state = 'VISITING'
        
        draw_func()
        pygame.time.delay(delay)

    return False

# --- Grid and Drawing Functions ---
def make_grid():
    """Initializes the grid with Node objects."""
    grid = [[Node(i, j) for j in range(COLS)] for i in range(ROWS)]
    return grid

def draw_grid_lines(win):
    """Draws the lines for the grid."""
    for i in range(ROWS + 1):
        pygame.draw.line(win, COLOR_GRID_LINE, (0, i * CELL_SIZE), (GRID_WIDTH, i * CELL_SIZE))
    for j in range(COLS + 1):
        pygame.draw.line(win, COLOR_GRID_LINE, (j * CELL_SIZE, 0), (j * CELL_SIZE, HEIGHT))

def draw_control_panel(win, buttons):
    """Draws the control panel area and all its elements."""
    panel_x = GRID_WIDTH
    pygame.draw.rect(win, COLOR_PANEL_BG, (panel_x, 0, CONTROL_PANEL_WIDTH, HEIGHT))
    pygame.draw.line(win, COLOR_GRID_LINE, (panel_x, 0), (panel_x, HEIGHT), 2)

    for button_list in buttons.values():
        for button in button_list:
            button.draw(win)

    
    


def draw(win, grid, buttons, message_box):
    """Main drawing function, called every frame."""
    win.fill(COLOR_BG)
    for row in grid:
        for node in row:
            node.draw(win)
    draw_grid_lines(win)
    draw_control_panel(win, buttons)
    
    # Message box must be drawn last to be on top
    message_box.draw(win)

    pygame.display.update()

def get_clicked_pos(pos):
    """Converts mouse pixel coordinates to grid row/col."""
    x, y = pos
    if x > GRID_WIDTH:
        return None, None # Click was on the control panel
    row = y // CELL_SIZE
    col = x // CELL_SIZE
    return row, col

def reset_grid(grid):
    start, end = None, None
    for row in grid:
        for node in row:
            node.reset()
    return start, end

def clear_path(grid):
    for row in grid:
        for node in row:
            if node.state in ['VISITED', 'VISITING', 'PATH']:
                node.state = 'EMPTY'
            node.reset_scores()

def generate_random_walls(grid, start_node, end_node):
    clear_path(grid)
    for row in grid:
        for node in row:
            if node != start_node and node != end_node:
                if random.random() < 0.25: # 25% chance of being a wall
                    node.state = 'WALL'
                else:
                    node.state = 'EMPTY'

# --- Main Application Logic ---
def main():
    grid = make_grid()
    start_node = None
    end_node = None
    running = True
    algorithm_running = False

    # UI State
    current_tool = 'ADD_WALL'
    current_algorithm = 'A*'
    animation_delay = 5 # ms
    message_box = MessageBox()

    # --- Create UI Buttons ---
    panel_x = GRID_WIDTH
    btn_width, btn_height = 120, 30
    btn_x1, btn_x2 = panel_x + 15, panel_x + 145
    
    buttons = {
        "tools": [
            Button(btn_x1, 60, btn_width, btn_height, "Set Start"),
            Button(btn_x2, 60, btn_width, btn_height, "Set End"),
            Button(btn_x1, 100, btn_width, btn_height, "Add Wall"),
            Button(btn_x2, 100, btn_width, btn_height, "Erase"),
        ],
        "algos": [
            Button(btn_x1, 190, btn_width, btn_height, "A*"),
            Button(btn_x2, 190, btn_width, btn_height, "Dijkstra"),
            Button(btn_x1, 230, btn_width, btn_height, "BFS"),
            Button(btn_x2, 230, btn_width, btn_height, "DFS"),
        ],
        "speed": [
            Button(panel_x + 15, 320, 80, 30, "Fast"),
            Button(panel_x + 105, 320, 80, 30, "Medium"),
            Button(panel_x + 195, 320, 80, 30, "Slow"),
        ],
        "actions": [
            Button(btn_x1, 450, 250, 40, "Run Visualization"),
            Button(btn_x1, 500, 120, 30, "Clear Path"),
            Button(btn_x2, 500, 120, 30, "Full Reset"),
            Button(btn_x1, 540, 250, 30, "Generate Random Walls"),
        ]
    }
    
    # Set default active buttons
    buttons['tools'][2].is_active = True # Add Wall
    buttons['algos'][0].is_active = True # A*
    buttons['speed'][0].is_active = True # Fast

    while running:
        draw(WIN, grid, buttons, message_box)

        for event in pygame.event.get():
            if event.type == pygame.QUIT:
                running = False
            
            # If message box is active, it captures all events
            if message_box.is_active:
                message_box.handle_event(event)
                continue

            if algorithm_running:
                continue

            # --- Handle Button Clicks ---
            for group, button_list in buttons.items():
                for button in button_list:
                    if button.handle_event(event):
                        if group in ["tools", "algos", "speed"]:
                            for b in button_list: b.is_active = False
                            button.is_active = True
                            if group == "tools":
                                tool_map = {"Set Start": "SET_START", "Set End": "SET_END", "Add Wall": "ADD_WALL", "Erase": "ERASE"}
                                current_tool = tool_map[button.text]
                            elif group == "algos":
                                current_algorithm = button.text
                            elif group == "speed":
                                speed_map = {"Fast": 5, "Medium": 20, "Slow": 50}
                                animation_delay = speed_map[button.text]

                        elif group == "actions":
                            if button.text == "Run Visualization":
                                if start_node and end_node:
                                    clear_path(grid)
                                    algorithm_running = True
                                    algo_map = {"A*": a_star, "Dijkstra": dijkstra, "BFS": bfs, "DFS": dfs}
                                    found = algo_map[current_algorithm](
                                        lambda: draw(WIN, grid, buttons, message_box), grid, start_node, end_node, animation_delay
                                    )
                                    if not found and not message_box.is_active:
                                        message_box.show("Result", "No path could be found.")
                                    algorithm_running = False
                                else:
                                    message_box.show("Error", "Please set a Start and End node.")
                            
                            elif button.text == "Clear Path":
                                clear_path(grid)
                            
                            elif button.text == "Full Reset":
                                start_node, end_node = reset_grid(grid)

                            elif button.text == "Generate Random Walls":
                                generate_random_walls(grid, start_node, end_node)

            # --- Handle Grid Clicks ---
            if pygame.mouse.get_pressed()[0]: # Left mouse button
                pos = pygame.mouse.get_pos()
                row, col = get_clicked_pos(pos)
                if row is not None:
                    node = grid[row][col]
                    if current_tool == 'SET_START' and node != end_node:
                        if start_node: start_node.reset()
                        start_node = node
                        start_node.state = 'START'
                    elif current_tool == 'SET_END' and node != start_node:
                        if end_node: end_node.reset()
                        end_node = node
                        end_node.state = 'END'
                    elif current_tool == 'ADD_WALL' and node != start_node and node != end_node:
                        node.state = 'WALL'
                    elif current_tool == 'ERASE':
                        if node == start_node: start_node = None
                        if node == end_node: end_node = None
                        node.reset()

    pygame.quit()

if __name__ == "__main__":
    main()
    # This block is a standard Python convention that ensures the main() function is only called when the script is executed directly.