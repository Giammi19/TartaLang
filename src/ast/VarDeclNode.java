package ast;

public class VarDeclNode extends ASTNode implements BodyItem{
    private final Type type;
    private final String name;
    private final ExprNode init;

    public VarDeclNode(Type type, String name, ExprNode init, int line, int col){
        super(line, col);
        this.type = type;
        this.name = name;
        this.init = init;
    }

    public Type getType(){
        return type;
    }

    public String getName(){
        return name;
    }

    public ExprNode getInit(){
        return init;
    }
}
