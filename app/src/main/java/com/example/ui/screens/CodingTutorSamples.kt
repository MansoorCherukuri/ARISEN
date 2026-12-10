package com.example.ui.screens

import com.example.core.CodingLevels

internal fun levelAwareStarterCode(
    language: String,
    level: String,
    debugDrill: Boolean = false,
): String {
    if (debugDrill) {
        return debugDrillCodeFor(language, level)
    }
    return when (level) {
        CodingLevels.ZERO -> when (language) {
            "SQL" -> """
                -- Step 1 (From Zero): Reading a simple table
                SELECT name, grade
                FROM students;
            """.trimIndent()
            "Java" -> """
                // Step 1 (From Zero): Your very first Java message
                public class Main {
                    public static void main(String[] args) {
                        String name = "Aarav";
                        System.out.println("Hello, " + name);
                        System.out.println(2 + 3);
                    }
                }
            """.trimIndent()
            "C" -> """
                // Step 1 (From Zero): First output & number box
                #include <stdio.h>

                int main() {
                    int apples = 5;
                    printf("Hello! Apples = %d\n", apples);
                    return 0;
                }
            """.trimIndent()
            "C++" -> """
                // Step 1 (From Zero): First output & variable
                #include <iostream>
                using namespace std;

                int main() {
                    int score = 10;
                    cout << "Hello! Score = " << score << endl;
                    return 0;
                }
            """.trimIndent()
            "Kotlin" -> """
                // Step 1 (From Zero): Store a name & add numbers
                fun main() {
                    val name = "Aarav"
                    val points = 2 + 3
                    println("Hello, ${'$'}name! Points: ${'$'}points")
                }
            """.trimIndent()
            "JavaScript", "TypeScript" -> """
                // Step 1 (From Zero): First variables & output
                const studentName = "Aarav";
                const sum = 2 + 3;
                console.log("Hello,", studentName);
                console.log("2 + 3 =", sum);
            """.trimIndent()
            "HTML/CSS" -> """
                <!-- Step 1 (From Zero): Your first webpage heading -->
                <h1>Hello, World!</h1>
                <p>I am learning coding from the very beginning.</p>
            """.trimIndent()
            else -> """
                # Lesson 1 (From Zero): Variables & Printing
                name = "Aarav"
                age = 16
                print("Hello,", name)
                print("2 + 3 =", 2 + 3)
            """.trimIndent()
        }
        CodingLevels.BEGINNER -> when (language) {
            "SQL" -> """
                -- Beginner: Filtering rows with WHERE
                SELECT name, marks
                FROM students
                WHERE marks >= 75
                ORDER BY marks DESC;
            """.trimIndent()
            "Java" -> """
                public class Main {
                    public static void main(String[] args) {
                        int[] nums = {2, 4, 6, 8};
                        int total = 0;
                        for (int n : nums) {
                            total += n;
                        }
                        System.out.println("Sum = " + total);
                    }
                }
            """.trimIndent()
            "C++" -> """
                #include <iostream>
                #include <vector>
                using namespace std;

                int main() {
                    vector<int> nums = {2, 4, 6, 8};
                    int sum = 0;
                    for (int n : nums) sum += n;
                    cout << "Sum = " << sum << endl;
                    return 0;
                }
            """.trimIndent()
            "Kotlin" -> """
                fun sumEven(nums: List<Int>): Int {
                    var total = 0
                    for (n in nums) {
                        if (n % 2 == 0) total += n
                    }
                    return total
                }
            """.trimIndent()
            else -> """
                # Beginner: Loop & Function Practice
                def sum_numbers(nums):
                    total = 0
                    for n in nums:
                        total = total + n
                    return total

                print("Total:", sum_numbers([3, 5, 7, 10]))
            """.trimIndent()
        }
        CodingLevels.INTERMEDIATE -> when (language) {
            "SQL" -> """
                SELECT s.name, AVG(m.score) AS avg_score
                FROM students s
                INNER JOIN marks m ON s.id = m.student_id
                GROUP BY s.id, s.name
                ORDER BY avg_score DESC;
            """.trimIndent()
            "Kotlin" -> """
                fun binarySearch(arr: IntArray, target: Int): Int {
                    var low = 0
                    var high = arr.lastIndex
                    while (low <= high) {
                        val mid = (low + high) ushr 1
                        when {
                            arr[mid] == target -> return mid
                            arr[mid] < target -> low = mid + 1
                            else -> high = mid - 1
                        }
                    }
                    return -1
                }
            """.trimIndent()
            else -> """
                # Intermediate: Binary Search + Time Complexity O(log n)
                def binary_search(arr, target):
                    low, high = 0, len(arr) - 1
                    while low <= high:
                        mid = (low + high) // 2
                        if arr[mid] == target:
                            return mid
                        elif arr[mid] < target:
                            low = mid + 1
                        else:
                            high = mid - 1
                    return -1

                print(binary_search([2, 5, 8, 12, 16, 23], 12))
            """.trimIndent()
        }
        else -> when (language) {
            "Kotlin" -> """
                // Advanced: Memoized Climbing Stairs / 1D DP
                fun minCostPath(cost: IntArray): Int {
                    if (cost.isEmpty()) return 0
                    var prev2 = 0
                    var prev1 = cost[0]
                    for (i in 1 until cost.size) {
                        val cur = cost[i] + minOf(prev1, prev2)
                        prev2 = prev1
                        prev1 = cur
                    }
                    return prev1
                }
            """.trimIndent()
            else -> """
                # Advanced: BFS Shortest Path in Unweighted Graph
                from collections import deque

                def bfs_shortest_path(graph, start, goal):
                    queue = deque([(start, 0)])
                    visited = {start}
                    while queue:
                        node, dist = queue.popleft()
                        if node == goal:
                            return dist
                        for nxt in graph.get(node, []):
                            if nxt not in visited:
                                visited.add(nxt)
                                queue.append((nxt, dist + 1))
                    return -1
            """.trimIndent()
        }
    }
}

private fun debugDrillCodeFor(language: String, level: String): String = when (level) {
    CodingLevels.ZERO -> when (language) {
        "Java" -> """
            // Debug Drill (From Zero): Find 2 syntax bugs!
            public class Main {
                public static void main(String[] args) {
                    String city = Hyderabad;
                    System.out.println("City is: " + city)
                }
            }
        """.trimIndent()
        "Kotlin" -> """
            // Debug Drill (From Zero): Fix 2 beginner mistakes!
            fun main() {
                val greeting = Hello World
                printn(greeting)
            }
        """.trimIndent()
        "C", "C++" -> """
            // Debug Drill (From Zero): Fix missing semicolon & quotes
            #include <stdio.h>
            int main() {
                int x = 10
                printf("Value is %d\n", y);
                return 0;
            }
        """.trimIndent()
        else -> """
            # Debug Drill 1 (From Zero): Spot & fix the 2 bugs!
            name = Aarav
            print("Welcome to coding, " name)
        """.trimIndent()
    }
    CodingLevels.BEGINNER -> when (language) {
        "Kotlin" -> """
            // Debug Drill (Beginner): Off-by-one array crash!
            fun sumAll(arr: IntArray): Int {
                var sum = 0
                for (i in 0..arr.size) {
                    sum += arr[i]
                }
                return sum
            }
        """.trimIndent()
        else -> """
            # Debug Drill (Beginner): Why does this crash or miss the last item?
            def average(nums):
                total = 0
                for i in range(1, len(nums)):
                    total += nums[i]
                return total / len(nums)

            print(average([]))
        """.trimIndent()
    }
    CodingLevels.INTERMEDIATE -> """
        # Debug Drill (Intermediate): Find the edge-case & infinite-loop bugs!
        def binary_search_buggy(arr, target):
            low, high = 0, len(arr)
            while low <= high:
                mid = (low + high) // 2
                if arr[mid] == target:
                    return mid
                elif arr[mid] < target:
                    low = mid
                else:
                    high = mid
            return -1
    """.trimIndent()
    else -> """
        # Debug Drill (Advanced): Why does this graph traversal hang & DP fail on negatives?
        def has_path(graph, src, dst):
            stack = [src]
            while stack:
                cur = stack.pop()
                if cur == dst:
                    return True
                for nxt in graph[cur]:
                    stack.append(nxt)
            return False
    """.trimIndent()
}
