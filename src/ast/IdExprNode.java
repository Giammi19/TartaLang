package ast;

public class IdExprNode extends ExprNode{
    private final String name;

    public IdExprNode(String name, int line, int col){
        super(line, col);
        this.name = name;
    }

    public String getName(){
        return name;
    }
}