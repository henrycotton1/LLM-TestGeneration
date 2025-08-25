import csv
import openai


def promptTemplate(row):
    fqn = row[0]
    signature = row[1]
    jimple = row[2]
    modifiers = row[3]
    cfg = row[4]
    javadoc = row[5]
    comments = row[6]
    ast = row[7]
    sourcecode = row[8]

    userInput = " ###FQN: " + fqn + "," + " ###Signature: " + signature + "," + " ###Jimple: " + jimple \
                + "," + " ###Modifiers: " + modifiers + "," + " ###CFGPath: " + cfg + "," + " ###Javadoc: " + javadoc + "," + \
                " ###Comments: " + comments + "," + " ###AST: " + ast + "," + " ###focal_method_source_code: " + sourcecode
    return userInput


taskDescription = "@persona {" \
                  "You are an expert in Java programming with a focus on test generation; " \
                  "Your task is to generate test cases for a focal method based on provided contextual " \
                  "information;" \
                  "}" \
                  " @terminology { " \
                  "focal_method_source_code: The source code of the method under test (focal method); " \
                  "FQN: The fully qualified name of the method under test, indicating exactly which method to test for; " \
                  "Signature: Defines input types, given in the format returnType MethodName(ParameterTypes). Indicates the appropiate inputs that should be generated; " \
                  "Jimple: Intermediate representation of Java bytecode. Assists in analysing program behaviour; " \
                  "Modifiers: Keywords that define the methods access level, behaviour and other characteristics. Provides insight into how a method can be both accessed and called among other special rules associated with the method; " \
                  "Javadoc/Comments: Explanation of method intent that allows for plain indication of expected method behaviour; " \
                  "AST: The abstract syntax tree of the method, depicting the structure of the source code in a tree representation. Gives further information regarding method structure and highlights code constructs to test; " \
                  "CFGPath: The control flow graph path of the focal method, indicating the specific execution flow to be tested; " \
                  "generated_test_code: The generated test code for the focal method to cover the specified CFGPath;" \
                  "}" \
                  " @instruction {" \
                  " @command: Given the focal_method_source_code, FQN, Signature, Jimple, Modifiers, Javadoc, Comments, AST, and CFGPath, analyze the " \
                  "provided information comprehensively to write the generated_test_code for the focal method, ensuring the CFGPath " \
                  "is covered. Include all necessary imports." \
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
                  " @input: ###FQN, ###Signature, ###Jimple, ###Modifiers, ###CFGPath, ###Javadoc, ###Comments, ###AST, ###focal_method_source_code" \
                  " @output: ###generated_test_code" \
                  "}" \
                  "}"

# Set your API key
openai.api_key = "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"

with open("MethodInformation.csv", mode="r", newline="") as infile, \
        open("output.csv", mode="w", newline="") as outfile:
    reader = csv.reader(infile)
    writer = csv.writer(outfile)

    writer.writerow(["Generated Code"])
    next(reader)
    for row in reader:
        userInput = promptTemplate(row)
        response = openai.chat.completions.create(
            model="gpt-4o-mini",  # <-- Model name
            messages=[
                {"role": "system", "content": taskDescription},
                {"role": "user", "content": userInput}
            ]
        )
        rowInput = [response.choices[0].message.content + " | BREAK | "]
        writer.writerow(rowInput)


def combine_csv_columns(file1_path, file2_path, output_path):
    with open(file1_path, mode="r", newline="") as f1, \
            open(file2_path, mode="r", newline="") as f2, \
            open(output_path, mode="w", newline="") as out:
        reader1 = csv.reader(f1)
        reader2 = csv.reader(f2)
        writer = csv.writer(out)

        # Read headers and combine them
        header1 = next(reader1)
        header2 = next(reader2)
        combined_header = header1 + header2
        writer.writerow(combined_header)

        # Combine each row from both files
        for row1, row2 in zip(reader1, reader2):
            combined_row = row1 + row2
            writer.writerow(combined_row)


combine_csv_columns("MethodInformation.csv", "output.csv", "combined_output.csv")







