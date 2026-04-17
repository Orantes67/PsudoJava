import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// =====================================================================
//  GENERADOR DE CÓDIGO INTERMEDIO Y CÓDIGO OBJETO
//  - Código intermedio: Cuádruplas (operador, arg1, arg2, resultado)
//  - Código objeto: Código de Tres Direcciones (C3D)
// =====================================================================
class GeneradorCodigo {

    private List<Cuadrupla> cuadruplas;
    private List<String> codigoObjeto;
    private int contadorTemp;
    private int contadorEtiqueta;
    private Map<String, Simbolo> tablaSimbolos;

    public GeneradorCodigo(Map<String, Simbolo> tablaSimbolos) {
        this.cuadruplas = new ArrayList<>();
        this.codigoObjeto = new ArrayList<>();
        this.contadorTemp = 1;
        this.contadorEtiqueta = 1;
        this.tablaSimbolos = tablaSimbolos;
    }

    public List<Cuadrupla> getCuadruplas() {
        return cuadruplas;
    }

    public List<String> getCodigoObjeto() {
        return codigoObjeto;
    }

    private String nuevaTemp() {
        return "t" + contadorTemp++;
    }

    private String nuevaEtiqueta() {
        return "L" + contadorEtiqueta++;
    }

    private void emitirCuadrupla(String op, String a1, String a2, String res) {
        cuadruplas.add(new Cuadrupla(cuadruplas.size() + 1, op, a1, a2, res));
    }

    private void emitirObjeto(String instruccion) {
        codigoObjeto.add(instruccion);
    }

    // ── Generar código a partir del AST ─────────────────────────────
    public void generar(NodoAST nodo) {
        if (nodo == null) return;

        switch (nodo.tipo) {
            case "PROGRAMA":
                for (NodoAST hijo : nodo.hijos) {
                    generar(hijo);
                }
                break;
            case "DECLARACION":     generarDeclaracion(nodo); break;
            case "ASIGNACION":      generarAsignacion(nodo); break;
            case "MOSTRAR":         generarMostrar(nodo); break;
            case "LEER":            generarLeer(nodo); break;
            case "VERIFICACION":    generarVerificacion(nodo); break;
            case "MIENTRAS":        generarMientras(nodo); break;
            case "RECORRER":        generarRecorrer(nodo); break;
            case "EJECUTAR_HASTA":  generarEjecutarHasta(nodo); break;
            case "EVALUAR":         generarEvaluar(nodo); break;
        }
    }

    private void generarDeclaracion(NodoAST nodo) {
        String nombre = nodo.hijos.get(0).valor;
        emitirCuadrupla("DECL", nodo.valor, "", nombre);

        switch (nodo.valor) {
            case "Entero":  emitirObjeto(nombre + " = 0"); break;
            case "Decimal": emitirObjeto(nombre + " = 0.0"); break;
            default:        emitirObjeto(nombre + " = \"\""); break;
        }

        if (nodo.hijos.size() > 1) {
            String temp = generarExpresion(nodo.hijos.get(1));
            emitirCuadrupla("=", temp, "", nombre);
            emitirObjeto(nombre + " = " + temp);
        }
    }

    private void generarAsignacion(NodoAST nodo) {
        String nombre = nodo.hijos.get(0).valor;
        String temp = generarExpresion(nodo.hijos.get(1));
        emitirCuadrupla("=", temp, "", nombre);
        emitirObjeto(nombre + " = " + temp);
    }

    private void generarMostrar(NodoAST nodo) {
        String temp = generarExpresion(nodo.hijos.get(0));
        emitirCuadrupla("PRINT", temp, "", "");
        emitirObjeto("PARAM " + temp);
        emitirObjeto("CALL println");
    }

    private void generarLeer(NodoAST nodo) {
        String nombre = nodo.hijos.get(0).valor;
        emitirCuadrupla("READ", "", "", nombre);
        emitirObjeto("CALL leer");
        emitirObjeto(nombre + " = retorno");
    }

    // ── IF-ELSE ─────────────────────────────────────────────────────
    private void generarVerificacion(NodoAST nodo) {
        String etqTrue = nuevaEtiqueta();
        String etqFalse = nuevaEtiqueta();
        String etqFin = nuevaEtiqueta();

        String condTemp = generarCondicion(nodo.hijos.get(0));

        emitirCuadrupla("IF_TRUE", condTemp, "", etqTrue);
        emitirObjeto("IF " + condTemp + " GOTO " + etqTrue);

        emitirCuadrupla("GOTO", "", "", etqFalse);
        emitirObjeto("GOTO " + etqFalse);

        emitirEtiqueta(etqTrue);
        generarBloque(nodo.hijos.get(1));

        if (nodo.hijos.size() > 2) {
            emitirCuadrupla("GOTO", "", "", etqFin);
            emitirObjeto("GOTO " + etqFin);
        }

        emitirEtiqueta(etqFalse);

        if (nodo.hijos.size() > 2) {
            generarBloque(nodo.hijos.get(2));
            emitirEtiqueta(etqFin);
        }
    }

    // ── WHILE ───────────────────────────────────────────────────────
    private void generarMientras(NodoAST nodo) {
        String etqInicio = nuevaEtiqueta();
        String etqFin = nuevaEtiqueta();

        emitirEtiqueta(etqInicio);

        String condTemp = generarCondicion(nodo.hijos.get(0));

        emitirCuadrupla("IF_FALSE", condTemp, "", etqFin);
        emitirObjeto("IF " + condTemp + " == 0 GOTO " + etqFin);

        generarBloque(nodo.hijos.get(1));

        emitirCuadrupla("GOTO", "", "", etqInicio);
        emitirObjeto("GOTO " + etqInicio);

        emitirEtiqueta(etqFin);
    }

    // ── FOR ─────────────────────────────────────────────────────────
    private void generarRecorrer(NodoAST nodo) {
        String variable = nodo.hijos.get(0).valor;
        String inicio = generarExpresion(nodo.hijos.get(1));
        String fin = generarExpresion(nodo.hijos.get(2));

        emitirCuadrupla("=", inicio, "", variable);
        emitirObjeto(variable + " = " + inicio);

        String etqInicio = nuevaEtiqueta();
        String etqFin = nuevaEtiqueta();

        emitirEtiqueta(etqInicio);

        String condTemp = nuevaTemp();
        emitirCuadrupla(">", variable, fin, condTemp);
        emitirObjeto(condTemp + " = " + variable + " > " + fin);

        emitirCuadrupla("IF_TRUE", condTemp, "", etqFin);
        emitirObjeto("IF " + condTemp + " GOTO " + etqFin);

        generarBloque(nodo.hijos.get(3));

        String incTemp = nuevaTemp();
        emitirCuadrupla("+", variable, "1", incTemp);
        emitirObjeto(incTemp + " = " + variable + " + 1");
        emitirCuadrupla("=", incTemp, "", variable);
        emitirObjeto(variable + " = " + incTemp);

        emitirCuadrupla("GOTO", "", "", etqInicio);
        emitirObjeto("GOTO " + etqInicio);

        emitirEtiqueta(etqFin);
    }

    // ── DO-WHILE ────────────────────────────────────────────────────
    private void generarEjecutarHasta(NodoAST nodo) {
        String etqInicio = nuevaEtiqueta();

        emitirEtiqueta(etqInicio);
        generarBloque(nodo.hijos.get(0));

        String condTemp = generarCondicion(nodo.hijos.get(1));
        emitirCuadrupla("IF_FALSE", condTemp, "", etqInicio);
        emitirObjeto("IF " + condTemp + " == 0 GOTO " + etqInicio);
    }

    // ── SWITCH (Evaluar) ────────────────────────────────────────────
    private void generarEvaluar(NodoAST nodo) {
        String variable = nodo.hijos.get(0).valor;
        String etqFin = nuevaEtiqueta();
        List<String> etiquetasOpciones = new ArrayList<>();

        // Generar comparaciones para cada opción
        for (int i = 1; i < nodo.hijos.size(); i++) {
            NodoAST hijo = nodo.hijos.get(i);
            if (hijo.tipo.equals("OPCION")) {
                String etqOpcion = nuevaEtiqueta();
                etiquetasOpciones.add(etqOpcion);
                String valorTemp = generarExpresion(hijo.hijos.get(0));
                String cmpTemp = nuevaTemp();
                emitirCuadrupla("==", variable, valorTemp, cmpTemp);
                emitirObjeto(cmpTemp + " = " + variable + " == " + valorTemp);
                emitirCuadrupla("IF_TRUE", cmpTemp, "", etqOpcion);
                emitirObjeto("IF " + cmpTemp + " GOTO " + etqOpcion);
            }
        }

        // Buscar PorOmision
        String etqDefecto = null;
        for (NodoAST hijo : nodo.hijos) {
            if (hijo.tipo.equals("POR_OMISION")) {
                etqDefecto = nuevaEtiqueta();
                emitirCuadrupla("GOTO", "", "", etqDefecto);
                emitirObjeto("GOTO " + etqDefecto);
            }
        }

        if (etqDefecto == null) {
            emitirCuadrupla("GOTO", "", "", etqFin);
            emitirObjeto("GOTO " + etqFin);
        }

        // Generar bloques de opciones
        int idxEtq = 0;
        for (int i = 1; i < nodo.hijos.size(); i++) {
            NodoAST hijo = nodo.hijos.get(i);
            if (hijo.tipo.equals("OPCION")) {
                String etq = etiquetasOpciones.get(idxEtq);
                emitirEtiqueta(etq);
                generarBloque(hijo.hijos.get(1));
                emitirCuadrupla("GOTO", "", "", etqFin);
                emitirObjeto("GOTO " + etqFin);
                idxEtq++;
            }
            if (hijo.tipo.equals("POR_OMISION")) {
                emitirEtiqueta(etqDefecto);
                generarBloque(hijo.hijos.get(0));
            }
        }

        emitirEtiqueta(etqFin);
    }

    // ── Emitir etiqueta (cuádrupla + C3D) ───────────────────────────
    private void emitirEtiqueta(String etiqueta) {
        emitirCuadrupla("LABEL", "", "", etiqueta);
        emitirObjeto(etiqueta + ":");
    }

    private void generarBloque(NodoAST bloque) {
        for (NodoAST hijo : bloque.hijos) {
            generar(hijo);
        }
    }

    // ── Generar expresiones aritméticas (C3D) ───────────────────────
    private String generarExpresion(NodoAST nodo) {
        switch (nodo.tipo) {
            case "NUMERO":
            case "DECIMAL_LIT":
                return nodo.valor;
            case "CADENA":
                return "\"" + nodo.valor + "\"";
            case "IDENTIFICADOR":
                return nodo.valor;
            case "EXPR_BIN":
                String izq = generarExpresion(nodo.hijos.get(0));
                String der = generarExpresion(nodo.hijos.get(1));
                String temp = nuevaTemp();
                emitirCuadrupla(nodo.valor, izq, der, temp);
                emitirObjeto(temp + " = " + izq + " " + nodo.valor + " " + der);
                return temp;
            default:
                return nodo.valor;
        }
    }

    // ── Generar condiciones (C3D) ───────────────────────────────────
    private String generarCondicion(NodoAST nodo) {
        switch (nodo.tipo) {
            case "EXPR_REL": {
                String izq = generarExpresion(nodo.hijos.get(0));
                String der = generarExpresion(nodo.hijos.get(1));
                String temp = nuevaTemp();
                emitirCuadrupla(nodo.valor, izq, der, temp);
                emitirObjeto(temp + " = " + izq + " " + nodo.valor + " " + der);
                return temp;
            }
            case "EXPR_LOG": {
                String izq = generarCondicion(nodo.hijos.get(0));
                String der = generarCondicion(nodo.hijos.get(1));
                String temp = nuevaTemp();
                if (nodo.valor.equals("y")) {
                    emitirCuadrupla("AND", izq, der, temp);
                    emitirObjeto(temp + " = " + izq + " AND " + der);
                } else {
                    emitirCuadrupla("OR", izq, der, temp);
                    emitirObjeto(temp + " = " + izq + " OR " + der);
                }
                return temp;
            }
            case "NEGACION": {
                String operando = generarCondicion(nodo.hijos.get(0));
                String temp = nuevaTemp();
                emitirCuadrupla("NOT", operando, "", temp);
                emitirObjeto(temp + " = NOT " + operando);
                return temp;
            }
            default:
                return generarExpresion(nodo);
        }
    }
}
