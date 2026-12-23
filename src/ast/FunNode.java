package ast;

import java.util.List;

public class FunNode extends ASTNode {
    private final String name;
    private final List<ParamNode> params;
    private final Type returnType;
    private final BodyNode body;

    public FunNode(String name, List<ParamNode> params, Type returnType, BodyNode body, int line, int col) {
        super(line, col);
        this.name = name;
        this.params = params;
        this.returnType = returnType;
        this.body = body;
    }

    public String getName() {
        return name;
    }

    public List<ParamNode> getParams() {
        return params;
    }

    public Type getReturnType() {
        return returnType;
    }

    public BodyNode getBody() {
        return body;
    }
}