#!/bin/bash

# Output log file
REPORT_FILE="compilation_report.txt"
: > "$REPORT_FILE"  # Truncate the file if it exists

# Step 1: Build the project and generate classpath
echo "🛠️ Building project..."
mvn test-compile > /dev/null

echo "📦 Generating dependency classpath..."
mvn dependency:build-classpath -Dmdep.outputFile=classpath.txt > /dev/null

CLASSPATH=$(cat classpath.txt):target/classes:target/test-classes

# Step 2: Set paths
TEST_DIR="src/test/java/org/apache/commons/lang3"
TMP_DIR="tmp_compile_output"

mkdir -p "$TMP_DIR"

echo "🔍 Validating test files..."

# Step 3: Loop through all test files
find "$TEST_DIR" -name "*.java" | while read -r test_file; do
    # Temporary file for error output
    ERR_FILE="$TMP_DIR/errors.txt"

    # Compile using javac with full classpath
    javac -cp "$CLASSPATH" "$test_file" 2> "$ERR_FILE"

    if [ $? -ne 0 ]; then
        {
            echo "❌ Compilation failed for: $test_file"
            echo "---- 📄 Source Code ----"
            cat "$test_file"
            echo ""
            echo "---- ❗ Compiler Errors ----"
            cat "$ERR_FILE"
            echo "-------------------------------"
            echo ""
        } >> "$REPORT_FILE"
    fi
done

# Cleanup
rm -rf "$TMP_DIR"

echo "✅ Compilation check complete. See '$REPORT_FILE' for details."