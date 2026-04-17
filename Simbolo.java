// =====================================================================
//  SÍMBOLO - Entrada en la tabla de símbolos
// =====================================================================
class Simbolo {
    String nombre;
    String tipoDato;    // "Entero", "Decimal", "Cadena"
    boolean esConstante;
    boolean inicializado;
    int lineaDeclaracion;
    int direccion;

    public Simbolo(String nombre, String tipoDato, boolean esConstante, int lineaDecl, int direccion) {
        this.nombre = nombre;
        this.tipoDato = tipoDato;
        this.esConstante = esConstante;
        this.inicializado = false;
        this.lineaDeclaracion = lineaDecl;
        this.direccion = direccion;
    }
}
