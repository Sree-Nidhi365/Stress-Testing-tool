# Automated Test Case Generator & Stress Testing Tool

A desktop application that automates the stress-testing workflow used in competitive programming — generate → run → compare → report, all through a GUI.

---

## Project Structure

```
StressTester/
├── pom.xml
├── README.md
├── sample_solutions/
│   ├── BruteSolution.java        ← example brute force (max subarray, O(n²))
│   └── OptimizedSolution.java    ← example optimized  (Kadane's, O(n))
└── src/main/java/com/stresstester/
    ├── Main.java                 ← entry point
    ├── StressTester.java         ← core orchestrator
    ├── model/
    │   └── TestCase.java         ← result data model
    ├── generator/
    │   └── TestCaseGenerator.java
    ├── runner/
    │   └── SolutionRunner.java
    ├── comparator/
    │   └── OutputComparator.java
    ├── fileio/
    │   └── FileManager.java
    └── gui/
        └── MainWindow.java
```

---

## Setup in IntelliJ IDEA

1. **Open project**: File → Open → select the `StressTester/` folder
2. IntelliJ detects `pom.xml` and imports Maven automatically
3. Set SDK: File → Project Structure → SDK → Java 17+
4. **Run**: Right-click `Main.java` → Run `Main.main()`

### Requirements
- Java 17 or higher (uses switch expressions + records)
- Maven (bundled with IntelliJ — no separate install needed)
- `javac` and `java` on your system PATH (they are if you installed a JDK)

---

## How to Use

### Quick Start (5 minutes)

1. Launch the app
2. **Input type** → select `ARRAY`
3. **Brute force** → Browse → `sample_solutions/BruteSolution.java`
4. **Optimized** → Browse → `sample_solutions/OptimizedSolution.java`
5. **Number of tests** → 200
6. Click **▶ Run Stress Test**

Both solutions implement maximum subarray sum (brute O(n²) vs Kadane's O(n)), so every test should PASS.

### Testing Your Own Solutions

1. Create `MyBrute.java` and `MyOptimized.java` in any folder
2. **Critical**: the public class name must match the filename
3. Your solutions must read from `stdin` and write to `stdout`
4. Point the file pickers at your files and run

### Input Format Your Solutions Receive

**ARRAY** (via `Scanner sc = new Scanner(System.in)`):
```
5
3 -1 4 1 -5
```
→ First line is N, second line is N integers

**STRING**:
```
helloworld
```
→ Single line of lowercase letters

**MATRIX**:
```
3 4
1 2 3 4
5 6 7 8
9 0 1 2
```
→ First line is R C, then R rows of C integers each

---

## Output Files

Everything lands in `stress_workspace/` (auto-created next to the JAR):

| File | Contents |
|------|----------|
| `input.txt` | Most recent test case input |
| `brute_output.txt` | Most recent brute force output |
| `opt_output.txt` | Most recent optimized output |
| `failed_cases.txt` | All failing test cases with full I/O |
| `classes/brute/` | Compiled .class for brute solution |
| `classes/opt/` | Compiled .class for optimized solution |

---

## Architecture

```
GUI (MainWindow.java)
    ↓ user action
StressTester.java           ← orchestrator
    ├── TestCaseGenerator   ← random input (Array/String/Matrix)
    ├── SolutionRunner      ← javac + java subprocess, stdout capture
    ├── OutputComparator    ← normalize + diff
    └── FileManager         ← all disk I/O
```

### Key Design Decisions

**Subprocess-based compilation and execution** — both solutions run as separate JVM processes, so they're fully isolated. A crash or infinite loop in the student's solution can't bring down the tester (the timeout kills the process).

**SwingWorker for background execution** — the test loop runs on a worker thread; `publish()` sends each `TestCase` to the EDT where the table updates live.

**Normalized comparison** — the comparator strips trailing whitespace and collapses multiple spaces before diffing, which prevents false failures from formatting differences.

---

## Extending the Project (Resume Points)

These additions make great talking points in interviews:

- **Graph input type** — generate random adjacency lists or matrices
- **Custom constraints panel** — let users set array size range, value range, etc.
- **Execution time display** — show how long each solution took per test
- **Statistics chart** — plot pass/fail rate over time using JFreeChart
- **Export to HTML** — generate a styled report of all test results
- **Plugin architecture** — let users write custom generators as Java classes
- **Parallel execution** — run multiple test cases concurrently (careful with I/O)

---

## Build a Fat JAR

```bash
mvn clean package
java -jar target/stress-tester-1.0.0-jar-with-dependencies.jar
```

---

## Troubleshooting

**"Cannot find symbol" compile errors in solutions** — your solution uses a class not imported. Add the import at the top of the solution file.

**TLE (Time Limit Exceeded)** — the runner kills processes after 5 seconds. Either your solution has an infinite loop, or increase the timeout by editing `DEFAULT_TIMEOUT_SECONDS` in `SolutionRunner.java`.

**All tests FAIL immediately** — usually a compile error in one of your solutions. Check the error dialog — the full `javac` output is shown.

**`stress_workspace/` is not created** — the app creates it relative to the working directory. In IntelliJ, that's the project root by default. You can check it under Run → Edit Configurations → Working directory.
