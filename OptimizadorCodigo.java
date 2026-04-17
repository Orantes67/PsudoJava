import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

// =====================================================================
//  OPTIMIZADOR DE CODIGO INTERMEDIO
//
//  Aplica las siguientes tecnicas sobre las cuadruplas:
//    1. Plegado de constantes (Constant Folding)
//         Ej:  +, 2, 3, t1   ->   =, 5, , t1
//
//    2. Propagacion de constantes (Constant Propagation)
//         Ej:  =, 5, , t1     ->   (recordar t1 = 5)
//              +, t1, 3, t2   ->   +, 5, 3, t2  (luego folding -> 8)
//
//    3. Simplificaciones algebraicas
//         Ej:  +, x, 0, t1   ->   =, x, , t1
//              *, x, 1, t1   ->   =, x, , t1
//              *, x, 0, t1   ->   =, 0, , t1
//
//    4. Eliminacion de saltos redundantes
//         Ej:  GOTO, , , L3   y luego inmediatamente   LABEL, , , L3
//              -> se elimina el GOTO
//
//    5. Eliminacion de codigo muerto
//         Asignaciones a temporales que nunca se vuelven a leer.
//
//  Las optimizaciones se aplican iterativamente hasta llegar a un
//  punto fijo (cuando una pasada completa ya no produce cambios).
// =====================================================================
class OptimizadorCodigo {

    private List<String> reporte;
    private int totalOptimizaciones;
    private List<String> codigoObjetoOptimizado;

    public OptimizadorCodigo() {
        this.reporte = new ArrayList<>();
        this.totalOptimizaciones = 0;
        this.codigoObjetoOptimizado = new ArrayList<>();
    }

    public List<String> getReporte() {
        return reporte;
    }

    public int getTotalOptimizaciones() {
        return totalOptimizaciones;
    }

    public List<String> getCodigoObjetoOptimizado() {
        return codigoObjetoOptimizado;
    }

    // ── Punto de entrada ────────────────────────────────────────────
    public List<Cuadrupla> optimizar(List<Cuadrupla> originales) {
        // Hacer copia profunda para no mutar las cuadruplas originales
        List<Cuadrupla> cuads = new ArrayList<>();
        for (Cuadrupla c : originales) {
            cuads.add(new Cuadrupla(c.id, c.operador, c.arg1, c.arg2, c.resultado));
        }

        // Iterar hasta punto fijo (con limite de seguridad)
        boolean cambio = true;
        int maxPasadas = 20;
        int pasada = 0;
        while (cambio && pasada < maxPasadas) {
            cambio = false;
            cambio |= plegarConstantes(cuads);
            cambio |= propagarConstantes(cuads);
            cambio |= simplificarAlgebraicamente(cuads);
            cambio |= eliminarSaltosRedundantes(cuads);
            cambio |= eliminarCodigoMuerto(cuads);
            pasada++;
        }

        // Renumerar cuadruplas
        for (int i = 0; i < cuads.size(); i++) {
            cuads.get(i).id = i + 1;
        }

        // Regenerar el codigo objeto a partir de las cuadruplas optimizadas
        regenerarCodigoObjeto(cuads);

        return cuads;
    }

    // ─────────────────────────────────────────────────────────────────
    //  1. PLEGADO DE CONSTANTES
    // ─────────────────────────────────────────────────────────────────
    private boolean plegarConstantes(List<Cuadrupla> cuads) {
        boolean cambio = false;
        for (Cuadrupla c : cuads) {
            if (esOperadorAritmetico(c.operador)
                && esConstanteNumerica(c.arg1)
                && esConstanteNumerica(c.arg2)) {

                String resultado = calcular(c.operador, c.arg1, c.arg2);
                if (resultado != null) {
                    String original = formatear(c);
                    c.operador = "=";
                    c.arg1 = resultado;
                    c.arg2 = "";
                    reporte.add("[FOLDING]    " + original + "  =>  " + formatear(c));
                    totalOptimizaciones++;
                    cambio = true;
                }
            }
        }
        return cambio;
    }

    // ─────────────────────────────────────────────────────────────────
    //  2. PROPAGACION DE CONSTANTES
    //  Conservadora: solo propagamos asignaciones de constante a temporal
    //  y se invalidan al cruzar un LABEL (entrada de bloque desconocido).
    // ─────────────────────────────────────────────────────────────────
    private boolean propagarConstantes(List<Cuadrupla> cuads) {
        boolean cambio = false;
        Map<String, String> tempsConstantes = new HashMap<>();

        for (Cuadrupla c : cuads) {
            // Al cruzar una etiqueta, perdemos el contexto local
            if (c.operador.equals("LABEL")) {
                tempsConstantes.clear();
                continue;
            }

            // No tocamos los args de las instrucciones de control de flujo:
            // IF_TRUE/IF_FALSE leen un booleano de memoria, no un literal.
            boolean esControlFlujo = c.operador.equals("IF_TRUE")
                                   || c.operador.equals("IF_FALSE")
                                   || c.operador.equals("GOTO");

            if (!esControlFlujo) {
                // Sustituir arg1 si conocemos su valor constante
                if (tempsConstantes.containsKey(c.arg1)) {
                    String original = formatear(c);
                    c.arg1 = tempsConstantes.get(c.arg1);
                    reporte.add("[PROPAGAR]   " + original + "  =>  " + formatear(c));
                    totalOptimizaciones++;
                    cambio = true;
                }
                // Sustituir arg2 si conocemos su valor constante
                if (tempsConstantes.containsKey(c.arg2)) {
                    String original = formatear(c);
                    c.arg2 = tempsConstantes.get(c.arg2);
                    reporte.add("[PROPAGAR]   " + original + "  =>  " + formatear(c));
                    totalOptimizaciones++;
                    cambio = true;
                }
            }

            // Registrar nueva asignacion de constante a temporal
            if (c.operador.equals("=") && esTemporal(c.resultado)
                && esConstanteNumerica(c.arg1)) {
                tempsConstantes.put(c.resultado, c.arg1);
            } else if (c.resultado != null && tempsConstantes.containsKey(c.resultado)) {
                // El temporal fue reasignado a algo no-constante: invalidar
                tempsConstantes.remove(c.resultado);
            }
        }
        return cambio;
    }

    // ─────────────────────────────────────────────────────────────────
    //  3. SIMPLIFICACIONES ALGEBRAICAS
    // ─────────────────────────────────────────────────────────────────
    private boolean simplificarAlgebraicamente(List<Cuadrupla> cuads) {
        boolean cambio = false;
        for (Cuadrupla c : cuads) {
            String original = formatear(c);

            switch (c.operador) {
                case "+":
                    if (esCero(c.arg2)) {
                        c.operador = "=";
                        c.arg2 = "";
                        reporte.add("[ALGEBRA]    " + original + "  =>  " + formatear(c) + "  (x+0)");
                        totalOptimizaciones++;
                        cambio = true;
                    } else if (esCero(c.arg1)) {
                        c.operador = "=";
                        c.arg1 = c.arg2;
                        c.arg2 = "";
                        reporte.add("[ALGEBRA]    " + original + "  =>  " + formatear(c) + "  (0+x)");
                        totalOptimizaciones++;
                        cambio = true;
                    }
                    break;

                case "-":
                    if (esCero(c.arg2)) {
                        c.operador = "=";
                        c.arg2 = "";
                        reporte.add("[ALGEBRA]    " + original + "  =>  " + formatear(c) + "  (x-0)");
                        totalOptimizaciones++;
                        cambio = true;
                    }
                    break;

                case "*":
                    if (esCero(c.arg1) || esCero(c.arg2)) {
                        c.operador = "=";
                        c.arg1 = "0";
                        c.arg2 = "";
                        reporte.add("[ALGEBRA]    " + original + "  =>  " + formatear(c) + "  (x*0)");
                        totalOptimizaciones++;
                        cambio = true;
                    } else if (esUno(c.arg2)) {
                        c.operador = "=";
                        c.arg2 = "";
                        reporte.add("[ALGEBRA]    " + original + "  =>  " + formatear(c) + "  (x*1)");
                        totalOptimizaciones++;
                        cambio = true;
                    } else if (esUno(c.arg1)) {
                        c.operador = "=";
                        c.arg1 = c.arg2;
                        c.arg2 = "";
                        reporte.add("[ALGEBRA]    " + original + "  =>  " + formatear(c) + "  (1*x)");
                        totalOptimizaciones++;
                        cambio = true;
                    }
                    break;

                case "/":
                    if (esUno(c.arg2)) {
                        c.operador = "=";
                        c.arg2 = "";
                        reporte.add("[ALGEBRA]    " + original + "  =>  " + formatear(c) + "  (x/1)");
                        totalOptimizaciones++;
                        cambio = true;
                    }
                    break;
            }
        }
        return cambio;
    }

    // ─────────────────────────────────────────────────────────────────
    //  4. ELIMINACION DE SALTOS REDUNDANTES
    //  GOTO L  seguido inmediatamente por LABEL L
    // ─────────────────────────────────────────────────────────────────
    private boolean eliminarSaltosRedundantes(List<Cuadrupla> cuads) {
        boolean cambio = false;
        List<Integer> aEliminar = new ArrayList<>();

        for (int i = 0; i < cuads.size() - 1; i++) {
            Cuadrupla actual = cuads.get(i);
            Cuadrupla siguiente = cuads.get(i + 1);
            if (actual.operador.equals("GOTO")
                && siguiente.operador.equals("LABEL")
                && actual.resultado.equals(siguiente.resultado)) {
                aEliminar.add(Integer.valueOf(i));
            }
        }

        // Eliminar de atras hacia adelante para no afectar los indices
        for (int i = aEliminar.size() - 1; i >= 0; i--) {
            int idx = aEliminar.get(i).intValue();
            String original = formatear(cuads.get(idx));
            reporte.add("[SALTO]      " + original + "  =>  ELIMINADO (etiqueta inmediatamente despues)");
            cuads.remove(idx);
            totalOptimizaciones++;
            cambio = true;
        }
        return cambio;
    }

    // ─────────────────────────────────────────────────────────────────
    //  5. ELIMINACION DE CODIGO MUERTO
    //  Asignaciones a temporales que ya no se utilizan en ningun lado.
    // ─────────────────────────────────────────────────────────────────
    private boolean eliminarCodigoMuerto(List<Cuadrupla> cuads) {
        boolean cambio = false;

        // Recopilar todos los nombres usados como argumentos
        Set<String> usados = new HashSet<>();
        for (Cuadrupla c : cuads) {
            if (c.arg1 != null && !c.arg1.isEmpty()) usados.add(c.arg1);
            if (c.arg2 != null && !c.arg2.isEmpty()) usados.add(c.arg2);
        }

        Iterator<Cuadrupla> it = cuads.iterator();
        while (it.hasNext()) {
            Cuadrupla c = it.next();

            // Solo se eliminan asignaciones puras a temporales no leidos
            boolean asignaTemporalNoUsado =
                   esTemporal(c.resultado)
                && !usados.contains(c.resultado)
                && !c.operador.equals("LABEL")
                && !c.operador.equals("GOTO")
                && !c.operador.equals("IF_TRUE")
                && !c.operador.equals("IF_FALSE")
                && !c.operador.equals("PRINT")
                && !c.operador.equals("READ")
                && !c.operador.equals("DECL");

            if (asignaTemporalNoUsado) {
                String original = formatear(c);
                reporte.add("[MUERTO]     " + original + "  =>  ELIMINADO (resultado nunca se lee)");
                it.remove();
                totalOptimizaciones++;
                cambio = true;
            }
        }
        return cambio;
    }

    // ─────────────────────────────────────────────────────────────────
    //  REGENERAR CODIGO OBJETO (C3D) a partir de las cuadruplas
    //  optimizadas. Mismo formato que GeneradorCodigo.
    // ─────────────────────────────────────────────────────────────────
    private void regenerarCodigoObjeto(List<Cuadrupla> cuads) {
        codigoObjetoOptimizado.clear();
        for (Cuadrupla c : cuads) {
            switch (c.operador) {
                case "DECL": {
                    switch (c.arg1) {
                        case "Entero":  codigoObjetoOptimizado.add(c.resultado + " = 0"); break;
                        case "Decimal": codigoObjetoOptimizado.add(c.resultado + " = 0.0"); break;
                        default:        codigoObjetoOptimizado.add(c.resultado + " = \"\""); break;
                    }
                    break;
                }
                case "=":
                    codigoObjetoOptimizado.add(c.resultado + " = " + c.arg1);
                    break;
                case "+": case "-": case "*": case "/":
                case ">": case "<": case ">=": case "<=":
                case "==": case "!=":
                    codigoObjetoOptimizado.add(c.resultado + " = " + c.arg1 + " " + c.operador + " " + c.arg2);
                    break;
                case "AND":
                    codigoObjetoOptimizado.add(c.resultado + " = " + c.arg1 + " AND " + c.arg2);
                    break;
                case "OR":
                    codigoObjetoOptimizado.add(c.resultado + " = " + c.arg1 + " OR " + c.arg2);
                    break;
                case "NOT":
                    codigoObjetoOptimizado.add(c.resultado + " = NOT " + c.arg1);
                    break;
                case "PRINT":
                    codigoObjetoOptimizado.add("PARAM " + c.arg1);
                    codigoObjetoOptimizado.add("CALL println");
                    break;
                case "READ":
                    codigoObjetoOptimizado.add("CALL leer");
                    codigoObjetoOptimizado.add(c.resultado + " = retorno");
                    break;
                case "IF_TRUE":
                    codigoObjetoOptimizado.add("IF " + c.arg1 + " GOTO " + c.resultado);
                    break;
                case "IF_FALSE":
                    codigoObjetoOptimizado.add("IF " + c.arg1 + " == 0 GOTO " + c.resultado);
                    break;
                case "GOTO":
                    codigoObjetoOptimizado.add("GOTO " + c.resultado);
                    break;
                case "LABEL":
                    codigoObjetoOptimizado.add(c.resultado + ":");
                    break;
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────
    //  HELPERS
    // ─────────────────────────────────────────────────────────────────
    private boolean esOperadorAritmetico(String op) {
        return op.equals("+") || op.equals("-") || op.equals("*") || op.equals("/");
    }

    private boolean esConstanteNumerica(String s) {
        if (s == null || s.isEmpty()) return false;
        try { Integer.parseInt(s); return true; }
        catch (NumberFormatException e1) {
            try { Double.parseDouble(s); return true; }
            catch (NumberFormatException e2) { return false; }
        }
    }

    private boolean esTemporal(String s) {
        return s != null && s.matches("t\\d+");
    }

    private boolean esCero(String s) {
        if (!esConstanteNumerica(s)) return false;
        try { return Double.parseDouble(s) == 0.0; }
        catch (Exception e) { return false; }
    }

    private boolean esUno(String s) {
        if (!esConstanteNumerica(s)) return false;
        try { return Double.parseDouble(s) == 1.0; }
        catch (Exception e) { return false; }
    }

    // Calcula el resultado en tiempo de compilacion. Conserva entero
    // si ambos operandos son enteros (excepto division que pueda dar
    // un decimal exacto, en cuyo caso tambien lo conserva como entero).
    private String calcular(String op, String a, String b) {
        try {
            boolean ambosEnteros = !a.contains(".") && !b.contains(".");
            double valA = Double.parseDouble(a);
            double valB = Double.parseDouble(b);
            double res = 0.0;
            switch (op) {
                case "+": res = valA + valB; break;
                case "-": res = valA - valB; break;
                case "*": res = valA * valB; break;
                case "/":
                    if (valB == 0.0) return null; // No optimizar division por cero
                    res = valA / valB;
                    break;
                default:
                    return null;
            }
            if (ambosEnteros && res == Math.floor(res) && !Double.isInfinite(res)) {
                return String.valueOf((int) res);
            }
            return String.valueOf(res);
        } catch (Exception e) {
            return null;
        }
    }

    private String formatear(Cuadrupla c) {
        return "(" + c.operador + ", " + c.arg1 + ", " + c.arg2 + ", " + c.resultado + ")";
    }
}
