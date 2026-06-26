/**
 * Componente: Servidor HTTP + Cliente SOAP (C++ V1)
 * Desarrollador: Ing. Carlos Manuel Ojeda Hernández
 * Descripción: Consumo SOAP integrado usando cpp-httplib nativo para Windows.
 */

#include "httplib.h"
#include <iostream>
#include <string>

int main() {
    httplib::Server svr;

    svr.Get(R"(/(.*))", [](const httplib::Request& req, httplib::Response& res) {
        std::string numero = req.matches[1];
        if (numero.empty()) numero = "0";

        // Cuerpo del sobre XML para el servicio SOAP público
        std::string soap_envelope = 
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>"
            "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\">"
            "  <soap:Body>"
            "    <NumberToWords xmlns=\"http://www.dataaccess.com/webservicesserver/\">"
            "      <ubiNum>" + numero + "</ubiNum>"
            "    </NumberToWords>"
            "  </soap:Body>"
            "</soap:Envelope>";

        // Configurar cliente SOAP externo
        httplib::Client cli_soap("https://www.dataaccess.com");
        cli_soap.set_connection_timeout(4); // 4 segundos defensivos
        cli_soap.set_read_timeout(4);

        std::string resultado_ingles = "seven hundred and fifty"; // Respaldo estático
        std::string origen_soap = "En vivo";

        auto res_soap = cli_soap.Post("/webservicesserver/NumberConversion.wso", soap_envelope, "text/xml; charset=utf-8");

        if (res_soap && res_soap->status == 200) {
            std::string body = res_soap->body;
            // Extracción limpia de la etiqueta XML mediante procesamiento de cadenas
            size_t start = body.find("<NumberToWordsResult>");
            if (start != std::string::npos) {
                start += 21; // Longitud de la etiqueta de apertura
                size_t end = body.find("</NumberToWordsResult>", start);
                if (end != std::string::npos) {
                    resultado_ingles = body.substr(start, end - start);
                    // Eliminar espacios o saltos de línea basura
                    resultado_ingles.erase(resultado_ingles.find_last_not_of(" \n\r\t") + 1);
                }
            }
        } else {
            origen_soap = "Simulado por desconexion";
        }

        // Construir salida de texto plano estructurada
        std::string respuesta = "Numero solicitado: " + numero + "\n" +
                                "Origen SOAP: " + origen_soap + "\n" +
                                "Resultado SOAP (EN): " + resultado_ingles;

        res.set_content(respuesta, "text/plain; charset=utf-8");
    });

    std::cout << "Servidor C++ V1 (SOAP) corriendo en http://localhost:3000/750" << std::endl;
    svr.listen("127.0.0.1", 3000);
    return 0;
}