import ast.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class TypeChecker{
    private static final Set<String> VALID_COLORS = Set.of(
            "black", "white", "red", "green", "blue", "yellow", "cyan", "magenta", "orange", "purple", "gray", "grey"
    );

    private final String inputFile;
    private final SymbolTable symbols = new SymbolTable();
    private final List<String> errors = new ArrayList<>();

    public TypeChecker(String inputFile){
        this.inputFile = inputFile;
    }

    public List<String> getErrors(){
        return errors;
    }

    public void check(ProgramNode program){
        collectFunctions(program);   // Passata 1
        checkFunctions(program);     // Passata 2
        checkReturns(program);       // Passata 3 ***+deve esserci il return in base al percorso che fa ( se non è void)
    }

    // ---------- PASSATA 1: firme funzioni e main ----------

    private void collectFunctions(ProgramNode program){
        for (var fn : program.getFunctions()){
            var paramTypes = new ArrayList<Type>();
            for (var p : fn.getParams()){
                paramTypes.add(p.getType());
            }

            if (!symbols.addFunction(fn.getName(), paramTypes, fn.getReturnType())){
                error(fn.getLine(), fn.getCol(), "funzione '" + fn.getName() + "' già dichiarata");
            }
        }

        var mainSig = symbols.lookupFunction("main");
        if (mainSig == null){
            error(program.getLine(), program.getCol(), "funzione 'main' mancante");
        } else{
            if (!mainSig.paramTypes().isEmpty()){
                error(program.getLine(), program.getCol(), "la funzione 'main' non deve avere parametri");
            }
            if (mainSig.returnType() != Type.VOID){
                error(program.getLine(), program.getCol(), "la funzione 'main' non deve avere tipo di ritorno");
            }
        }
    }

    // ---------- PASSATA 2: scope, dichiarazioni, tipi ed espressioni ----------

    private void checkFunctions(ProgramNode program){
        for (var fn : program.getFunctions()){
            symbols.resetLocalScope();

            for (var p : fn.getParams()){
                if (!symbols.addVar(p.getName(), p.getType())){
                    error(p.getLine(), p.getCol(), "parametro '" + p.getName() + "' già dichiarato");
                }
            }

            for (var item : fn.getBody().getItems()){
                if (item instanceof VarDeclNode decl){
                    var initType = checkExpr(decl.getInit()); //prende quello di destra (guarda node se non ti ricordi)
                    if (initType != Type.ERROR && initType != decl.getType()){ //controlla se è error o se non è compatibile con quello di sinistra dell uguale
                        error(decl.getLine(), decl.getCol(),
                                "tipo non compatibile per '" + decl.getName() + "': atteso "
                                        + decl.getType() + ", trovato " + initType);
                    }
                    if (!symbols.addVar(decl.getName(), decl.getType())){
                        error(decl.getLine(), decl.getCol(), "variabile '" + decl.getName() + "' già dichiarata");
                    }
                } else if (item instanceof StmtNode stmt){
                    checkStmt(stmt, fn.getReturnType());
                }
            }
        }
    }

    private void checkBlock(BlockNode block, Type currentReturnType){
        for (var stmt : block.getStmts()){
            checkStmt(stmt, currentReturnType);
        }
    }

    private void checkStmt(StmtNode stmt, Type currentReturnType){
        if (stmt instanceof AssignNode a){
            var varType = symbols.lookupVar(a.getName());
            var exprType = checkExpr(a.getExpr());
            if (varType == null){
                error(a.getLine(), a.getCol(), "variabile '" + a.getName() + "' non dichiarata");
            } else if (exprType != Type.ERROR && exprType != varType){
                error(a.getLine(), a.getCol(),
                        "assegnamento non compatibile per '" + a.getName() + "': atteso "
                                + varType + ", trovato " + exprType);
            }
        } else if (stmt instanceof CallStmtNode call){
            checkFunCall(call.getName(), call.getArgs(), call.getLine(), call.getCol());
        } else if (stmt instanceof IfNode i){
            checkCond(i.getCond());
            checkBlock(i.getThenBlock(), currentReturnType);
            if (i.getElseBlock() != null){
                checkBlock(i.getElseBlock(), currentReturnType);
            }
        } else if (stmt instanceof WhileNode w){
            checkCond(w.getCond());
            checkBlock(w.getBody(), currentReturnType);
        } else if (stmt instanceof RepeatNode r){
            expectType(r.getCount(), Type.NUM, "repeat");
            checkBlock(r.getBody(), currentReturnType);
        } else if (stmt instanceof MoveNode m){
            expectType(m.getDistance(), Type.LENGTH, "move");
        } else if (stmt instanceof TurnNode t){
            expectType(t.getAngle(), Type.ANGLE, "turn");
        } else if (stmt instanceof PenSizeNode p){
            expectType(p.getSize(), Type.LENGTH, "pensize");
        } else if (stmt instanceof RootSizeNode rs){
            expectType(rs.getSize(), Type.LENGTH, "rootsize");
        } else if (stmt instanceof ColorNode c){
            var colName = c.getColor().toLowerCase();
            if (!VALID_COLORS.contains(colName) && !isHexColor(colName)){
                error(c.getLine(), c.getCol(), "colore non valido: '" + c.getColor() + "'");
            }
        } else if (stmt instanceof ReturnNode ret){
            checkReturn(ret, currentReturnType);
        }
    }

    private void expectType(ExprNode expr, Type expected, String stmtName){
        var actual = checkExpr(expr);
        if (actual != Type.ERROR && actual != expected){
            error(expr.getLine(), expr.getCol(),
                    "'" + stmtName + "' richiede un'espressione di tipo " + expected + ", trovato " + actual);
        }
    }

    private void checkReturn(ReturnNode ret, Type currentReturnType){
        var expr = ret.getExpr();
        if (currentReturnType == Type.VOID){
            if (expr != null) {
                checkExpr(expr);
                error(ret.getLine(), ret.getCol(),
                        "una funzione senza tipo di ritorno non può restituire un valore");
            }
        } else if (expr == null) {
            error(ret.getLine(), ret.getCol(),
                    "manca il valore di ritorno di tipo " + currentReturnType);
        } else {
            var exprType = checkExpr(expr);
            if (exprType != Type.ERROR && exprType != currentReturnType){
                error(ret.getLine(), ret.getCol(),
                        "tipo di ritorno errato: atteso " + currentReturnType + ", trovato " + exprType);
            }
        }
    }

    private Type checkCond(CondNode cond){
        var result = Type.ERROR;

        if (cond instanceof RelOpNode rel){
            var left = checkExpr(rel.getLeft());
            var right = checkExpr(rel.getRight());
            if (left != Type.ERROR && right != Type.ERROR){
                if (left == right){
                    result = Type.BOOL;
                } else {
                    error(rel.getLine(), rel.getCol(),
                            "impossibile confrontare " + left + " e " + right + " con '" + rel.getOp() + "'");
                }
            }
        } else if (cond instanceof LogicNode logic){
            var left = checkCond(logic.getLeft());
            var right = checkCond(logic.getRight());
            if (left == Type.BOOL && right == Type.BOOL){
                result = Type.BOOL;
            }
        } else if (cond instanceof NotNode n){
            result = checkCond(n.getOperand());
        }
        cond.setType(result);
        return result;
    }

    private Type checkExpr(ExprNode expr){
        var result = Type.ERROR;

        if (expr instanceof NumLitNode n){
            result = switch (n.getUnit()){
                case NONE -> Type.NUM;
                case PX, REM, CH -> Type.LENGTH;
                case DEG, RAD, TURN -> Type.ANGLE;
            };
        } else if (expr instanceof IdExprNode id){
            var t = symbols.lookupVar(id.getName());
            if (t == null) {
                error(id.getLine(), id.getCol(), "variabile '" + id.getName() + "' non dichiarata");
            } else {
                result = t;
            }
        } else if (expr instanceof UnaryOpNode u){
            result = checkExpr(u.getOperand());
        } else if (expr instanceof BinOpNode b){
            result = checkBinOp(b);
        } else if (expr instanceof FunCallNode call){
            var sig = checkFunCall(call.getName(), call.getArgs(), call.getLine(), call.getCol());
            if (sig != null) {
                if (sig.returnType() == Type.VOID){
                    error(call.getLine(), call.getCol(),
                            "la funzione '" + call.getName() + "' non restituisce un valore");
                } else {
                    result = sig.returnType();
                }
            }
        }

        expr.setType(result);
        return result;
    }

    private Type checkBinOp(BinOpNode b){
        var left = checkExpr(b.getLeft());
        var right = checkExpr(b.getRight());
        var op = b.getOp();

        if (left == Type.ERROR || right == Type.ERROR) return Type.ERROR;

        var res = switch (op){
            case "+", "-" -> left == right ? left : null;
            case "*" -> left == Type.NUM ? right : (right == Type.NUM ? left : null);
            case "/" -> right == Type.NUM ? left : (left == right ? Type.NUM : null);
            default -> null;
        };

        if (res == null){
            error(b.getLine(), b.getCol(), "impossibile applicare '" + op + "' tra " + left + " e " + right);
            return Type.ERROR;
        }
        return res;
    }

    private SymbolTable.FunSig checkFunCall(String name, List<ExprNode> args, int line, int col){
        var sig = symbols.lookupFunction(name);
        if (sig == null) {
            error(line, col, "funzione '" + name + "' non dichiarata");
            return null;
        }
        var params = sig.paramTypes();
        if (args.size() != params.size()){
            error(line, col,
                    "numero errato di argomenti per '" + name + "': attesi "
                            + params.size() + ", trovati " + args.size());
            return null;
        }
        for (int i = 0; i < args.size(); i++){
            var arg = args.get(i);
            var argType = checkExpr(arg);
            var expected = params.get(i);
            if (argType != Type.ERROR && argType != expected){
                error(arg.getLine(), arg.getCol(),
                        "tipo argomento " + (i + 1) + " errato per '" + name
                                + "': atteso " + expected + ", trovato " + argType);
            }
        }
        return sig;
    }

    // ---------- PASSATA 3: return garantiti e codice morto ----------

    private void checkReturns(ProgramNode program){
        for (var fn : program.getFunctions()){
            var definitelyReturns = checkSequenceReturns(fn.getBody().getItems());
            if (fn.getReturnType() != Type.VOID && !definitelyReturns){
                error(fn.getLine(), fn.getCol(),
                        "la funzione '" + fn.getName() + "' potrebbe non restituire un valore su tutti i percorsi");
            }
        }
    }

    private boolean checkSequenceReturns(List<?> items){
        var returned = false;
        for (var item : items){
            if (returned){
                var node = (ASTNode) item;
                error(node.getLine(), node.getCol(), "codice irraggiungibile dopo 'return'");
                break;
            }
            if (item instanceof StmtNode stmt && checkStmtReturns(stmt)){
                returned = true;
            }
        }
        return returned;
    }

    private boolean checkStmtReturns(StmtNode stmt){
        if (stmt instanceof ReturnNode){
            return true;
        } else if (stmt instanceof IfNode i) {
            var thenRet = checkSequenceReturns(i.getThenBlock().getStmts());
            var elseRet = i.getElseBlock() != null && checkSequenceReturns(i.getElseBlock().getStmts());
            return thenRet && elseRet;
        } else if (stmt instanceof WhileNode w){
            checkSequenceReturns(w.getBody().getStmts());
        } else if (stmt instanceof RepeatNode r){
            checkSequenceReturns(r.getBody().getStmts());
        }
        return false;
    }

    // ---------- Helper ----------

    private boolean isHexColor(String s){
        return s.matches("#[0-9a-f]{6}");
    }

    private void error(int line, int col, String message){
        errors.add(inputFile + ":" + line + ":" + col + ": errore semantico: " + message);
    }
}