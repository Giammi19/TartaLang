import ast.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SymbolTable{
    public record FunSig(List<Type> paramTypes, Type returnType){} //contiene già costruttore e getter

    private final Map<String, FunSig> functions = new HashMap<>();
    private final Map<String, Type> locals = new HashMap<>();

    public boolean addFunction(String name, List<Type> paramTypes, Type returnType){
        if (functions.containsKey(name)){
            return false;
        }
        functions.put(name, new FunSig(paramTypes, returnType));
        return true;
    }

    public FunSig lookupFunction(String name){
        return functions.get(name);//gli do il name che è String sinistra di map e restituisce quello a destra
    }

    public void resetLocalScope(){
        locals.clear();
    }

    public boolean addVar(String name, Type type){
        if (locals.containsKey(name)){
            return false;
        }
        locals.put(name, type);
        return true;
    }

    public Type lookupVar(String name){
        return locals.get(name);
    }
}