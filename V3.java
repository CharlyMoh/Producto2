import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;

public class V3 {
    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(3000), 0);
        server.createContext("/", new NativeConversionHandler());
        server.setExecutor(null);
        System.out.println("Servidor Java V3 (Conversión Nativa) corriendo en http://localhost:3000/452");
        server.start();
    }

    static class NativeConversionHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            String numeroStr = path.length() > 1 ? path.substring(1) : "0";
            String resultadoLetras;

            try {
                long num = Long.parseLong(numeroStr);
                if (num < 0) throw new NumberFormatException();
                resultadoLetras = numeroALetrasJava(num);
            } catch (NumberFormatException e) {
                resultadoLetras = "Error: Por favor proporciona un número entero positivo válido en la URL.";
            }

            String respuestaFinal = "Número solicitado: " + numeroStr + "\nConvertido a letras (ES): " + resultadoLetras;

            byte[] responseBytes = respuestaFinal.getBytes("UTF-8");
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            exchange.sendResponseHeaders(200, responseBytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(responseBytes);
            os.close();
        }

        // Lógica algorítmica para la conversión gramatical en español
        private String numeroALetrasJava(long n) {
            if (n == 0) return "cero";

            String[] unidades = {"", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve"};
            String[] decenas = {"", "diez", "veinte", "treinta", "cuarenta", "cincuenta", "sesenta", "setenta", "ochenta", "noventa"};
            String[] centenas = {"", "cien", "doscientos", "trescientos", "cuatrocientos", "quinientos", "seiscientos", "setecientos", "ochocientos", "novecientos"};

            if (n < 10) return unidades[(int)n];

            // Casos excepcionales (11-19)
            if (n == 11) return "once"; if (n == 12) return "doce"; if (n == 13) return "trece";
            if (n == 14) return "catorce"; if (n == 15) return "quince"; if (n == 16) return "dieciséis";
            if (n == 17) return "diecisiete"; if (n == 18) return "diechcho"; if (n == 19) return "diecinueve";
            
            // Bloque de los veintes
            if (n == 20) return "veinte"; if (n == 22) return "veintidós"; if (n == 23) return "veintitrés";
            if (n == 26) return "veintiséis";
            if (n > 20 && n < 30) return "veinti" + unidades[(int)(n % 10)];

            // Decenas generales (30-99)
            if (n < 100) {
                int u = (int)(n % 10);
                int d = (int)(n / 10);
                return u == 0 ? decenas[d] : decenas[d] + " y " + unidades[u];
            }
            
            // Centenas (100-999)
            if (n < 1000) {
                int resto = (int)(n % 100);
                int c = (int)(n / 100);
                if (c == 1 && resto > 0) return "ciento " + numeroALetrasJava(resto);
                return resto == 0 ? centenas[c] : centenas[c] + " " + numeroALetrasJava(resto);
            }
            
            // Millares (1,000 - 999,999)
            if (n < 1000000) {
                long resto = n % 1000;
                long m = n / 1000;
                String prefijoMil = m == 1 ? "mil" : numeroALetrasJava(m) + " mil";
                return resto == 0 ? prefijoMil : prefijoMil + " " + numeroALetrasJava(resto);
            }

            return "Número fuera de rango (Soporta hasta 999,999)";
        }
    }
}