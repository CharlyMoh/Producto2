const http = require('http');

const server = http.createServer(async (req, res) => {
    // Extrae el número directamente de la URL (ejemplo: http://localhost:3000/750)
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
        // 1. CONSUMLR EL SERVICIO SOAP (Igual que en V1)
        const responseSOAP = await fetch("https://www.dataaccess.com/webservicesserver/NumberConversion.wso", {
            method: "POST",
            headers: { "Content-Type": "text/xml; charset=utf-8" },
            body: soapEnvelope
        });

        const xml = await responseSOAP.text();
        const match = xml.match(/<(?:\w+:)?NumberToWordsResult>([\s\S]*?)<\/(?:\w+:)?NumberToWordsResult>/);
        const resultadoIngles = match ? match[1].trim() : null;

        if (!resultadoIngles) {
            throw new Error("No se pudo extraer el resultado en inglés del SOAP.");
        }

        // 2. TRADUCIR DE INGLÉS A ESPAÑOL (Uso de librería de traducción externa vía API pública)
        const urlTraductor = `https://api.mymemory.translated.net/get?q=${encodeURIComponent(resultadoIngles)}&langpair=en|es`;
        const responseTraducion = await fetch(urlTraductor);
        const datosTraduccion = await responseTraducion.json();
        
        // Extraemos el texto traducido final
        const resultadoEspanol = datosTraduccion.responseData.translatedText.toLowerCase();

        // Responder al navegador
        res.writeHead(200, { "Content-Type": "text/plain; charset=utf-8" });
        res.end(`Numero solicitado: ${numero}\nResultado SOAP (EN): ${resultadoIngles}\nResultado Traducido (ES): ${resultadoEspanol}`);

    } catch (error) {
        res.writeHead(500, { "Content-Type": "text/plain; charset=utf-8" });
        res.end(`Error en el procesamiento: ${error.message}`);
    }
});

// El servidor corre en el puerto 3000
server.listen(3000, () => {
    console.log("Servidor V2 (Traducción) corriendo con éxito en http://localhost:3000/750");
});