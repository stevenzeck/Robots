import becker.robots.*

class MowerBot(
    aCity: City,
    street: Int,
    avenue: Int,
    direction: Direction,
    numThings: Int
) : Robot(aCity, street, avenue, direction, numThings) {

    // Hardcoded dimensions based on your RefactoredYardSetup
    private val minAvenue = 1
    private val maxAvenue = 14


    // --- Helper Methods ---

    private fun turnRight() {
        this.turnLeft()
        this.turnLeft()
        this.turnLeft()
    }

    /**
     * Safely turns the robot to face a specific target direction.
     */
    private fun turnToFace(targetDir: Direction) {
        while (this.direction != targetDir) {
            this.turnLeft()
        }
    }

    private fun isAtEdge(): Boolean {
        return if (this.direction == Direction.WEST) {
            this.avenue <= minAvenue
        } else if (this.direction == Direction.EAST) {
            this.avenue >= maxAvenue
        } else {
            false
        }
    }

    // --- Complex Navigation Logic ---

    /**
     * Navigates around an internal obstacle.
     * 1. Tries to detour South.
     * 2. If blocked South, tries to detour North.
     * 3. Follows the wall until it passes the obstacle.
     * 4. Returns to the original row line.
     */
    private fun navigateAroundObstacle() {
        val originalDir = this.direction
        var detourDir = Direction.SOUTH // Default detour preference

        // 1. Try turning Left (e.g., South if we were going West)
        this.turnLeft()

        // 2. CHECK FOR TRAP: Are we immediately blocked in the detour direction too?
        if (!this.frontIsClear()) {
            // South is blocked! (Corner trap). Turn around and try North.
            this.turnLeft()
            this.turnLeft()
            detourDir = Direction.NORTH
        } else {
            // South is clear, or at least started that way.
            // Determine strictly which way we are facing now
            detourDir = this.direction
        }

        // Safety Check: If North is ALSO blocked, we are in a dead-end box.
        if (!this.frontIsClear()) return

        var detourSteps = 0

        // 3. Wall Following Loop
        while (true) {
            // A. Check if the path back to our Original Direction is clear
            // (Look "Inward" towards the mowing line)
            turnToFace(originalDir)

            if (this.frontIsClear()) {
                // We found the gap! The obstacle is passed.
                break
            }

            // B. Path not found yet. Turn back to Detour Direction to keep sliding.
            turnToFace(detourDir)

            if (this.frontIsClear()) {
                this.move()
                detourSteps++
            } else {
                // We hit a wall while detouring (e.g., a U-shape).
                // For this simple bot, we just stop to avoid crashing.
                return
            }
        }

        // 4. Cross the gap (We are currently facing originalDir)
        this.move()
        if (this.canPickThing()) this.pickThing()

        // 5. Return to the original Row (Backtrack the detour steps)
        // If we went South, we must go North. If North, go South.
        val returnDir = if (detourDir == Direction.SOUTH) Direction.NORTH else Direction.SOUTH

        turnToFace(returnDir)

        for (i in 1..detourSteps) {
            // Only move if clear (don't crash if the obstacle is weirdly shaped)
            if (this.frontIsClear()) {
                this.move()
            }
        }

        // 6. Resume Mowing (Face original direction)
        turnToFace(originalDir)
    }

    // --- Core Mowing Logic ---

    private fun mowRowSegment() {
        if (this.canPickThing()) this.pickThing()

        while (true) {
            if (this.frontIsClear()) {
                this.move()
                if (this.canPickThing()) this.pickThing()
            } else {
                // Blocked.
                if (isAtEdge()) {
                    break // End of row (Perimeter wall)
                } else {
                    // Internal Obstacle -> Go around it
                    navigateAroundObstacle()
                }
            }
        }
    }

    private fun reposition(): Boolean {
        val currentDir = this.direction

        // 1. Turn to face SOUTH (The direction of progress)
        turnToFace(Direction.SOUTH)

        // 2. Slide along obstacle if South is blocked
        // (This handles moving from Row 5 to Row 6 if the house blocks the direct path)
        while (!this.frontIsClear()) {
            if (currentDir == Direction.EAST) {
                // We were going East, so backtrack West to find a hole
                turnToFace(Direction.WEST)
                if (!this.frontIsClear()) return false
                this.move()
                turnToFace(Direction.SOUTH)
            } else {
                // We were going West, so backtrack East to find a hole
                turnToFace(Direction.EAST)
                if (!this.frontIsClear()) return false
                this.move()
                turnToFace(Direction.SOUTH)
            }
        }

        // 3. Move South
        this.move()

        // 4. Turn to new row direction
        if (currentDir == Direction.EAST) turnToFace(Direction.WEST)
        else turnToFace(Direction.EAST)

        return true
    }

    fun mowYard() {
        do {
            this.mowRowSegment()
        } while (this.reposition())

        println("Mowing complete! Total grass collected: ${this.countThingsInBackpack()} Thing(s).")
    }
}