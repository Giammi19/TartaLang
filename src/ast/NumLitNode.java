package ast;

public class NumLitNode extends ExprNode{
    private final double value;
    private final Unit unit;

    public NumLitNode(double value, Unit unit, int line, int col){
        super(line, col);
        this.value = value;
        this.unit = unit;
    }

    public double getValue(){
        return value;
    }

    public Unit getUnit(){
        return unit;
    }
}
