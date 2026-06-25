const http = require('http');

const server = http.createServer(async (req, res) => {
    // Extrae el número directamente de la URL (ejemplo: http://localhost:3000/750 -> "750")
    const numero = req.url.split('/')[1] || "0";

    // Payload XML requerido por el servicio SOAP
    const soapEnvelope = `<?xml version="1.0" encoding="utf-8"?>
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
  <soap:Body>
    <NumberToWords xmlns="http://www.dataaccess.com/webservicesserver/">
      <ubiNum>${numero}</ubiNum>
    </NumberToWords>
  </soap:Body>
</soap:Envelope>`;

    try {
        // Consumo del servicio web usando el fetch nativo de Node.js
        const response = await fetch("https://www.dataaccess.com/webservicesserver/NumberConversion.wso", {
            method: "POST",
            headers: { "Content-Type": "text/xml; charset=utf-8" },
            body: soapEnvelope
        });

        const xml = await response.text();
        
        // Expresión regular mejorada: acepta opcionalmente un prefijo como "m:" o "soap:" antes de la etiqueta
        const match = xml.match(/<(?:\w+:)?NumberToWordsResult>([\s\S]*?)<\/(?:\w+:)?NumberToWordsResult>/);
        const resultadoTexto = match ? match[1].trim() : "No se pudo mapear la etiqueta XML";

        // Responder al navegador/cliente
        res.writeHead(200, { "Content-Type": "text/plain; charset=utf-8" });
        res.end(`Numero solicitado: ${numero}\nResultado del Servicio SOAP: ${resultadoTexto}`);

    } catch (error) {
        res.writeHead(500, { "Content-Type": "text/plain" });
        res.end(`Error de red o servidor: ${error.message}`);
    }
});

// El servidor corre en el puerto 3000
server.listen(3000, () => {
    console.log("Servidor V1 corriendo con éxito en http://localhost:3000/750");
});