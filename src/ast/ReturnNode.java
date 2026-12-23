package ast;

public class ReturnNode extends StmtNode{
    private final ExprNode expr;

    public ReturnNode(ExprNode expr, int line, int col){
        super(line, col);
        this.expr = expr;
    }

    public ExprNode getExpr(){
        return expr;
    }
}