package ast;

public class AssignNode extends StmtNode{
    private final String name;
    private final ExprNode expr;

    public AssignNode(String name, ExprNode expr, int line, int col){
        super(line, col);
        this.name = name;
        this.expr = expr;
    }

    public String getName(){
        return name;
    }

    public ExprNode getExpr(){
        return expr;
    }
}
