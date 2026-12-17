# AuraLib — Library Book Management System

A **100% pure Java** (Swing + Java2D, zero external dependencies) Library Book Management System featuring a modern **glassmorphism UI**, rounded corners, animated ambient gradient orbs, specular glass highlights, and smooth hover/toast animations.

## Features

- **Glassmorphism & Modern Effects (Pure Java2D)**
  - Frameless window with rounded corners, draggable title bar, and custom minimize/maximize/close controls.
  - Animated gradient mesh backdrop with softly drifting radial-gradient glowing orbs (`AnimatedBackdropPanel`).
  - Frosted translucent `GlassPanel` cards with specular top sheen, gradient glass borders, and soft multi-layered shadows.
  - Smoothly animated `GlassButton`, `GlassTextField` with focus glow, `GlassComboBox`, custom rounded `GlassScrollBarUI`, resolution-independent `VectorIcon`s, and animated `ToastNotification`s.
- **Dashboard Overview**
  - KPI stat cards (Catalog Titles, Available Now, Active Loans, Overdue).
  - Custom Java2D horizontal rounded bar chart for category distribution.
  - Live active & overdue loans feed.
- **Book Catalog**
  - Instant search across title, author, ISBN, ID, and category.
  - Filter by category and availability status.
  - Add, edit, delete, and quick-issue books with status pill badges (`Available`, `Low Stock`, `Out of Stock`).
- **Circulation Desk**
  - Issue available books to borrowers with custom loan duration.
  - Track due dates, overdue day counts, and process one-click returns.
- **Local Persistence**
  - Automatically saves catalog and loan records under `data/books.db` and `data/loans.db` (pre-seeded with sample books on first run; loans start empty until real issues are logged).

## Requirements

- **Java Development Kit (JDK) 8 or higher** (`javac` and `java` available on `PATH`).

## How to Run

### Windows (One-Click)
Run `run.bat` from the project root:
```bat
run.bat
```

### Manual (Any OS)
```bash
mkdir out
javac -encoding UTF-8 -d out src/com/library/*.java src/com/library/model/*.java src/com/library/service/*.java src/com/library/ui/*.java src/com/library/ui/theme/*.java src/com/library/ui/components/*.java src/com/library/ui/panels/*.java src/com/library/ui/dialogs/*.java
java -cp out com.library.Main
```
