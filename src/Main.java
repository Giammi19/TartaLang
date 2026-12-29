import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.antlr.v4.runtime.*;

public class Main {
    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("uso: java -cp \"out;antlr-4-complete.jar\" Main <file.tarta>");
            System.exit(1);
        }

        String inputFile = args[0];
        int[] errors = {0};

        CharStream c = null;
        try {
            c = CharStreams.fromFileName(inputFile);
        } catch (IOException e) {
            System.err.println("impossibile leggere il file " + inputFile + ": " + e.getMessage());
            System.exit(1);
        }

        TartaLangLexer lexer = new TartaLangLexer(c);
        lexer.removeErrorListeners();

        CommonTokenStream tokens = new CommonTokenStream(lexer);
        tokens.fill();

        for (Token t : tokens.getTokens()) {
            if (t.getType() == TartaLangLexer.UNTERM_STRING) {
                System.err.println(inputFile + ":" + t.getLine() + ":" + (t.getCharPositionInLine() + 1)
                        + ": errore lessicale: stringa non chiusa");
                errors[0]++;
            } else if (t.getType() == TartaLangLexer.ERROR_CHAR) {
                System.err.println(inputFile + ":" + t.getLine() + ":" + (t.getCharPositionInLine() + 1)
                        + ": errore lessicale: carattere non riconosciuto '" + t.getText() + "'");
                errors[0]++;
            }
        }

        TartaLangParser parser = new TartaLangParser(tokens);
        parser.removeErrorListeners();
        parser.addErrorListener(new BaseErrorListener() {
            @Override
            public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol,
                                    int line, int charPositionInLine,
                                    String msg, RecognitionException e) {
                System.err.println(inputFile + ":" + line + ":" + (charPositionInLine + 1)
                        + ": errore: " + msg);
                errors[0]++;
            }
        });

        TartaLangParser.ProgramContext tree = parser.program();

        if (errors[0] > 0) {
            System.exit(1);
        }

        ASTBuilder builder = new ASTBuilder();
        ast.ProgramNode astRoot = (ast.ProgramNode) builder.visit(tree);
        System.out.println("AST costruito con successo: " + astRoot.getFunctions().size() + " funzione/i.");

        var checker = new TypeChecker(inputFile);
        checker.check(astRoot);
        if (!checker.getErrors().isEmpty()) {
            for (var err : checker.getErrors()) {
                System.err.println(err);
            }
            System.exit(1);
        }
        System.out.println("Analisi semantica completata con successo.");

        var generator = new LLVMGenerator();
        var llvmCode = generator.generate(astRoot);
        var outputFile = inputFile.endsWith(".tarta")
                ? inputFile.substring(0, inputFile.length() - 6) + ".ll"
                : inputFile + ".ll";

        try {
            Files.writeString(Path.of(outputFile), llvmCode);
            System.out.println("Codice LLVM IR generato: " + outputFile);
        } catch (IOException e) {
            System.err.println("impossibile scrivere il file " + outputFile + ": " + e.getMessage());
            System.exit(1);
        }
    }
}