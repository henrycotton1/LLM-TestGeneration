package org.apache.commons.lang3;
import java.util.*;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.comments.Comment;
import com.opencsv.CSVWriter;
import org.eclipse.jdt.core.IType;
import soot.Scene;
import soot.SootClass;
import soot.options.Options;
import soot.toolkits.graph.Block;
import soot.toolkits.graph.CompleteBlockGraph;
import sootup.core.inputlocation.AnalysisInputLocation;
import sootup.core.model.Body;
import sootup.core.model.MethodModifier;
import sootup.core.model.SootMethod;
import sootup.core.types.Type;
import sootup.java.bytecode.frontend.inputlocation.JavaClassPathAnalysisInputLocation;
import sootup.java.core.JavaSootClass;
import sootup.java.core.JavaSootMethod;
import sootup.java.core.types.JavaClassType;
import sootup.java.core.views.JavaView;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.stream.Collectors;

public class InformationExtractor {

    public static void main(String[] args) throws IOException {
        
        List<String[]> rows = sootUpExtractor();

        List<String[]> rows2 = CFGExtractor();

        File root = new File ("src/main/java/org/apache/commons/lang3");
        JavaParser parser = new JavaParser();
        List<String[]> rows3 = javaParser(root,parser);

        List<String[]> finalData = informationCompiler(rows,rows2,rows3);

        informationWriter(finalData);


    }

    public static void informationWriter(List<String[]> info) throws IOException {
        File file = new File("MethodInformation.csv");
        CSVWriter csvWriter = new CSVWriter(new FileWriter(file));

        // Write the header of the CSV file
        String[] header = {"FQN", "Method Signature", "Jimple Code", "Modifiers", "CFG", "Javadoc", "Comments", "AST", "Source Code"};
        csvWriter.writeNext(header);
        for (String[] row : info){
            csvWriter.writeNext(row);
        }
        csvWriter.close();

    }

    public static List<String[]> sootUpExtractor(){

        List<String[]> rows = new ArrayList<>();

        String pathToClasses = "target/classes";

        // Create a view
        AnalysisInputLocation inputLocation = new JavaClassPathAnalysisInputLocation(pathToClasses);
        JavaView view = new JavaView(inputLocation);

        // 3. Iterate over all classes
        view.getClasses().forEach(sootClass1 -> {


            try {
                for (SootMethod method : sootClass1.getMethods()) {

                    if (method.hasBody()) {
                        Body body = method.getBody();

                        String jimple = body.toString(); // This gives you the Jimple code

                        // Get the return type, method name, and parameters
                        String returnType = method.getReturnType().toString();
                        String methodName = method.getName();

                        // Build parameter types string
                        List<String> paramTypes = new ArrayList<>();
                        for (Type paramType : method.getParameterTypes()) {
                            paramTypes.add(paramType.toString());
                        }
                        String parameters = String.join(", ", paramTypes);

                        // Build final signature
                        String simpleSignature = returnType + " " + methodName + "(" + parameters + ")";

                        // Build FQN
                        String fqn = method.getDeclClassType() + "." + methodName + "(" + parameters + ")";

                        //Get modifiers + Build modifiers string
                        Set<MethodModifier> modifiers = method.getModifiers();

                        String modifiersString = modifiers.stream()
                                .map(MethodModifier::toString)
                                .collect(Collectors.joining(","));


                        //Build identifier
                        String className = sootClass1.getType().getClassName();
                        String identifier = className + "." + methodName;

                        String[] nextData = {identifier, fqn, simpleSignature, jimple,modifiersString};
                        if (fqn.contains("CharRange") || fqn.contains("CharSetUtils") || fqn.contains("WordUtils")
                                || fqn.contains("CodePointTranslator") || fqn.contains("AtomicInitializer")) {
                            rows.add(nextData);
                        }
                    }
                }
            } catch (IncompatibleClassChangeError e) {
                System.out.println(sootClass1.getName());
                e.printStackTrace();
            }
        });

        return rows;

    }

    public static List<String[]> CFGExtractor() {

        List<String[]> rows = new ArrayList<>();

        // Path to your compiled classes (e.g. target/classes)
        String classpath = "target/classes";

        // Set soot options
        Options.v().set_prepend_classpath(true);
        Options.v().set_process_dir(Collections.singletonList(classpath));
        Options.v().set_whole_program(true);
        Options.v().set_allow_phantom_refs(true);
        Options.v().set_output_format(Options.output_format_none); // no output needed

        // Load all classes in the directory
        Scene.v().loadNecessaryClasses();

        // Retrieve all application classes
        List<SootClass> classes = new ArrayList<>(Scene.v().getApplicationClasses());

        for (SootClass sootClass : classes) {
            String fqn = sootClass.getName();
            for (soot.SootMethod method : sootClass.getMethods()) {
                // Only analyze methods with bodies (not abstract or native)
                if (!method.isConcrete()) continue;

                try {
                    soot.Body body = method.retrieveActiveBody();


                    StringBuilder cfgString = new StringBuilder();

                    // Build the CFG using CompleteBlockGraph
                    CompleteBlockGraph blockGraph = new CompleteBlockGraph(body);

                    for (Block block : blockGraph) {
                        cfgString.append("Block:\n");
                        block.iterator().forEachRemaining(stmt -> cfgString.append("  ").append(stmt).append("\n"));

                        List<Block> successors = blockGraph.getSuccsOf(block);
                        for (Block succ : successors) {
                            cfgString.append("   --> Successor Block:\n");
                            succ.iterator().forEachRemaining(stmt -> cfgString.append("      ").append(stmt).append("\n"));
                        }
                    }

                    //Build identifier
                    String methodName = method.getName();
                    String fullName = sootClass.getType().getClassName();
                    String className = fullName.substring(fullName.lastIndexOf('.') + 1);

                    String identifier = className + "." + methodName;

                    // Now you have the CFG as a string
                    String cfgAsString = cfgString.toString();
                    String[] nextData = {identifier, cfgAsString};
                    if (fqn.contains("CharRange") || fqn.contains("CharSetUtils") || fqn.contains("WordUtils")
                            || fqn.contains("CodePointTranslator") || fqn.contains("AtomicInitializer")) {
                        rows.add(nextData);
                    }

                } catch (Exception e) {
                    System.err.println("Failed to analyze method " + method.getName() + ": " + e.getMessage());
                }
            }
        }
        return rows;
    }

    private static List<String[]> javaParser(File root, JavaParser parser) throws IOException {
        List<String[]> rows = new ArrayList<>();

        if (!root.exists()) {
            throw new IOException("Directory does not exist: " + root.getAbsolutePath());
        }

        for (File file : Objects.requireNonNull(root.listFiles())) {
            if (file.isDirectory()) {
                rows.addAll(javaParser(file, parser)); // Recurse into subdirectory
            } else if (file.getName().endsWith(".java")) {
                parser.parse(file).getResult().ifPresent(compilationUnit -> {
                    //System.out.println("Parsed: " + file.getPath());

                    // Example: print class and method names
                    compilationUnit.findAll(com.github.javaparser.ast.body.ClassOrInterfaceDeclaration.class)
                            .forEach(cls -> {
                                cls.getMethods().forEach(method -> {
                                    String fqn = String.valueOf(cls.getFullyQualifiedName());

                                    String classAst = compilationUnit.toString();

                                    // Builds and stores the entire AST
                                    StringBuilder astOutput = new StringBuilder();

                                    method.walk(node -> {
                                        int depth = 0;
                                        Node current = node;
                                        while (current.getParentNode().isPresent()) {
                                            depth++;
                                            current = current.getParentNode().get();
                                        }
                                        String line = "  ".repeat(depth) + "- " + node.getClass().getSimpleName() + ": " + node.toString().replace("\n", " ");
                                        astOutput.append(line).append("\n");
                                    });

                                    String astAsString = astOutput.toString();

                                    // Retrieves the source code
                                    String sourceCode = " ";
                                    if (method.getBody().isPresent()) {
                                        sourceCode = method.getBody().get().toString();
                                    }

                                    // Retrieves the javadoc
                                    String jdoc = "";
                                    if (method.getJavadoc().isPresent()){
                                        jdoc = method.getJavadoc().get().toText();
                                    }

                                    // Extract all comments associated directly with the method node
                                    List<com.github.javaparser.ast.comments.Comment> comments = method.getAllContainedComments();
                                    String allComments = "";
                                    for (Comment comment : comments) {
                                        String com = comment.getContent().strip().toString();
                                        allComments = allComments + ", " + com;

                                    }

                                    //building the identifier
                                    String methodName = method.getNameAsString();
                                    String className = "";
                                    if (fqn.contains("CharacterIterator")){
                                        className = "CharRange$CharacterIterator";
                                    } else {
                                        className = cls.getNameAsString();
                                    }
                                    String identifier = className + "." + methodName;

                                    String[] nextData = {identifier,jdoc, allComments, astAsString, sourceCode};
                                    if (fqn.contains("CharRange") || fqn.contains("CharSetUtils") || fqn.contains("WordUtils")
                                            || fqn.contains("CodePointTranslator") || fqn.contains("AtomicInitializer")) {

                                        rows.add(nextData);
                                        System.out.println(classAst);
                                    }
                                });


                            });
                });
            }
        }

        return rows;
    }

    public static List<String[]> informationCompiler(List<String[]> sootUp, List<String[]> cfg, List<String[]> javaParser){

        List<String[]> finalData = new ArrayList<>();
        List<String[]> combined1 = new ArrayList<>();

        for (String[] row : sootUp){
            for (String[] innerRow: cfg){

                if (row[0].equals(innerRow[0])){
                    innerRow[0] = "done";

                    // Exclude the first element
                    String[] trimmed1 = Arrays.copyOfRange(row, 0, row.length);
                    String[] trimmed2 = Arrays.copyOfRange(innerRow, 1, innerRow.length);

                    // Combine both arrays
                    String[] combined = new String[trimmed1.length + trimmed2.length];
                    System.arraycopy(trimmed1, 0, combined, 0, trimmed1.length);
                    System.arraycopy(trimmed2, 0, combined, trimmed1.length, trimmed2.length);

                    combined1.add(combined);
                }
            }
        }

        for (String[] row : combined1){
            for (String[] innerRow : javaParser){
                if (row[0].equals(innerRow[0])){
                    innerRow[0] = "done";
                    // Exclude the first element
                    String[] trimmed1 = Arrays.copyOfRange(row, 1, row.length);
                    String[] trimmed2 = Arrays.copyOfRange(innerRow, 1, innerRow.length);

                    // Combine both arrays
                    String[] combined = new String[trimmed1.length + trimmed2.length];
                    System.arraycopy(trimmed1, 0, combined, 0, trimmed1.length);
                    System.arraycopy(trimmed2, 0, combined, trimmed1.length, trimmed2.length);

                    finalData.add(combined);
                }
            }
        }


        return finalData;

    }


}