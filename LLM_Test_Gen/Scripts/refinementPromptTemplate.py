
import csv
import openai


def promptTemplate(source, errors):

    userInput = "###focal_method_source_code: " + source + ", " + "###error_messages: " + errors
    return userInput

    
taskDescription = "@persona {" \
                  "You are an expert in Java programming with a focus creating unit tests that will succesfully compile. " \
                  "Your task is to take unit test classes that are currently failing to compile due to a number of errors " \
                  "and produce a compilable version given appropriate contextual information" \
                  "}" \
                  " @terminology { " \
                  "focal_method_source_code: The source code of the class that is failing to compile; " \
                  "error_messages: The error messages that were given by the compiler when the test class failed to compile." \
                  "refined_test_code: The refined code you have generated that fixes the errors present in error_messages" \
                  "}" \
                  " @instruction {" \
                  " @command: Given the focal_method_source_code and error_messages, analyze both pieces of information comprehensively " \
                  "in order to write the refined_test_code ensuring that the errors present in the error_messages are not longer present" \
                  " @rule1: When generating test cases to cover a throw statement, use a try-catch block to handle the exception." \
                  " @rule2: You don’t need to rewrite the focal method in the test code." \
                  " @rule3: Use JUnit 4 and JDK 17 for writing the test cases. " \
                  " @rule4: If it is necessary to test for 'throws Exception', use try-catch block to handle the exception," \
                  " rather than using assertThrows." \
                  " @rule5: It is not necessary to generate any text beyond the test code itself including any explanations" \
                  " @rule6: Name the test class after the method not the class - for example given a signature of: CharRange$CharacterIterator.next()," \
                  " the test class should be named CharacterIteratorNextTest" \
                  " @rule: Please follow rules 1-5 strictly! " \
                  " @format {" \
                  " @input: ###focal_method_source_code, ###error_messages" \
                  " @output: ###refined_test_code" \
                  "}" \
                  "}"


def extract_all_code_and_errors(file_path):
    results = []
    with open(file_path, 'r', encoding='utf-8') as f:
        lines = f.readlines()

    source_code_lines = []
    error_lines = []
    in_source = False
    in_errors = False

    for line in lines:
        stripped = line.rstrip('\n')

        if stripped.startswith("---- 📄 Source Code ----"):
            in_source = True
            in_errors = False
            source_code_lines = []
            continue
        elif stripped.startswith("---- ❗ Compiler Errors ----"):
            in_source = False
            in_errors = True
            error_lines = []
            continue
        elif stripped.startswith("-------------------------------"):
            if source_code_lines and error_lines:
                source_code = "\n".join(source_code_lines)
                errors = "\n".join(error_lines)
                results.append([source_code, errors])
            in_source = False
            in_errors = False
            continue

        if in_source:
            source_code_lines.append(stripped)
        elif in_errors:
            error_lines.append(stripped)

    return results


# Set your API key
openai.api_key = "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"

with open("output.csv", mode="w", newline="") as outfile:

    writer = csv.writer(outfile)

    writer.writerow(["Runnable Test Code"])
    code_error_pairs = extract_all_code_and_errors("compilation_report.txt")
    for i, (code, error) in enumerate(code_error_pairs):
        userInput = promptTemplate(code, error)
        response = openai.chat.completions.create(
            model="gpt-4o-mini",  # <-- Model name
            messages=[
                {"role": "system", "content": taskDescription},
                {"role": "user", "content": userInput}
            ]
        )
        rowInput = [response.choices[0].message.content]
        writer.writerow(rowInput)











