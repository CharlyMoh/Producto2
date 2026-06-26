/**
 * Componente: Cliente SOAP + Traductor Integrado (C++ V2)
 * Desarrollador: Ing. Carlos Manuel Ojeda Hernández
 */

#include "httplib.h"
#include <iostream>
#include <string>
#include <algorithm>

// Función express para codificar URLs en C++ puro
std::string url_encode(const std::string &value) {
    std::ostringstream escaped;
    escaped << std::hex;
    for (char c : value) {
        if (isalnum(c) || c == '-' || c == '_' || c == '.' || c == '~') {
            escaped << c;
        } else {
            escaped << '%' << std::setw(2) << std::setfill('0') << (int)(unsigned char)c;
        }
    }
    return escaped.str();
}

int main() {
    httplib::Server svr;

    svr.Get(R"(/(.*))", [](const httplib::Request& req, httplib::Response& res) {
        std::string numero = req.matches[1];
        if (numero.empty()) numero = "0";

        std::string soap_envelope = "<?xml version=\"1.0\" encoding=\"utf-8\"?><soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body><NumberToWords xmlns=\"http://www.dataaccess.com/webservicesserver/\"><ubiNum>" + numero + "</ubiNum></NumberToWords></soap:Body></soap:Envelope>";

        // 1. PIPELINE SOAP
        httplib::Client cli_soap("https://www.dataaccess.com");
        cli_soap.set_connection_timeout(4);
        std::string resultado_ingles = "seven hundred and fifty";
        std::string origen_soap = "En vivo";

        auto res_soap = cli_soap.Post("/webservicesserver/NumberConversion.wso", soap_envelope, "text/xml; charset=utf-8");
        if (res_soap && res_soap->status == 200) {
            size_t start = res_soap->body.find("<NumberToWordsResult>");
            if (start != std::string::npos) {
                start += 21;
                size_t end = res_soap->body.find("</NumberToWordsResult>", start);
                if (end != std::string::npos) {
                    resultado_ingles = res_soap->body.substr(start, end - start);
                    resultado_ingles.erase(resultado_ingles.find_last_not_of(" \n\r\t") + 1);
                }
            }
        } else { origen_soap = "Simulado por desconexion"; }

        // 2. PIPELINE TRADUCTOR (Parseo nativo express de JSON plano)
        httplib::Client cli_trad("https://api.mymemory.translated.net");
        cli_trad.set_connection_timeout(4);
        std::string resultado_espanol = "setecientos cincuenta (simulado)";
        std::string origen_trad = "En vivo";

        std::string path_trad = "/get?q=" + url_encode(resultado_ingles) + "&langpair=en|es";
        auto res_trad = cli_trad.Get(path_trad.c_str());

        if (res_trad && res_trad->status == 200) {
            std::string body = res_trad->body;
            size_t json_start = body.find("\"translatedText\":\"");
            if (json_start != std::string::npos) {
                json_start += 18;
                size_t json_end = body.find("\"", json_start);
                if (json_end != std::string::npos) {
                    resultado_espanol = body.substr(json_start, json_end - json_start);
                    std::transform(resultado_espanol.begin(), resultado_espanol.end(), resultado_espanol.begin(), ::tolower);
                }
            }
        } else { origen_trad = "Simulado por desconexion"; }

        std::string respuesta = "Numero solicitado: " + numero + "\n" +
                                "Origen SOAP: " + origen_soap + " | Origen Traduccion: " + origen_trad + "\n" +
                                "Resultado SOAP (EN): " + resultado_ingles + "\n" +
                                "Resultado Traducido (ES): " + resultado_espanol;

        res.set_content(respuesta, "text/plain; charset=utf-8");
    });

    std::cout << "Servidor C++ V2 (Traduccion) corriendo en http://localhost:3000/750" << std::endl;
    svr.listen("127.0.0.1", 3000);
    return 0;
}