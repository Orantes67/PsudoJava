import java.util.ArrayList;
import java.util.List;

// =====================================================================
//  NODOS DEL AST (Árbol Sintáctico Abstracto)
// =====================================================================
class NodoAST {
    String tipo;       // "PROGRAMA", "DECLARACION", "ASIGNACION", "MOSTRAR",
                       // "VERIFICACION", "MIENTRAS", "RECORRER", "EJECUTAR_HASTA",
                       // "EVALUAR", "OPCION", "POR_OMISION",
                       // "EXPR_BIN", "EXPR_REL", "EXPR_LOG", "NEGACION",
                       // "NUMERO", "DECIMAL", "CADENA", "IDENTIFICADOR"
    String valor;      // operador, nombre, valor literal
    String tipoDato;   // para semántico: "Entero", "Decimal", "Cadena"
    boolean esConstante;
    List<NodoAST> hijos;
    int linea;

    public NodoAST(String tipo, String valor, int linea) {
        this.tipo = tipo;
        this.valor = valor;
        this.linea = linea;
        this.hijos = new ArrayList<>();
        this.esConstante = false;
    }

    public void agregarHijo(NodoAST hijo) {
        hijos.add(hijo);
    }
}
