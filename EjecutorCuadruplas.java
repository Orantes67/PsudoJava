import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

// =====================================================================
//  EJECUTOR DE CUÁDRUPLAS - Máquina Virtual
//  Ejecuta directamente las cuádruplas generadas (código intermedio)
// =====================================================================
class EjecutorCuadruplas {

    private Map<String, Object> memoria;
    private List<String> salidaConsola;
    private Map<String, Integer> mapaEtiquetas;
    private Scanner scanner;

    public EjecutorCuadruplas() {
        memoria = new HashMap<>();
        salidaConsola = new ArrayList<>();
        mapaEtiquetas = new HashMap<>();
        scanner = new Scanner(System.in);
    }

    public List<String> getSalidaConsola() {
        return salidaConsola;
    }

    // ── Ejecutar lista de cuádruplas ────────────────────────────────
    public void ejecutar(List<Cuadrupla> cuadruplas) {
        construirMapaEtiquetas(cuadruplas);

        int pc = 0;
        int maxInstrucciones = 100000;
        int contadorInstr = 0;

        while (pc < cuadruplas.size() && contadorInstr < maxInstrucciones) {
            Cuadrupla c = cuadruplas.get(pc);
            contadorInstr++;

            switch (c.operador) {
                case "DECL":
                    ejecutarDeclaracion(c);
                    pc++;
                    break;
                case "=":
                    ejecutarAsignacion(c);
                    pc++;
                    break;
                case "+": case "-": case "*": case "/":
                    ejecutarAritmetica(c);
                    pc++;
                    break;
                case "PRINT":
                    ejecutarPrint(c);
                    pc++;
                    break;
                case "READ":
                    ejecutarRead(c);
                    pc++;
                    break;
                case ">": case "<": case ">=": case "<=": case "==": case "!=":
                    ejecutarComparacion(c);
                    pc++;
                    break;
                case "AND":
                    ejecutarAnd(c);
                    pc++;
                    break;
                case "OR":
                    ejecutarOr(c);
                    pc++;
                    break;
                case "NOT":
                    ejecutarNot(c);
                    pc++;
                    break;
                case "IF_FALSE":
                    pc = ejecutarIfFalse(c, pc);
                    break;
                case "IF_TRUE":
                    pc = ejecutarIfTrue(c, pc);
                    break;
                case "GOTO":
                    pc = ejecutarGoto(c, pc);
                    break;
                case "LABEL":
                    pc++;
                    break;
                default:
                    pc++;
                    break;
            }
        }

        if (contadorInstr >= maxInstrucciones) {
            System.out.println("  [ADVERTENCIA] Ejecucion detenida: posible ciclo infinito");
        }
    }

    // ── Construir mapa de etiquetas ─────────────────────────────────
    private void construirMapaEtiquetas(List<Cuadrupla> cuadruplas) {
        for (int i = 0; i < cuadruplas.size(); i++) {
            Cuadrupla c = cuadruplas.get(i);
            if (c.operador.equals("LABEL")) {
                mapaEtiquetas.put(c.resultado, Integer.valueOf(i));
            }
        }
    }

    // ── DECL: declarar variable ─────────────────────────────────────
    private void ejecutarDeclaracion(Cuadrupla c) {
        if (!memoria.containsKey(c.resultado)) {
            switch (c.arg1) {
                case "Entero":  memoria.put(c.resultado, Integer.valueOf(0)); break;
                case "Decimal": memoria.put(c.resultado, Double.valueOf(0.0)); break;
                default:        memoria.put(c.resultado, ""); break;
            }
        }
    }

    // ── = : asignación ──────────────────────────────────────────────
    private void ejecutarAsignacion(Cuadrupla c) {
        Object valor = resolverValor(c.arg1);
        memoria.put(c.resultado, valor);
    }

    // ── Operaciones aritméticas ─────────────────────────────────────
    private void ejecutarAritmetica(Cuadrupla c) {
        Object izq = resolverValor(c.arg1);
        Object der = resolverValor(c.arg2);

        // Concatenación de cadenas con +
        if (c.operador.equals("+") && (izq instanceof String || der instanceof String)) {
            memoria.put(c.resultado, String.valueOf(izq) + String.valueOf(der));
            return;
        }

        double valIzq = convertirADouble(izq);
        double valDer = convertirADouble(der);
        double res = 0;

        switch (c.operador) {
            case "+": res = valIzq + valDer; break;
            case "-": res = valIzq - valDer; break;
            case "*": res = valIzq * valDer; break;
            case "/":
                if (valDer == 0) {
                    System.out.println("  [ERROR EN EJECUCION] Division entre cero en cuadrupla " + c.id);
                    memoria.put(c.resultado, Integer.valueOf(0));
                    return;
                }
                res = valIzq / valDer;
                break;
        }

        if (izq instanceof Integer && der instanceof Integer && !c.operador.equals("/")) {
            memoria.put(c.resultado, Integer.valueOf((int) res));
        } else {
            memoria.put(c.resultado, Double.valueOf(res));
        }
    }

    // ── PRINT ───────────────────────────────────────────────────────
    private void ejecutarPrint(Cuadrupla c) {
        Object valor = resolverValor(c.arg1);
        String salida = String.valueOf(valor);
        salidaConsola.add(salida);
        System.out.println("  >> " + salida);
    }

    // ── READ: leer desde teclado ────────────────────────────────────
    private void ejecutarRead(Cuadrupla c) {
        String nombre = c.resultado;
        System.out.print("  << Ingrese valor para '" + nombre + "': ");
        String entrada = scanner.nextLine().trim();

        // Intentar como entero
        try {
            int valorInt = Integer.parseInt(entrada);
            memoria.put(nombre, Integer.valueOf(valorInt));
            return;
        } catch (NumberFormatException e1) {
            // No es entero
        }

        // Intentar como decimal
        try {
            double valorDec = Double.parseDouble(entrada);
            memoria.put(nombre, Double.valueOf(valorDec));
            return;
        } catch (NumberFormatException e2) {
            // No es decimal
        }

        // Es cadena
        memoria.put(nombre, entrada);
    }

    // ── Comparaciones: >, <, >=, <=, ==, != ─────────────────────────
    private void ejecutarComparacion(Cuadrupla c) {
        Object izq = resolverValor(c.arg1);
        Object der = resolverValor(c.arg2);
        double valIzq = convertirADouble(izq);
        double valDer = convertirADouble(der);
        boolean resultado = false;

        switch (c.operador) {
            case ">":  resultado = valIzq > valDer; break;
            case "<":  resultado = valIzq < valDer; break;
            case ">=": resultado = valIzq >= valDer; break;
            case "<=": resultado = valIzq <= valDer; break;
            case "==": resultado = valIzq == valDer; break;
            case "!=": resultado = valIzq != valDer; break;
        }

        memoria.put(c.resultado, Boolean.valueOf(resultado));
    }

    // ── AND, OR, NOT ────────────────────────────────────────────────
    private void ejecutarAnd(Cuadrupla c) {
        boolean izq = resolverBooleano(c.arg1);
        boolean der = resolverBooleano(c.arg2);
        memoria.put(c.resultado, Boolean.valueOf(izq && der));
    }

    private void ejecutarOr(Cuadrupla c) {
        boolean izq = resolverBooleano(c.arg1);
        boolean der = resolverBooleano(c.arg2);
        memoria.put(c.resultado, Boolean.valueOf(izq || der));
    }

    private void ejecutarNot(Cuadrupla c) {
        boolean val = resolverBooleano(c.arg1);
        memoria.put(c.resultado, Boolean.valueOf(!val));
    }

    // ── IF_FALSE: salto condicional si falso ────────────────────────
    private int ejecutarIfFalse(Cuadrupla c, int pc) {
        boolean cond = resolverBooleano(c.arg1);
        if (!cond && mapaEtiquetas.containsKey(c.resultado)) {
            return mapaEtiquetas.get(c.resultado).intValue();
        }
        return pc + 1;
    }

    // ── IF_TRUE: salto condicional si verdadero ─────────────────────
    private int ejecutarIfTrue(Cuadrupla c, int pc) {
        boolean cond = resolverBooleano(c.arg1);
        if (cond && mapaEtiquetas.containsKey(c.resultado)) {
            return mapaEtiquetas.get(c.resultado).intValue();
        }
        return pc + 1;
    }

    // ── GOTO: salto incondicional ───────────────────────────────────
    private int ejecutarGoto(Cuadrupla c, int pc) {
        if (mapaEtiquetas.containsKey(c.resultado)) {
            return mapaEtiquetas.get(c.resultado).intValue();
        }
        return pc + 1;
    }

    // ── Resolver un valor (literal, cadena o variable/temporal) ─────
    private Object resolverValor(String arg) {
        if (arg == null || arg.isEmpty()) return Integer.valueOf(0);

        // Cadena literal entre comillas
        if (arg.startsWith("\"") && arg.endsWith("\"")) {
            return arg.substring(1, arg.length() - 1);
        }

        // Intentar como entero
        try {
            return Integer.valueOf(Integer.parseInt(arg));
        } catch (NumberFormatException e1) {
            // No es entero
        }

        // Intentar como decimal
        try {
            return Double.valueOf(Double.parseDouble(arg));
        } catch (NumberFormatException e2) {
            // No es decimal
        }

        // Buscar en memoria (variable o temporal)
        if (memoria.containsKey(arg)) {
            return memoria.get(arg);
        }

        return Integer.valueOf(0);
    }

    private boolean resolverBooleano(String arg) {
        if (arg == null || arg.isEmpty()) return false;

        // Caso normal: variable o temporal en memoria
        if (memoria.containsKey(arg)) {
            Object val = memoria.get(arg);
            if (val instanceof Boolean) return ((Boolean) val).booleanValue();
            if (val instanceof Integer) return ((Integer) val).intValue() != 0;
            if (val instanceof Double) return ((Double) val).doubleValue() != 0.0;
        }

        // Defensivo: si tras la optimizacion el argumento quedo como literal
        try { return Integer.parseInt(arg) != 0; }
        catch (NumberFormatException e1) {
            try { return Double.parseDouble(arg) != 0.0; }
            catch (NumberFormatException e2) { /* ignorar */ }
        }
        return false;
    }

    private double convertirADouble(Object obj) {
        if (obj instanceof Integer) return ((Integer) obj).doubleValue();
        if (obj instanceof Double) return ((Double) obj).doubleValue();
        return 0.0;
    }
}
