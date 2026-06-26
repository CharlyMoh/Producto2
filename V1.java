import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class V1 { 
    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(3000), 0);
        server.createContext("/", new SoapHandler());
        server.setExecutor(null);
        System.out.println("Servidor Java V1 corriendo exitosamente en http://localhost:3000/750");
        server.start();
    }

    static class SoapHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            String numero = "0";
            if (path.length() > 1) {
                numero = path.substring(1);
            }

            String soapEnvelope = "<?xml version=\"1.0\" encoding=\"utf-8\"?>"
                    + "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\">"
                    + "  <soap:Body>"
                    + "    <NumberToWords xmlns=\"http://www.dataaccess.com/webservicesserver/\">"
                    + "      <ubiNum>" + numero + "</ubiNum>"
                    + "    </NumberToWords>"
                    + "  </soap:Body>"
                    + "</soap:Envelope>";

            String responseBody = "";
            boolean modoRespaldo = false;

            try {
                // Configuración de la conexión mediante el motor clásico compatible con todo JDK
                URL url = new URL("https://www.dataaccess.com/webservicesserver/NumberConversion.wso");
                HttpURLConnection con = (HttpURLConnection) url.openConnection();
                con.setRequestMethod("POST");
                con.setRequestProperty("Content-Type", "text/xml; charset=utf-8");
                con.setRequestProperty("User-Agent", "Mozilla/5.0 (Java-Client)");
                con.setConnectTimeout(4000);
                con.setReadTimeout(4000);
                con.setDoOutput(true);

                // Escritura del payload XML
                try (OutputStream os = con.getOutputStream()) {
                    byte[] input = soapEnvelope.getBytes(StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }

                int status = con.getResponseCode();
                StringBuilder response = new StringBuilder();
                
                if (status == 200) {
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(con.getInputStream(), StandardCharsets.UTF_8))) {
                        String responseLine;
                        while ((responseLine = br.readLine()) != null) {
                            response.append(responseLine.trim());
                        }
                    }
                    responseBody = response.toString();
                } else {
                    throw new IOException("Server returned status: " + status);
                }
                con.disconnect();
            } catch (Exception e) {
                // Tolerancia a fallos si el servidor SOAP externo no responde
                modoRespaldo = true;
                responseBody = "<m:NumberToWordsResult>mocked text for " + numero + "</m:NumberToWordsResult>";
            }

            // Extracción del resultado por RegEx
            Pattern pattern = Pattern.compile("<(?:\\w+:)?NumberToWordsResult>([\\s\\S]*?)</(?:\\w+:)?NumberToWordsResult>");
            Matcher matcher = pattern.matcher(responseBody);
            String resultadoTexto = matcher.find() ? matcher.group(1).trim() : "No se pudo mapear la etiqueta XML";

            String estado = modoRespaldo ? "MODO RESPALDO (Servidor SOAP remoto no disponible)" : "CONEXIÓN EN VIVO";
            String respuestaFinal = "Número solicitado: " + numero + "\n[Estado]: " + estado + "\nResultado del Servicio SOAP: " + resultadoTexto;

            byte[] responseBytes = respuestaFinal.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            exchange.sendResponseHeaders(200, responseBytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(responseBytes);
            os.close();
        }
    }
}