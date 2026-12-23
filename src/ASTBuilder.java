import ast.*;
import org.antlr.v4.runtime.Token;
import java.util.ArrayList;
import java.util.List;


public class ASTBuilder extends TartaLangBaseVisitor<ASTNode> {

    private int line(Token t) {
        return t.getLine();
    }

    private int col(Token t) {
        return t.getCharPositionInLine() + 1;
    }

    private Type parseType(String text) {
        return switch (text) {
            case "num" -> Type.NUM;
            case "length" -> Type.LENGTH;
            case "angle" -> Type.ANGLE;
            default -> Type.ERROR;
        };
    }

    private NumLitNode parseNum(String raw, int line, int col) {
        Unit unit = Unit.NONE;
        String numPart = raw;

        if (raw.endsWith("turn")) {
            unit = Unit.TURN;
            numPart = raw.substring(0, raw.length() - 4);
        } else if (raw.endsWith("rem")) {
            unit = Unit.REM;
            numPart = raw.substring(0, raw.length() - 3);
        } else if (raw.endsWith("deg")) {
            unit = Unit.DEG;
            numPart = raw.substring(0, raw.length() - 3);
        } else if (raw.endsWith("rad")) {
            unit = Unit.RAD;
            numPart = raw.substring(0, raw.length() - 3);
        } else if (raw.endsWith("px")) {
            unit = Unit.PX;
            numPart = raw.substring(0, raw.length() - 2);
        } else if (raw.endsWith("ch")) {
            unit = Unit.CH;
            numPart = raw.substring(0, raw.length() - 2);
        }

        double value = Double.parseDouble(numPart);
        return new NumLitNode(value, unit, line, col);
    }

    private List<ExprNode> buildArgs(TartaLangParser.ArgsContext ctx) {
        List<ExprNode> args = new ArrayList<>();
        if (ctx != null) {
            for (TartaLangParser.ExprContext e : ctx.expr()) {
                args.add((ExprNode) visit(e));
            }
        }
        return args;
    }

    // ---- Programma, funzioni, parametri, body, block ----

    @Override
    public ProgramNode visitProgram(TartaLangParser.ProgramContext ctx){
        List<FunNode> functions = new ArrayList<>();
        for (int i = 0; i < ctx.function().size(); i++){
            functions.add((FunNode) visit(ctx.function(i)));
        }
        Token start = ctx.getStart();
        return new ProgramNode(functions, line(start), col(start));
    }


    @Override
    public FunNode visitFunction(TartaLangParser.FunctionContext ctx){
        var name = ctx.ID().getText();
        List<ParamNode> params = new ArrayList<>();
        if (ctx.params() != null){
            var types = ctx.params().type();
            var ids = ctx.params().ID();
            for (int i = 0; i < types.size(); i++){
                Token t = types.get(i).getStart();
                params.add(new ParamNode(parseType(types.get(i).getText()), ids.get(i).getText(), line(t), col(t)));
            }
        }
        var returnType = (ctx.type() != null) ? parseType(ctx.type().getText()) : Type.VOID;
        var body = (BodyNode) visit(ctx.body());
        Token start = ctx.getStart();
        return new FunNode(name, params, returnType, body, line(start), col(start));
    }

    @Override
    public BodyNode visitBody(TartaLangParser.BodyContext ctx){
        List<BodyItem> items = new ArrayList<>();
        for (int i = 0; i < ctx.getChildCount(); i++){
            var child = ctx.getChild(i);
            if (child instanceof TartaLangParser.VarDeclContext || child instanceof TartaLangParser.StmtContext){
                items.add((BodyItem) visit(child));
            }
        }
        Token start = ctx.getStart();
        return new BodyNode(items, line(start), col(start));
    }

    @Override
    public BlockNode visitBlock(TartaLangParser.BlockContext ctx){
        List<StmtNode> stmts = new ArrayList<>();
        for (int i = 0; i < ctx.stmt().size(); i++){
            stmts.add((StmtNode) visit(ctx.stmt(i)));
        }
        Token start = ctx.getStart();
        return new BlockNode(stmts, line(start), col(start));
    }

    @Override
    public VarDeclNode visitVarDecl(TartaLangParser.VarDeclContext ctx){
        var type = parseType(ctx.type().getText());
        var name = ctx.ID().getText();
        var init = (ExprNode) visit(ctx.expr());
        Token start = ctx.getStart();
        return new VarDeclNode(type, name, init, line(start), col(start));
    }

    // ---- Statement (stmt) ----

    @Override
    public AssignNode visitAssignStmt(TartaLangParser.AssignStmtContext ctx){
        var name = ctx.ID().getText();
        var init = (ExprNode) visit(ctx.expr());
        Token start = ctx.getStart();
        return new AssignNode(name, init, line(start), col(start));
    }

    @Override
    public CallStmtNode visitCallStmt(TartaLangParser.CallStmtContext ctx){
        Token start = ctx.getStart();
        var name = ctx.ID().getText();
        var args = buildArgs(ctx.args());
        return new CallStmtNode(name, args, line(start), col(start));
    }

    @Override
    public IfNode visitIfStmt(TartaLangParser.IfStmtContext ctx){
        var cond = (CondNode) visit(ctx.cond());
        var thenBlock = (BlockNode) visit(ctx.block(0));
        var elseBlock = (ctx.block().size() > 1) ? (BlockNode) visit(ctx.block(1)) : null;
        Token start = ctx.getStart();
        return new IfNode(cond, thenBlock, elseBlock, line(start), col(start));
    }

    @Override
    public WhileNode visitWhileStmt(TartaLangParser.WhileStmtContext ctx){
        var cond = (CondNode) visit(ctx.cond());
        var block = (BlockNode) visit(ctx.block());
        Token start = ctx.getStart();
        return new WhileNode(cond, block, line(start), col(start));
    }

    @Override
    public RepeatNode visitRepeatStmt(TartaLangParser.RepeatStmtContext ctx){
        var expr = (ExprNode) visit(ctx.expr());
        var block = (BlockNode) visit(ctx.block());
        Token start = ctx.getStart();
        return new RepeatNode(expr, block, line(start), col(start));
    }

    @Override
    public MoveNode visitMoveStmt(TartaLangParser.MoveStmtContext ctx){
        var dir = ctx.getChild(1).getText(); // "forward" o "back"
        var expr = (ExprNode) visit(ctx.expr());
        Token start = ctx.getStart();
        return new MoveNode(dir, expr, line(start), col(start));
    }

    @Override
    public TurnNode visitTurnStmt(TartaLangParser.TurnStmtContext ctx){
        var dir = ctx.getChild(1).getText(); // "right" o "left"
        var expr = (ExprNode) visit(ctx.expr());
        Token start = ctx.getStart();
        return new TurnNode(dir, expr, line(start), col(start));
    }

    @Override
    public ColorNode visitColorStmt(TartaLangParser.ColorStmtContext ctx){
        var raw = ctx.STRING().getText();
        var color = raw.substring(1, raw.length() - 1); // rimuove le virgolette
        Token start = ctx.getStart();
        return new ColorNode(color, line(start), col(start));
    }

    @Override
    public PenNode visitPenStmt(TartaLangParser.PenStmtContext ctx){
        var down = ctx.getChild(0).getText().equals("pendown");
        Token start = ctx.getStart();
        return new PenNode(down, line(start), col(start));
    }

    @Override
    public PenSizeNode visitPenSizeStmt(TartaLangParser.PenSizeStmtContext ctx){
        var expr = (ExprNode) visit(ctx.expr());
        Token start = ctx.getStart();
        return new PenSizeNode(expr, line(start), col(start));
    }

    @Override
    public RootSizeNode visitRootSizeStmt(TartaLangParser.RootSizeStmtContext ctx){
        var expr = (ExprNode) visit(ctx.expr());
        Token start = ctx.getStart();
        return new RootSizeNode(expr, line(start), col(start));
    }

    @Override
    public ReturnNode visitReturnStmt(TartaLangParser.ReturnStmtContext ctx){
        var expr = (ctx.expr() != null) ? (ExprNode) visit(ctx.expr()) : null;
        Token start = ctx.getStart();
        return new ReturnNode(expr, line(start), col(start));
    }

    // ---- Condizioni (cond) ----

    @Override
    public CondNode visitCond(TartaLangParser.CondContext ctx){
        var left = (CondNode) visit(ctx.andCond(0));
        for (int i = 1; i < ctx.andCond().size(); i++) {
            var right = (CondNode) visit(ctx.andCond(i));
            Token op = ctx.andCond(i).getStart();
            left = new LogicNode("||", left, right, line(op), col(op));
        }
        return left;
    }

    @Override
    public CondNode visitAndCond(TartaLangParser.AndCondContext ctx){
        var left = (CondNode) visit(ctx.notCond(0));
        for (int i = 1; i < ctx.notCond().size(); i++) {
            var right = (CondNode) visit(ctx.notCond(i));
            Token op = ctx.notCond(i).getStart();
            left = new LogicNode("&&", left, right, line(op), col(op));
        }
        return left;
    }

    @Override
    public NotNode visitNotExpr(TartaLangParser.NotExprContext ctx){
        var cond = (CondNode) visit(ctx.notCond());
        Token start = ctx.getStart();
        return new NotNode(cond, line(start), col(start));
    }

    @Override
    public CondNode visitParenCond(TartaLangParser.ParenCondContext ctx){
        return (CondNode) visit(ctx.cond());
    }

    @Override
    public RelOpNode visitRelCond(TartaLangParser.RelCondContext ctx){
        var left = (ExprNode) visit(ctx.expr(0));
        var right = (ExprNode) visit(ctx.expr(1));
        var relop = ctx.relop().getText();
        Token op = ctx.relop().getStart();
        return new RelOpNode(relop, left, right, line(op), col(op));
    }

    // ---- Espressioni (expr) ----

    @Override
    public ExprNode visitExpr(TartaLangParser.ExprContext ctx){
        var left = (ExprNode) visit(ctx.term(0));
        for (int i = 1; i < ctx.term().size(); i++) {
            var op = ctx.getChild(2 * i - 1).getText(); // '+' o '-'
            var right = (ExprNode) visit(ctx.term(i));
            Token t = ctx.term(i).getStart();
            left = new BinOpNode(left, op, right, line(t), col(t));
        }
        return left;
    }

    @Override
    public ExprNode visitTerm(TartaLangParser.TermContext ctx){
        var left = (ExprNode) visit(ctx.unary(0));
        for (int i = 1; i < ctx.unary().size(); i++) {
            var op = ctx.getChild(2 * i - 1).getText(); // '*' o '/'
            var right = (ExprNode) visit(ctx.unary(i));
            Token t = ctx.unary(i).getStart();
            left = new BinOpNode(left, op, right, line(t), col(t));
        }
        return left;
    }

    @Override
    public UnaryOpNode visitNegExpr(TartaLangParser.NegExprContext ctx){
        var unary = (ExprNode) visit(ctx.unary());
        Token start = ctx.getStart();
        return new UnaryOpNode("-", unary, line(start), col(start));
    }

    @Override
    public ExprNode visitUnaryPrimary(TartaLangParser.UnaryPrimaryContext ctx){
        return (ExprNode) visit(ctx.primary());
    }

    @Override
    public NumLitNode visitNumExpr(TartaLangParser.NumExprContext ctx){
        var num = ctx.NUM().getText();
        Token start = ctx.getStart();
        return parseNum(num, line(start), col(start));
    }

    @Override
    public IdExprNode visitIdExpr(TartaLangParser.IdExprContext ctx){
        var id = ctx.ID().getText();
        Token start = ctx.getStart();
        return new IdExprNode(id, line(start), col(start));
    }

    @Override
    public FunCallNode visitFunCallExpr(TartaLangParser.FunCallExprContext ctx){
        var id = ctx.ID().getText();
        var args = buildArgs(ctx.args());
        Token start = ctx.getStart();
        return new FunCallNode(id, args, line(start), col(start));
    }

    @Override
    public ExprNode visitParenExpr(TartaLangParser.ParenExprContext ctx){
        return (ExprNode) visit(ctx.expr());
    }
}