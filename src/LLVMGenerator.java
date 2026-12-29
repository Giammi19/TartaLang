import ast.*;
import java.util.*;

public class LLVMGenerator{

    private final StringBuilder globals = new StringBuilder();
    private final StringBuilder code = new StringBuilder();

    private int regCounter = 0; //variabili temporanee univoci
    private int labelCounter = 0; //if while sempre univoci
    private int strCounter = 0;// stringe univoche globali

    // Mappa variabile TartaLang -> puntatore sullo stack (%x.addr)
    private final Map<String, String> localVars = new HashMap<>();
    // Cache delle stringhe globali per evitare duplicati
    private final Map<String, String> stringPool = new HashMap<>();
    // Mappa nome funzione -> tipo di ritorno TartaLang
    private final Map<String, Type> funReturnTypes = new HashMap<>();

    // Tipo di ritorno della funzione attualmente in generazione
    private Type currentReturnType = Type.VOID;
    // Indica se il basic block corrente ha già un terminatore (ret / br)
    private boolean blockTerminated = false;

    public String generate(ProgramNode program){
        globals.setLength(0);
        code.setLength(0);
        regCounter = 0;
        labelCounter = 0;
        strCounter = 0;
        localVars.clear();
        stringPool.clear();
        funReturnTypes.clear();

        // Prima passata: registra le firme di ritorno delle funzioni
        for (var fun : program.getFunctions()){
            funReturnTypes.put(fun.getName(), fun.getReturnType());
        }

        // Dichiarazioni esterne del runtime C
        emitRuntimeDecls();

        // Generazione delle funzioni
        for (var fun : program.getFunctions()) {
            genFunction(fun);
        }

        return globals.toString() + "\n" + code.toString();
    }

    // ---- Dichiarazioni del runtime C ----

    private void emitRuntimeDecls() {
        globals.append("; Dichiarazioni esterne del runtime C (runtime.c)\n");
        globals.append("declare void @turtle_init()\n");
        globals.append("declare void @turtle_save()\n");
        globals.append("declare void @turtle_move(double)\n");
        globals.append("declare void @turtle_turn(double)\n");
        globals.append("declare void @turtle_color(ptr)\n");
        globals.append("declare void @turtle_penup()\n");
        globals.append("declare void @turtle_pendown()\n");
        globals.append("declare void @turtle_pensize(double)\n");
        globals.append("declare void @turtle_rootsize(double)\n\n");
    }

    // ---- Funzioni ----

    private void genFunction(FunNode fun) {
        localVars.clear();
        blockTerminated = false;
        currentReturnType = fun.getReturnType();

        var isMain = fun.getName().equals("main");
        var llvmRet = isMain ? "i32" : toLlvmType(fun.getReturnType());

        var paramsSb = new StringBuilder();
        var params = fun.getParams();
        for (int i = 0; i < params.size(); i++) {
            if (i > 0) paramsSb.append(", ");
            var p = params.get(i);
            paramsSb.append(toLlvmType(p.getType())).append(" %").append(p.getName());
        }

        code.append("define ").append(llvmRet)
                .append(" @").append(fun.getName())
                .append("(").append(paramsSb).append(") {\n");
        code.append("entry:\n");

        // Alloca i parametri sullo stack così sono modificabili come variabili locali
        for (var p : params) {
            var ptr = "%" + p.getName() + ".addr";
            var pType = toLlvmType(p.getType());
            emit(ptr + " = alloca " + pType);
            emit("store " + pType + " %" + p.getName() + ", ptr " + ptr);
            localVars.put(p.getName(), ptr);
        }

        // Inizializza la tartaruga all'inizio di main
        if (isMain) {
            emit("call void @turtle_init()");
        }

        // Corpo della funzione (VarDeclNode e StmtNode mescolati in ordine)
        genBody(fun.getBody());

        // Chiusura di sicurezza se il blocco non è già terminato
        if (!blockTerminated){
            if (isMain){
                emit("call void @turtle_save()");
                emit("ret i32 0");
            } else if (currentReturnType == Type.VOID){
                emit("ret void");
            } else {
                emit("ret double 0.0");
            }
        }

        code.append("}\n\n");
    }

    private void genBody(BodyNode body) {
        if (body == null) return;
        for (var item : body.getItems()) {
            if (blockTerminated) break;
            if (item instanceof VarDeclNode varDecl) {
                genVarDecl(varDecl);
            } else if (item instanceof StmtNode stmt) {
                genStmt(stmt);
            }
        }
    }

    private void genBlock(BlockNode block) {
        if (block == null) return;
        for (var stmt : block.getStmts()) {
            if (blockTerminated) break;
            genStmt(stmt);
        }
    }

    private void genVarDecl(VarDeclNode decl) {
        var name = decl.getName();
        var ptr = "%" + name + ".addr";
        emit(ptr + " = alloca double");
        localVars.put(name, ptr);

        if (decl.getInit() != null) {
            var val = genExpr(decl.getInit());
            emit("store double " + val + ", ptr " + ptr);
        } else {
            emit("store double 0.0, ptr " + ptr);
        }
    }

    // ---- Istruzioni (StmtNode) ----

    private void genStmt(StmtNode stmt){
        if (blockTerminated) return;

        if (stmt instanceof AssignNode assign){
            var val = genExpr(assign.getExpr());
            var ptr = localVars.get(assign.getName());
            emit("store double " + val + ", ptr " + ptr);

        } else if (stmt instanceof CallStmtNode call){
            genCall(call.getName(), call.getArgs(), false);

        } else if (stmt instanceof IfNode ifNode){
            var condReg = genCond(ifNode.getCond());
            var thenLabel = newLabel("if.then");
            var elseLabel = newLabel("if.else");
            var endLabel = newLabel("if.end");

            if (ifNode.getElseBlock() != null){
                emit("br i1 " + condReg + ", label %" + thenLabel + ", label %" + elseLabel);
            } else {
                emit("br i1 " + condReg + ", label %" + thenLabel + ", label %" + endLabel);
            }

            emitLabel(thenLabel);
            genBlock(ifNode.getThenBlock());
            if (!blockTerminated) emit("br label %" + endLabel);

            if (ifNode.getElseBlock() != null) {
                emitLabel(elseLabel);
                genBlock(ifNode.getElseBlock());
                if (!blockTerminated) emit("br label %" + endLabel);
            }

            emitLabel(endLabel);

        } else if (stmt instanceof WhileNode whileNode) {
            var condLabel = newLabel("while.cond");
            var bodyLabel = newLabel("while.body");
            var endLabel = newLabel("while.end");

            emit("br label %" + condLabel);

            emitLabel(condLabel);
            var condReg = genCond(whileNode.getCond());
            emit("br i1 " + condReg + ", label %" + bodyLabel + ", label %" + endLabel);

            emitLabel(bodyLabel);
            genBlock(whileNode.getBody());
            if (!blockTerminated) emit("br label %" + condLabel);

            emitLabel(endLabel);

        } else if (stmt instanceof RepeatNode rep) {
            var countVal = genExpr(rep.getCount());
            var countInt = newReg();
            emit(countInt + " = fptosi double " + countVal + " to i32");

            var idxPtr = newReg() + ".idx";
            emit(idxPtr + " = alloca i32");
            emit("store i32 0, ptr " + idxPtr);

            var condLabel = newLabel("repeat.cond");
            var bodyLabel = newLabel("repeat.body");
            var endLabel = newLabel("repeat.end");

            emit("br label %" + condLabel);

            emitLabel(condLabel);
            var curIdx = newReg();
            emit(curIdx + " = load i32, ptr " + idxPtr);
            var cmpReg = newReg();
            emit(cmpReg + " = icmp slt i32 " + curIdx + ", " + countInt);
            emit("br i1 " + cmpReg + ", label %" + bodyLabel + ", label %" + endLabel);

            emitLabel(bodyLabel);
            genBlock(rep.getBody());
            if (!blockTerminated) {
                var nextIdx = newReg();
                emit(nextIdx + " = add i32 " + curIdx + ", 1");
                emit("store i32 " + nextIdx + ", ptr " + idxPtr);
                emit("br label %" + condLabel);
            }

            emitLabel(endLabel);

        } else if (stmt instanceof MoveNode move) {
            var dist = genExpr(move.getDistance());
            if ("back".equals(move.getDirection())) {
                var neg = newReg();
                emit(neg + " = fneg double " + dist);
                dist = neg;
            }
            emit("call void @turtle_move(double " + dist + ")");

        } else if (stmt instanceof TurnNode turn){
            var angle = genExpr(turn.getAngle());
            if ("left".equals(turn.getDirection())){
                var neg = newReg();
                emit(neg + " = fneg double " + angle);
                angle = neg;
            }
            emit("call void @turtle_turn(double " + angle + ")");

        } else if (stmt instanceof ColorNode color){
            var strPtr = getOrAddGlobalString(color.getColor());
            emit("call void @turtle_color(ptr " + strPtr + ")");

        } else if (stmt instanceof PenNode pen){
            if (!pen.isDown()){
                emit("call void @turtle_penup()");
            } else {
                emit("call void @turtle_pendown()");
            }

        } else if (stmt instanceof PenSizeNode penSize) {
            var size = genExpr(penSize.getSize());
            emit("call void @turtle_pensize(double " + size + ")");

        } else if (stmt instanceof RootSizeNode rootSize) {
            var size = genExpr(rootSize.getSize());
            emit("call void @turtle_rootsize(double " + size + ")");

        } else if (stmt instanceof ReturnNode ret) {
            if (currentReturnType == Type.VOID) {
                emit("ret void");
            } else {
                var val = (ret.getExpr() != null) ? genExpr(ret.getExpr()) : "0.0";
                emit("ret double " + val);
            }
            blockTerminated = true;
        }
    }

    // ---- Espressioni (ExprNode) ----

    private String genExpr(ExprNode expr) {
        if (expr instanceof NumLitNode lit) {
            double val = convertUnit(lit.getValue(), lit.getUnit());
            return Double.toString(val);

        } else if (expr instanceof IdExprNode id) {
            var ptr = localVars.get(id.getName());
            var reg = newReg();
            emit(reg + " = load double, ptr " + ptr);
            return reg;

        } else if (expr instanceof UnaryOpNode un) {
            var operand = genExpr(un.getOperand());
            if ("-".equals(un.getOp())) {
                var reg = newReg();
                emit(reg + " = fneg double " + operand);
                return reg;
            }
            return operand;

        } else if (expr instanceof BinOpNode bin) {
            var left = genExpr(bin.getLeft());
            var right = genExpr(bin.getRight());
            var reg = newReg();
            var op = switch (bin.getOp()) {
                case "+" -> "fadd";
                case "-" -> "fsub";
                case "*" -> "fmul";
                case "/" -> "fdiv";
                default -> throw new IllegalArgumentException("Operatore binario non gestito: " + bin.getOp());
            };
            emit(reg + " = " + op + " double " + left + ", " + right);
            return reg;

        } else if (expr instanceof FunCallNode call) {
            return genCall(call.getName(), call.getArgs(), true);
        }

        throw new IllegalArgumentException("Espressione non gestita: " + expr.getClass().getSimpleName());
    }

    private String genCall(String name, List<ExprNode> args, boolean expectResult) {
        var argsSb = new StringBuilder();
        for (int i = 0; i < args.size(); i++) {
            if (i > 0) argsSb.append(", ");
            var val = genExpr(args.get(i));
            argsSb.append("double ").append(val);
        }

        var retType = funReturnTypes.getOrDefault(name, Type.VOID);
        if (expectResult && retType != Type.VOID) {
            var reg = newReg();
            emit(reg + " = call double @" + name + "(" + argsSb + ")");
            return reg;
        } else {
            var llvmRet = toLlvmType(retType);
            emit("call " + llvmRet + " @" + name + "(" + argsSb + ")");
            return "0.0";
        }
    }

    // ---- Condizioni (CondNode) ----

    private String genCond(CondNode cond) {
        if (cond instanceof RelOpNode rel) {
            var left = genExpr(rel.getLeft());
            var right = genExpr(rel.getRight());
            var reg = newReg();
            var cmp = switch (rel.getOp()) {
                case "<"  -> "olt";
                case "<=" -> "ole";
                case ">"  -> "ogt";
                case ">=" -> "oge";
                case "==" -> "oeq";
                case "!=" -> "one";
                default -> throw new IllegalArgumentException("Operatore relazionale non gestito: " + rel.getOp());
            };
            emit(reg + " = fcmp " + cmp + " double " + left + ", " + right);
            return reg;

        } else if (cond instanceof LogicNode logic) {
            var left = genCond(logic.getLeft());
            var right = genCond(logic.getRight());
            var reg = newReg();
            var op = "&&".equals(logic.getOp()) ? "and" : "or";
            emit(reg + " = " + op + " i1 " + left + ", " + right);
            return reg;

        } else if (cond instanceof NotNode not) {
            var inner = genCond(not.getOperand());
            var reg = newReg();
            emit(reg + " = xor i1 " + inner + ", true");
            return reg;
        }

        throw new IllegalArgumentException("Condizione non gestita: " + cond.getClass().getSimpleName());
    }

    // ---- Utility ----

    private double convertUnit(double val, Unit unit) {
        if (unit == null) return val;
        return switch (unit) {
            case NONE, PX, DEG -> val;
            case REM  -> val * 16.0;
            case CH   -> val * 8.0;
            case RAD  -> Math.toDegrees(val);
            case TURN -> val * 360.0;
        };
    }

    private String toLlvmType(Type type){
        return (type == Type.VOID) ? "void" : "double";
    }

    private String getOrAddGlobalString(String value){
        if (stringPool.containsKey(value)){
            return stringPool.get(value);
        }
        var name = "@.str" + (strCounter++);
        var escaped = value.replace("\\", "\\5C").replace("\"", "\\22");
        int len = value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length + 1;
        globals.append(name)
                .append(" = private unnamed_addr constant [")
                .append(len).append(" x i8] c\"")
                .append(escaped).append("\\00\"\n");
        stringPool.put(value, name);
        return name;
    }

    private String newReg(){
        return "%t" + (regCounter++);
    }

    private String newLabel(String prefix) {
        return prefix + "." + (labelCounter++);
    }

    private void emit(String line) {
        code.append("  ").append(line).append("\n");
    }

    private void emitLabel(String label) {
        code.append(label).append(":\n");
        blockTerminated = false;
    }
}