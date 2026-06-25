const http = require('http');

// Algoritmo nativo de conversión de números a letras en español
function numeroALetras(num) {
    const n = parseInt(num, 10);
    if (isNaN(n)) return "Número inválido";
    if (n === 0) return "cero";

    const unidades = ["", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve"];
    const decenas = ["", "diez", "veinte", "treinta", "cuarenta", "cincuenta", "sesenta", "setenta", "ochenta", "noventa"];
    const especiales = {
        11: "once", 12: "doce", 13: "trece", 14: "catorce", 15: "quince",
        16: "dieciséis", 17: "diecisiete", 18: "dieciocho", 19: "diecinueve",
        21: "veintiuno", 22: "veinticuatro", 23: "veintitrés", 24: "veinticuatro",
        25: "veinticinco", 26: "veintiséis", 27: "veintissiete", 28: "veintiocho", 29: "veintinueve"
    };
    const centenas = ["", "cien", "doscientos", "trescientos", "cuatrocientos", "quinientos", "seiscientos", "setecientos", "ochocientos", "novecientos"];

    if (n < 10) return unidades[n];
    if (especiales[n]) return especiales[n];
    
    if (n < 100) {
        const u = n % 10;
        const d = Math.floor(n / 10);
        return u === 0 ? decenas[d] : `${decenas[d]} y ${unidades[u]}`;
    }
    
    if (n < 1000) {
        const resto = n % 100;
        const c = Math.floor(n / 100);
        if (c === 1 && resto > 0) return `ciento ${numeroALetras(resto)}`;
        return resto === 0 ? centenas[c] : `${centenas[c]} ${numeroALetras(resto)}`;
    }
    
    if (n < 1000000) {
        const resto = n % 1000;
        const m = Math.floor(n / 1000);
        const prefijoMil = m === 1 ? "mil" : `${numeroALetras(m)} mil`;
        return resto === 0 ? prefijoMil : `${prefijoMil} ${numeroALetras(resto)}`;
    }

    return "Número fuera de rango (Soporta hasta 999,999)";
}

const server = http.createServer((req, res) => {
    // Extrae el número de la URL (ejemplo: http://localhost:3000/452)
    const numeroUrl = req.url.split('/')[1] || "0";
    
    // Ejecución del algoritmo nativo
    const resultadoLetras = numeroALetras(numeroUrl);

    // Respuesta del servidor
    res.writeHead(200, { "Content-Type": "text/plain; charset=utf-8" });
    res.end(`Numero solicitado: ${numeroUrl}\nConvertido a letras (ES): ${resultadoLetras}`);
});

// Servidor en el puerto 3000
server.listen(3000, () => {
    console.log("Servidor V3 (Conversión Nativa) corriendo en http://localhost:3000/452");
});