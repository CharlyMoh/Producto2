/**
 * Componente: Convertidor Numérico Nativo a Letras (C++ V3)
 * Desarrollador: Ing. Carlos Manuel Ojeda Hernández
 */

#include "httplib.h"
#include <iostream>
#include <string>

// Algoritmo matemático puro para traducción gramatical en español
std::string numero_a_letras_cpp(long long n) {
    if (n == 0) return "cero";

    std::string unidades[] = {"", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve"};
    std::string decenas[] = {"", "diez", "veinte", "treinta", "cuarenta", "cincuenta", "sesenta", "setenta", "ochenta", "noventa"};
    std::string centenas[] = {"", "cien", "doscientos", "trescientos", "cuatrocientos", "quinientos", "seiscientos", "setecientos", "ochocientos", "novecientos"};

    if (n < 10) return unidades[n];

    if (n == 11) return "once"; if (n == 12) return "doce"; if (n == 13) return "trece";
    if (n == 14) return "catorce"; if (n == 15) return "quince"; if (n == 16) return "dieciseis";
    if (n == 17) return "diecisiete"; if (n == 18) return "dieciocho"; if (n == 19) return "diecinueve";
    
    if (n == 20) return "veinte"; if (n == 22) return "veintidos"; if (n == 23) return "veintitres";
    if (n == 26) return "veintiseis";
    if (n > 20 && n < 30) return "veinti" + unidades[n % 10];

    if (n < 100) {
        int u = n % 10;
        int d = n / 10;
        return (u == 0) ? decenas[d] : decenas[d] + " y " + unidades[u];
    }
    if (n < 1000) {
        int resto = n % 100;
        int c = n / 100;
        if (c == 1 && resto > 0) return "ciento " + numero_a_letras_cpp(resto);
        return (resto == 0) ? centenas[c] : centenas[c] + " " + numero_a_letras_cpp(resto);
    }
    if (n < 1000000) {
        long long resto = n % 1000;
        long long m = n / 1000;
        std::string prefijo_mil = (m == 1) ? "mil" : numero_a_letras_cpp(m) + " mil";
        return (resto == 0) ? prefijo_mil : prefijo_mil + " " + numero_a_letras_cpp(resto);
    }

    return "Numero fuera de rango (Soporta hasta 999,999)";
}

int main() {
    httplib::Server svr;

    svr.Get(R"(/(.*))", [](const httplib::Request& req, httplib::Response& res) {
        std::string numero_str = req.matches[1];
        if (numero_str.empty()) numero_str = "0";
        std::string resultado_letras;

        try {
            long long num = std::stoll(numero_str);
            if (num < 0) throw std::invalid_argument("");
            resultado_letras = numero_a_letras_cpp(num);
        } catch (...) {
            resultado_letras = "Error: Por favor proporciona un numero entero positivo valido.";
        }

        std::string respuesta_final = "Numero solicitado: " + numero_str + "\nConvertido a letras (ES): " + resultado_letras;
        res.set_content(respuesta_final, "text/plain; charset=utf-8");
    });

    std::cout << "Servidor C++ V3 (Converson Nativa) corriendo en http://localhost:3000/452" << std::endl;
    svr.listen("127.0.0.1", 3000);
    return 0;
}