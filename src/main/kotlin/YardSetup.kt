import becker.robots.City
import becker.robots.Direction
import becker.robots.Robot
import becker.robots.Thing
import becker.robots.Wall

object YardSetup {
    @JvmStatic
    fun main(args: Array<String>) {
        val numStreets = 15
        val numAvenues = 15
        val theYard = City(numStreets, numAvenues)

        // --- 1. SETUP WALLS AND OBSTACLES (Your provided code) ---

        // Perimeter Walls
        for (j in 0..numAvenues) {
            Wall(theYard, 0, j, Direction.NORTH)
            Wall(theYard, numStreets, j, Direction.SOUTH)
        }
        for (i in 0..numStreets) {
            Wall(theYard, i, 0, Direction.WEST)
            Wall(theYard, i, numAvenues, Direction.EAST)
        }

        // House Segments
        for (j in 2..7) Wall(theYard, 3, j, Direction.NORTH)
        for (i in 3..5) Wall(theYard, i, 7, Direction.EAST)
        for (j in 8..10) Wall(theYard, 6, j, Direction.NORTH)
        for (i in 6..8) Wall(theYard, i, 10, Direction.EAST)
        for (j in 2..10) Wall(theYard, 8, j, Direction.SOUTH)
        for (i in 3..8) Wall(theYard, i, 2, Direction.WEST)

        // --- 2. PLACE GRASS ---
        val isInsideFootprint1 = { i: Int, j: Int -> (i in 3..8) && (j in 2..7) }
        val isInsideFootprint2 = { i: Int, j: Int -> (i in 6..8) && (j in 8..10) }

        for (i in 0..numStreets) {
            for (j in 0..numAvenues) {
                val isForbidden = isInsideFootprint1(i, j) || isInsideFootprint2(i, j)
                if (!isForbidden) {
                    Thing(theYard, i, j)
                }
            }
        }

        // --- 3. ROBOT SETUP ---
        val wally = Robot(theYard, 0, 0, Direction.EAST, 0)
        wally.speed = 10.0 // Increased speed to make the demo faster

        // --- 4. EXECUTE MOWING ALGORITHM ---
        println("Starting Mowing Operation...")
        mowLawn(wally)
        println("Yard Mowed!")
    }

    /**
     * Recursive Depth-First Search (Flood Fill)
     * 1. Harvest current cell.
     * 2. Visit neighbors.
     * 3. Backtrack when stuck.
     */
    fun mowLawn(bot: Robot) {
        // 1. HARVEST: Mark this spot as "visited" by picking up the grass
        if (bot.canPickThing()) {
            bot.pickThing()
        }

        // 2. EXPLORE: Check all 4 cardinal directions (North, East, South, West)
        repeat(4) {

            // Only attempt to move if there is no physical wall
            if (bot.frontIsClear()) {
                bot.move()

                // CHECK: Is this a new, unmowed square?
                if (bot.canPickThing()) {
                    // RECURSE: It has grass! Start the process over from this new spot.
                    mowLawn(bot)

                    // BACKTRACK: We have finished everything reachable from that spot.
                    // Return to the previous square to check the other directions.
                    bot.turnAround()
                    bot.move()
                    bot.turnAround()
                } else {
                    // DEAD END: The spot is empty (already mowed).
                    // Go back immediately without recursing.
                    bot.turnAround()
                    bot.move()
                    bot.turnAround()
                }
            }

            // 3. ROTATE: Turn left to check the next neighbor
            bot.turnLeft()
        }
    }

    fun Robot.turnAround() {
        this.turnLeft()
        this.turnLeft()
    }
}
