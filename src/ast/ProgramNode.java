package ast;

import java.util.List;

public class ProgramNode extends ASTNode{
    private final List<FunNode> functions;

    public ProgramNode(List<FunNode> functions, int line, int col){
        super(line, col);
        this.functions = functions;
    }

    public List<FunNode> getFunctions(){
        return functions;
    }
}