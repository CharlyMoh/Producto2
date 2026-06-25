/**
 * Componente: Cliente SOAP de Conversión Numérica (.NET 10)
 * Desarrollador: Ing. Carlos Manuel Ojeda Hernández
 * Descripción: Consumo del servicio web de DataAccess mediante payloas XML en Minimal APIs.
 */

var builder = WebApplication.CreateBuilder(args);
var app = builder.Build();

// Endpoint que captura el número directamente desde la URL (ej: http://localhost:5000/750)
app.MapGet("/{numero}", async (string numero) =>
{
    // Estructuración del SOAP Envelope
    var soapEnvelope = $@"<?xml version=""1.0"" encoding=""utf-8""?>
<soap:Envelope xmlns:soap=""http://schemas.xmlsoap.org/soap/envelope/"">
  <soap:Body>
    <NumberToWords xmlns=""http://www.dataaccess.com/webservicesserver/"">
      <ubiNum>{numero}</ubiNum>
    </NumberToWords>
  </soap:Body>
</soap:Envelope>";

    using var client = new HttpClient();
    var content = new StringContent(soapEnvelope, System.Text.Encoding.UTF8, "text/xml");

    try
    {
        // Envío de la petición POST al servicio SOAP
        var response = await client.PostAsync("https://www.dataaccess.com/webservicesserver/NumberConversion.wso", content);
        var xml = await response.Content.ReadAsStringAsync();

        // Expresión regular tolerante a prefijos de espacio de nombres XML (ej: m: o soap:)
        var match = System.Text.RegularExpressions.Regex.Match(xml, @"<(?:\w+:)?NumberToWordsResult>([\s\S]*?)<\/(?:\w+:)?NumberToWordsResult>");
        var resultadoTexto = match.Success ? match.Groups[1].Value.Trim() : "No se pudo mapear la etiqueta XML";

        // Retornar respuesta en texto plano
        return Results.Text($"Número solicitado: {numero}\nResultado del Servicio SOAP: {resultadoTexto}", "text/plain", System.Text.Encoding.UTF8);
    }
    catch (Exception ex)
    {
        return Results.Text($"Error de infraestructura: {ex.Message}", "text/plain");
    }
});

app.Run();