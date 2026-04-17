import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// =====================================================================
//  ANALIZADOR SEMÁNTICO
//  - Verifica declaración de variables antes de uso
//  - Verifica compatibilidad de tipos
//  - Verifica constantes no se reasignen
//  - Usa tabla de símbolos con pila de ámbitos
// =====================================================================
class AnalizadorSemantico {

    private List<ErrorCompilador> errores;
    private Map<String, Simbolo> tablaSimbolos;
    private int siguienteDireccion;

    public AnalizadorSemantico() {
        errores = new ArrayList<>();
        tablaSimbolos = new HashMap<>();
        siguienteDireccion = 0;
    }

    public List<ErrorCompilador> getErrores() {
        return errores;
    }

    public Map<String, Simbolo> getTablaSimbolos() {
        return tablaSimbolos;
    }

    // ── Buscar variable en tabla de símbolos ────────────────────────
    private Simbolo buscarVariable(String nombre, int linea) {
        if (!tablaSimbolos.containsKey(nombre)) {
            errores.add(new ErrorCompilador("SEMÁNTICO",
                "Variable '" + nombre + "' no declarada", linea));
            return null;
        }
        return tablaSimbolos.get(nombre);
    }

    // ── Punto de entrada ────────────────────────────────────────────
    public void analizar(NodoAST nodo) {
        if (nodo == null) return;

        switch (nodo.tipo) {
            case "PROGRAMA":
                for (NodoAST hijo : nodo.hijos) {
                    analizar(hijo);
                }
                break;
            case "DECLARACION":
                analizarDeclaracion(nodo);
                break;
            case "ASIGNACION":
                analizarAsignacion(nodo);
                break;
            case "MOSTRAR":
                analizarExpresion(nodo.hijos.get(0));
                break;
            case "LEER":
                analizarLeer(nodo);
                break;
            case "VERIFICACION":
                analizarVerificacion(nodo);
                break;
            case "MIENTRAS":
                analizarExprLogica(nodo.hijos.get(0));
                analizarBloque(nodo.hijos.get(1));
                break;
            case "RECORRER":
                analizarRecorrer(nodo);
                break;
            case "EJECUTAR_HASTA":
                analizarBloque(nodo.hijos.get(0));
                analizarExprLogica(nodo.hijos.get(1));
                break;
            case "EVALUAR":
                analizarEvaluar(nodo);
                break;
            case "BLOQUE":
                analizarBloque(nodo);
                break;
        }
    }

    private void analizarBloque(NodoAST bloque) {
        for (NodoAST hijo : bloque.hijos) {
            analizar(hijo);
        }
    }

    // ── Leer ────────────────────────────────────────────────────────
    private void analizarLeer(NodoAST nodo) {
        String nombreVar = nodo.hijos.get(0).valor;
        Simbolo s = buscarVariable(nombreVar, nodo.linea);
        if (s != null) {
            if (s.esConstante) {
                errores.add(new ErrorCompilador("SEMÁNTICO",
                    "No se puede leer sobre la constante '" + nombreVar + "'", nodo.linea));
            }
            s.inicializado = true;
        }
    }

    // ── Recorrer ────────────────────────────────────────────────────
    private void analizarRecorrer(NodoAST nodo) {
        // hijo 0: variable, hijo 1: inicio, hijo 2: fin, hijo 3: bloque
        String nombreVar = nodo.hijos.get(0).valor;
        Simbolo s = buscarVariable(nombreVar, nodo.linea);
        if (s != null && !s.tipoDato.equals("Entero")) {
            errores.add(new ErrorCompilador("SEMÁNTICO",
                "Variable de Recorrer debe ser Entero, pero '" + nombreVar + "' es " + s.tipoDato,
                nodo.linea));
        }
        analizarExpresion(nodo.hijos.get(1));
        analizarExpresion(nodo.hijos.get(2));
        analizarBloque(nodo.hijos.get(3));
    }

    // ── Evaluar ─────────────────────────────────────────────────────
    private void analizarEvaluar(NodoAST nodo) {
        String nombreVar = nodo.hijos.get(0).valor;
        buscarVariable(nombreVar, nodo.linea);

        for (int i = 1; i < nodo.hijos.size(); i++) {
            NodoAST hijo = nodo.hijos.get(i);
            switch (hijo.tipo) {
                case "OPCION":
                    analizarExpresion(hijo.hijos.get(0));
                    analizarBloque(hijo.hijos.get(1));
                    break;
                case "POR_OMISION":
                    analizarBloque(hijo.hijos.get(0));
                    break;
            }
        }
    }

    // ── Declaración ─────────────────────────────────────────────────
    private void analizarDeclaracion(NodoAST nodo) {
        String nombreVar = nodo.hijos.get(0).valor;
        String tipoDato = nodo.valor;

        if (tablaSimbolos.containsKey(nombreVar)) {
            errores.add(new ErrorCompilador("SEMÁNTICO",
                "Variable '" + nombreVar + "' ya declarada previamente (linea "
                + tablaSimbolos.get(nombreVar).lineaDeclaracion + ")",
                nodo.linea));
            return;
        }

        Simbolo s = new Simbolo(nombreVar, tipoDato, nodo.esConstante, nodo.linea, siguienteDireccion);
        siguienteDireccion++;
        tablaSimbolos.put(nombreVar, s);

        // Si tiene inicialización (hijo 1)
        if (nodo.hijos.size() > 1) {
            String tipoExpr = analizarExpresion(nodo.hijos.get(1));
            verificarCompatibilidad(tipoDato, tipoExpr, nodo.linea);
            s.inicializado = true;
            nodo.hijos.get(0).tipoDato = tipoDato;
        }
    }

    // ── Asignación ──────────────────────────────────────────────────
    private void analizarAsignacion(NodoAST nodo) {
        String nombreVar = nodo.hijos.get(0).valor;
        Simbolo s = buscarVariable(nombreVar, nodo.linea);
        if (s == null) return;

        if (s.esConstante) {
            errores.add(new ErrorCompilador("SEMÁNTICO",
                "No se puede modificar la constante '" + nombreVar + "'", nodo.linea));
            return;
        }

        String tipoExpr = analizarExpresion(nodo.hijos.get(1));
        verificarCompatibilidad(s.tipoDato, tipoExpr, nodo.linea);
        s.inicializado = true;
    }

    // ── Verificar compatibilidad de tipos ───────────────────────────
    private void verificarCompatibilidad(String tipoEsperado, String tipoReal, int linea) {
        if (tipoEsperado == null || tipoReal == null) return;
        if (tipoEsperado.equals(tipoReal)) return;

        // Decimal puede recibir Entero (promoción)
        if (tipoEsperado.equals("Decimal") && tipoReal.equals("Entero")) return;

        errores.add(new ErrorCompilador("SEMÁNTICO",
            "Tipo incompatible: se esperaba " + tipoEsperado + " pero se obtuvo " + tipoReal,
            linea));
    }

    private void analizarVerificacion(NodoAST nodo) {
        analizarExprLogica(nodo.hijos.get(0)); // condición
        analizarBloque(nodo.hijos.get(1)); // bloque verdadero
        if (nodo.hijos.size() > 2) {
            analizarBloque(nodo.hijos.get(2)); // bloque falso
        }
    }

    private void analizarExprLogica(NodoAST nodo) {
        switch (nodo.tipo) {
            case "NEGACION":
                analizarExprLogica(nodo.hijos.get(0));
                break;
            case "EXPR_LOG":
                analizarExprLogica(nodo.hijos.get(0));
                analizarExprLogica(nodo.hijos.get(1));
                break;
            case "EXPR_REL":
                String tipoIzq = analizarExpresion(nodo.hijos.get(0));
                String tipoDer = analizarExpresion(nodo.hijos.get(1));
                if (tipoIzq != null && tipoDer != null) {
                    if (tipoIzq.equals("Cadena") || tipoDer.equals("Cadena")) {
                        errores.add(new ErrorCompilador("SEMÁNTICO",
                            "No se pueden comparar cadenas con operadores relacionales",
                            nodo.linea));
                    }
                }
                break;
            default:
                // Si es una expresión simple como una variable como condición
                analizarExpresion(nodo);
                break;
        }
    }

    // ── Analizar expresión (retorna tipo inferido) ──────────────────
    private String analizarExpresion(NodoAST nodo) {
        if (nodo == null) return null;

        switch (nodo.tipo) {
            case "NUMERO":
                nodo.tipoDato = "Entero";
                return "Entero";
            case "DECIMAL_LIT":
                nodo.tipoDato = "Decimal";
                return "Decimal";
            case "CADENA":
                nodo.tipoDato = "Cadena";
                return "Cadena";
            case "IDENTIFICADOR":
                return analizarIdentificador(nodo);
            case "EXPR_BIN":
                return analizarExprBinaria(nodo);
            default:
                return null;
        }
    }

    private String analizarIdentificador(NodoAST nodo) {
        Simbolo s = buscarVariable(nodo.valor, nodo.linea);
        if (s == null) return null;
        nodo.tipoDato = s.tipoDato;
        return s.tipoDato;
    }

    private String analizarExprBinaria(NodoAST nodo) {
        String tipoIzq = analizarExpresion(nodo.hijos.get(0));
        String tipoDer = analizarExpresion(nodo.hijos.get(1));

        if (tipoIzq == null || tipoDer == null) return null;

        // Cadena + Cadena = concatenación, Cadena + otro = concatenación
        if (nodo.valor.equals("+")) {
            if (tipoIzq.equals("Cadena") || tipoDer.equals("Cadena")) {
                nodo.tipoDato = "Cadena";
                return "Cadena";
            }
        }

        // Verificar que no se usen cadenas con -, *, /
        if (!nodo.valor.equals("+")) {
            if (tipoIzq.equals("Cadena") || tipoDer.equals("Cadena")) {
                errores.add(new ErrorCompilador("SEMÁNTICO",
                    "Operacion '" + nodo.valor + "' no valida con cadenas", nodo.linea));
                return null;
            }
        }

        // Si alguno es Decimal, resultado es Decimal
        if (tipoIzq.equals("Decimal") || tipoDer.equals("Decimal")) {
            nodo.tipoDato = "Decimal";
            return "Decimal";
        }

        nodo.tipoDato = "Entero";
        return "Entero";
    }
}
